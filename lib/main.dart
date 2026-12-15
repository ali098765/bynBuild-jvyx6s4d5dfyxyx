import 'dart:async';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'app_contract.dart';

const _native = MethodChannel('com.fayrooz.motarjem/native');
const _dialects = arabicDialectNames;

void main() => runApp(const FayroozApp());

class FayroozApp extends StatelessWidget {
  const FayroozApp({super.key});
  @override
  Widget build(BuildContext context) => MaterialApp(
    debugShowCheckedModeBanner: false,
    title: 'FAYROOZ MOTARJEM',
    theme: ThemeData(
      brightness: Brightness.dark,
      scaffoldBackgroundColor: const Color(0xFF090D16),
      colorScheme: ColorScheme.fromSeed(seedColor: const Color(0xFF53D6C5), brightness: Brightness.dark),
      useMaterial3: true,
      inputDecorationTheme: const InputDecorationTheme(border: OutlineInputBorder()),
    ),
    home: const Directionality(textDirection: TextDirection.rtl, child: HomePage()),
  );
}

class HomePage extends StatefulWidget {
  const HomePage({super.key});
  @override
  State<HomePage> createState() => _HomePageState();
}

class _HomePageState extends State<HomePage> {
  Map<String, dynamic> settings = {};
  Map<String, dynamic> runtime = {};
  List<Map<String, String>> captureApps = [];
  bool loading = true;
  bool busy = false;
  Timer? poller;
  final apiKeyController = TextEditingController();

  @override
  void initState() {
    super.initState();
    _native.setMethodCallHandler((call) async {
      if (call.method == 'openSettings' && mounted) { _openSettings(); }
    });
    unawaited(_native.invokeMethod<bool>('consumeOpenSettings').then<void>((open) {
      if (open == true && mounted) { _openSettings(); }
    }, onError: (Object error) {
      if (mounted) { _message('تعذر قراءة طلب فتح الإعدادات.'); }
    }));
    unawaited(_load());
    poller = Timer.periodic(const Duration(seconds: 2), (_) => unawaited(_refreshRuntime()));
  }

  @override
  void dispose() {
    _native.setMethodCallHandler(null);
    poller?.cancel();
    apiKeyController.dispose();
    super.dispose();
  }

  Future<void> _load() async {
    try {
      final data = await _native.invokeMapMethod<String, dynamic>('getSettings') ?? {};
      final rawApps = await _native.invokeListMethod<dynamic>('listCaptureApps') ?? [];
      if (!mounted) { return; }
      setState(() {
        settings = data;
        captureApps = rawApps.map((item) => Map<String, String>.from(item as Map)).toList();
        loading = false;
      });
      apiKeyController.text = (data['apiKey'] ?? '').toString();
      await _refreshRuntime();
    } on PlatformException catch (e) {
      if (mounted) { setState(() { loading = false; }); }
      _message('تعذر قراءة الإعدادات: ${e.message ?? e.code}');
    }
  }

  Future<void> _refreshRuntime() async {
    try {
      final data = await _native.invokeMapMethod<String, dynamic>('runtimeStatus') ?? {};
      if (mounted) { setState(() => runtime = data); }
    } catch (error) {
      debugPrint('Runtime status poll failed: $error');
    }
  }

  Future<void> _save(String key, dynamic value) async {
    try {
      await _native.invokeMethod<bool>('saveSetting', {'key': key, 'value': value});
      if (key == 'targetApp') {
        final refreshed = await _native.invokeMapMethod<String, dynamic>('getSettings') ?? {};
        if (mounted) { setState(() => settings = refreshed); }
      } else if (mounted) {
        setState(() => settings[key] = value);
      }
    } on PlatformException catch (e) { _message('تعذر حفظ الإعداد: ${e.message ?? e.code}'); }
  }

  Future<void> _start() async {
    if ((settings['apiKey'] ?? '').toString().trim().isEmpty) {
      _message('أدخل مفتاح Gemini أولاً من الإعدادات.');
      return;
    }
    setState(() => busy = true);
    try {
      await _native.invokeMethod('requestCapture');
      await _refreshRuntime();
      _message('تم طلب التقاط صوت الجهاز. وافق على نافذة Android إذا ظهرت.');
    } on PlatformException catch (e) {
      _message(e.message ?? 'تعذر بدء الالتقاط.');
    } finally { if (mounted) { setState(() => busy = false); } }
  }

  Future<void> _stop() async {
    setState(() => busy = true);
    try { await _native.invokeMethod('stopCapture'); await _refreshRuntime(); }
    on PlatformException catch (e) { _message(e.message ?? 'تعذر الإيقاف.'); }
    finally { if (mounted) { setState(() => busy = false); } }
  }

  Future<void> _overlayPermission() async {
    try {
      final granted = await _native.invokeMethod<bool>('requestOverlayPermission') ?? false;
      if (!granted) { _message('فعّل إذن الظهور فوق التطبيقات من إعدادات Android.'); }
    } on PlatformException catch (e) { _message(e.message ?? 'تعذر فتح الإذن.'); }
  }

  void _message(String text) {
    if (!mounted) { return; }
    ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(text)));
  }

  @override
  Widget build(BuildContext context) {
    if (loading) { return const Scaffold(body: Center(child: CircularProgressIndicator())); }
    final running = runtime['running'] == true;
    final configuredSourceApp = (settings['targetApp'] ?? '').toString();
    final hasConfiguredSourceApp = captureApps.any((app) => app['packageName'] == configuredSourceApp);
    final selectedSourceApp = configuredSourceApp.isEmpty ? '' : configuredSourceApp;
    return Scaffold(
      appBar: AppBar(title: const Text('FAYROOZ MOTARJEM'), centerTitle: true,
        actions: [IconButton(tooltip: 'الإعدادات', icon: const Icon(Icons.tune), onPressed: _openSettings)]),
      body: ListView(padding: const EdgeInsets.all(16), children: [
        _statusCard(running),
        const SizedBox(height: 14),
        Card(child: Padding(padding: const EdgeInsets.all(16), child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
          const Text('وضع التشغيل', style: TextStyle(fontSize: 17, fontWeight: FontWeight.bold)),
          const SizedBox(height: 12),
          SegmentedButton<String>(
            segments: const [
              ButtonSegment(value: 'SUBTITLE_ONLY', label: Text('ترجمة')),
              ButtonSegment(value: 'AUDIO_ONLY', label: Text('دبلجة')),
              ButtonSegment(value: 'HYBRID', label: Text('الاثنين')),
            ], selected: {((settings['mode'] ?? 'HYBRID').toString())},
            onSelectionChanged: (s) => _save('mode', s.first),
          ),
          const SizedBox(height: 14),
          DropdownButtonFormField<String>(
            initialValue: selectedSourceApp,
            decoration: const InputDecoration(labelText: 'تطبيق مصدر الصوت'),
            items: [
              const DropdownMenuItem(value: '', child: Text('كل التطبيقات المسموح بها')),
              if (configuredSourceApp.isNotEmpty && !hasConfiguredSourceApp)
                DropdownMenuItem(value: configuredSourceApp, child: Text('تطبيق غير متاح: $configuredSourceApp', overflow: TextOverflow.ellipsis)),
              ...captureApps.map((app) => DropdownMenuItem(value: app['packageName']!, child: Text(app['label'] ?? app['packageName']!, overflow: TextOverflow.ellipsis))),
            ],
            onChanged: running ? null : (v) { if (v != null) { _save('targetApp', v); } },
          ),
          const SizedBox(height: 14),
          DropdownButtonFormField<String>(
            initialValue: _dialects.containsKey(settings['dialect']) ? settings['dialect'] as String : 'iraqi',
            decoration: const InputDecoration(labelText: 'اللهجة العربية'),
            items: _dialects.entries.map((e) => DropdownMenuItem(value: e.key, child: Text(e.value))).toList(),
            onChanged: (v) { if (v != null) { _save('dialect', v); } },
          ),
          const SizedBox(height: 12),
          DropdownButtonFormField<String>(
            initialValue: ['AUTO','FAST','ACCURATE'].contains(settings['quality']) ? settings['quality'] as String : 'AUTO',
            decoration: const InputDecoration(labelText: 'موازنة السرعة والدقة'),
            items: const [DropdownMenuItem(value: 'AUTO', child: Text('تلقائي')), DropdownMenuItem(value: 'FAST', child: Text('سريع')), DropdownMenuItem(value: 'ACCURATE', child: Text('دقيق'))],
            onChanged: (v) { if (v != null) { _save('quality', v); } },
          ),
        ]))),
        const SizedBox(height: 14),
        Card(child: Padding(padding: const EdgeInsets.all(16), child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
          const Text('مستوى الصوت', style: TextStyle(fontSize: 17, fontWeight: FontWeight.bold)),
          _volumeControl('صوت الدبلجة', 'dubVolume', 'dubMuted'),
          const ListTile(
            contentPadding: EdgeInsets.zero,
            leading: Icon(Icons.info_outline, color: Colors.white54),
            title: Text('صوت الفيلم الأصلي يتحكم به مشغّل الفيديو أو أزرار الهاتف؛ Android لا يتيح خفض صوت كل تطبيق خارجي بشكل مستقل وآمن.', style: TextStyle(fontSize: 12, color: Colors.white60)),
          ),
          OutlinedButton.icon(onPressed: _overlayPermission, icon: const Icon(Icons.picture_in_picture_alt), label: const Text('إذن النافذة العائمة')),
          OutlinedButton.icon(onPressed: () async {
            try {
              if (runtime['overlay'] == true) {
                await _native.invokeMethod('stopOverlay');
                if (mounted) { setState(() => runtime['overlay'] = false); }
              } else {
                await _native.invokeMethod('startOverlay');
                if (mounted) { setState(() => runtime['overlay'] = true); }
              }
            } on PlatformException catch (e) { _message(e.message ?? 'تعذر تشغيل النافذة.'); }
          }, icon: const Icon(Icons.open_in_new), label: Text(runtime['overlay'] == true ? 'إخفاء النافذة العائمة' : 'إظهار النافذة العائمة')),
        ]))),
        const SizedBox(height: 14),
        FilledButton.icon(onPressed: busy ? null : (running ? _stop : _start), icon: Icon(running ? Icons.stop_circle : Icons.play_circle),
          label: Text(busy ? 'يرجى الانتظار...' : running ? 'إيقاف كل الخدمات' : 'بدء الترجمة والدبلجة'), style: FilledButton.styleFrom(padding: const EdgeInsets.all(16))),
        const SizedBox(height: 12),
        if ((runtime['translation'] ?? '').toString().isNotEmpty) _textCard('الترجمة', runtime['translation'].toString()),
        if ((runtime['source'] ?? '').toString().isNotEmpty) _textCard('النص الأصلي', runtime['source'].toString()),
        const Padding(padding: EdgeInsets.all(8), child: Text('يلزم اتصال بالإنترنت ومفتاح Gemini. إذن RECORD_AUDIO مطلوب من Android لالتقاط تشغيل التطبيقات، لكن التطبيق يستخدم الصوت الداخلي ولا يفتح المايكروفون. التقاط الصوت يعتمد أيضاً على سماح التطبيق المصدر.', textAlign: TextAlign.center, style: TextStyle(color: Colors.white60, fontSize: 12))),
      ]),
    );
  }

  Widget _statusCard(bool running) => Card(color: running ? const Color(0xFF12352F) : const Color(0xFF171E2B), child: Padding(padding: const EdgeInsets.all(16), child: Row(children: [
    Icon(running ? Icons.radio_button_checked : Icons.radio_button_unchecked, color: running ? Colors.greenAccent : Colors.white54),
    const SizedBox(width: 12), Expanded(child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
      Text(running ? 'الخدمة تعمل' : 'الخدمة متوقفة', style: const TextStyle(fontWeight: FontWeight.bold)),
      Text((runtime['connection'] ?? 'Disconnected').toString(), style: const TextStyle(color: Colors.white70, fontSize: 12)),
      Text('رفع ${_rate(runtime['uploadBps'])}  •  تنزيل ${_rate(runtime['downloadBps'])}', style: const TextStyle(color: Colors.white54, fontSize: 11)),
    ])),
  ])));

  String _rate(dynamic raw) {
    final bytes = (raw as num?)?.toDouble() ?? 0;
    if (bytes >= 1024) { return '${(bytes / 1024).toStringAsFixed(1)} KB/s'; }
    return '${bytes.round()} B/s';
  }

  Widget _volumeControl(String label, String valueKey, String muteKey) {
    final value = ((settings[valueKey] as num?)?.toDouble() ?? 1).clamp(0.0, 1.0).toDouble();
    final muted = settings[muteKey] == true;
    return Column(children: [
      Row(children: [Expanded(child: Text(label)), Text('${(value * 100).round()}%'), IconButton(icon: Icon(muted ? Icons.volume_off : Icons.volume_up), onPressed: () => _save(muteKey, !muted))]),
      Slider(value: value, onChanged: (v) => setState(() => settings[valueKey] = v), onChangeEnd: (v) => _save(valueKey, v)),
    ]);
  }

  Widget _textCard(String title, String value) => Card(child: Padding(padding: const EdgeInsets.all(14), child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [Text(title, style: const TextStyle(color: Colors.tealAccent)), const SizedBox(height: 6), Text(value)])));

  void _openSettings() => Navigator.of(context).push(MaterialPageRoute(builder: (_) => SettingsPage(
    initial: Map<String, dynamic>.from(settings),
    onSave: (key, value) async { await _save(key, value); },
  )));
}

class SettingsPage extends StatefulWidget {
  const SettingsPage({super.key, required this.initial, required this.onSave});
  final Map<String, dynamic> initial;
  final Future<void> Function(String, dynamic) onSave;
  @override
  State<SettingsPage> createState() => _SettingsPageState();
}

class _SettingsPageState extends State<SettingsPage> {
  late Map<String, dynamic> values;
  late TextEditingController keyController;
  @override
  void initState() { super.initState(); values = widget.initial; keyController = TextEditingController(text: (values['apiKey'] ?? '').toString()); }
  @override
  void dispose() { keyController.dispose(); super.dispose(); }
  Future<void> save(String k, dynamic v) async { await widget.onSave(k, v); if (mounted) { setState(() => values[k] = v); } }

  @override
  Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(title: const Text('الإعدادات')),
    body: ListView(padding: const EdgeInsets.all(16), children: [
      const Text('الاتصال والترجمة', style: TextStyle(fontSize: 18, fontWeight: FontWeight.bold)),
      TextField(controller: keyController, obscureText: true, decoration: const InputDecoration(labelText: 'مفتاح Gemini API', helperText: 'يُحفظ مشفّراً على الجهاز.'), onSubmitted: (v) => save('apiKey', v.trim())),
      Align(alignment: Alignment.centerLeft, child: TextButton.icon(onPressed: () => save('apiKey', keyController.text.trim()), icon: const Icon(Icons.save), label: const Text('حفظ المفتاح'))),
      const Padding(padding: EdgeInsets.only(top: 6), child: Text('ملاحظة: الصوت المستخدم حالياً واحد للجلسة؛ فصل صوت مستقل لكل شخصية لم يُنفّذ بعد.', style: TextStyle(color: Colors.white60, fontSize: 12))),
      const Divider(height: 32),
      const Text('مربع الترجمة', style: TextStyle(fontSize: 18, fontWeight: FontWeight.bold)),
      _slider('عدد الأسطر', 'subtitleLines', 1, 8, divisions: 7, whole: true),
      _slider('حجم الخط', 'fontSize', 10, 32),
      _slider('شفافية النص', 'textAlpha', 0, 1),
      _slider('شفافية الخلفية', 'backgroundTransparency', 0, 100),
      _slider('المسافة بين الأسطر', 'lineSpacing', 0, 16),
      _slider('المسافة بين الكلمات', 'wordSpacing', 0, 3, whole: true),
      DropdownButtonFormField<int>(
        initialValue: (values['textColor'] as num?)?.toInt() ?? 0xFFFFFFFF,
        decoration: const InputDecoration(labelText: 'لون النص'),
        items: const [DropdownMenuItem(value: 0xFFFFFFFF, child: Text('أبيض')), DropdownMenuItem(value: 0xFFFFFF00, child: Text('أصفر')), DropdownMenuItem(value: 0xFF53D6C5, child: Text('فيروزي')), DropdownMenuItem(value: 0xFFFF8080, child: Text('وردي فاتح'))],
        onChanged: (v) { if (v != null) { save('textColor', v); } },
      ),
      DropdownButtonFormField<int>(
        initialValue: (values['backgroundColor'] as num?)?.toInt() ?? 0xFF080D1A,
        decoration: const InputDecoration(labelText: 'لون خلفية الترجمة'),
        items: const [DropdownMenuItem(value: 0xFF080D1A, child: Text('داكن')), DropdownMenuItem(value: 0xFF000000, child: Text('أسود')), DropdownMenuItem(value: 0xFF173B3A, child: Text('أخضر داكن')), DropdownMenuItem(value: 0xFF202040, child: Text('أزرق داكن'))],
        onChanged: (v) { if (v != null) { save('backgroundColor', v); } },
      ),
      DropdownButtonFormField<String>(initialValue: (values['displayMode'] ?? 'BOTH').toString(), decoration: const InputDecoration(labelText: 'عرض النص'), items: const [DropdownMenuItem(value: 'BOTH', child: Text('الأصلي والترجمة')), DropdownMenuItem(value: 'TRANSLATION', child: Text('الترجمة فقط')), DropdownMenuItem(value: 'SOURCE', child: Text('الأصلي فقط'))], onChanged: (v) { if (v != null) { save('displayMode', v); } }),
      const Divider(height: 32),
      const Text('الصوت والتأخير', style: TextStyle(fontSize: 18, fontWeight: FontWeight.bold)),
      _slider('سرعة الدبلجة', 'dubbingSpeed', 0.75, 1.25),
      _slider('تأخير الترجمة بالمللي ثانية', 'delayMs', 0, 1000, whole: true),
      const SizedBox(height: 20),
      OutlinedButton.icon(
        onPressed: () async {
          try { await _native.invokeMethod('shareErrorReport'); }
          on PlatformException catch (e) {
            if (context.mounted) { ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.message ?? 'تعذر إعداد التقرير.'))); }
          }
        },
        icon: const Icon(Icons.bug_report_outlined),
        label: const Text('مشاركة تقرير خطأ بموافقتي'),
      ),
      const Text('الخصوصية: يُرسل الصوت إلى Google Gemini لمعالجته أثناء الجلسة. لا تُحفظ التسجيلات أو الترجمة كسجل محلي تلقائياً. تقرير الخطأ لا يُشارك إلا بعد اختيارك جهة المشاركة.', style: TextStyle(color: Colors.white60)),
      const SizedBox(height: 10),
      const Text('بعض التطبيقات تمنع التقاط صوتها بسبب حماية المحتوى؛ لذلك لا يمكن ضمان الالتقاط من Netflix أو كل مشغّل خارجي.', style: TextStyle(color: Colors.white60)),
    ]),
  );

  Widget _slider(String label, String key, double min, double max, {int? divisions, bool whole = false}) {
    final raw = (values[key] as num?)?.toDouble() ?? min;
    final value = raw.clamp(min, max).toDouble();
    return Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
      Row(children: [Expanded(child: Text(label)), Text(whole ? value.round().toString() : value.toStringAsFixed(2))]),
      Slider(value: value, min: min, max: max, divisions: divisions ?? ((max - min) > 20 ? 40 : null), onChanged: (v) => setState(() => values[key] = whole ? v.round() : v), onChangeEnd: (v) => save(key, whole ? v.round() : v)),
    ]);
  }
}
