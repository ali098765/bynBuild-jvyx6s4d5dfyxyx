import 'package:flutter_test/flutter_test.dart';
import 'package:fayrooz_motarjem/app_contract.dart';

void main() {
  test('Iraqi and MSA are selectable output dialects', () {
    expect(arabicDialectNames['iraqi'], 'العراقية');
    expect(arabicDialectNames['msa'], 'الفصحى');
  });

  test('the selector includes distinct regional Arabic varieties', () {
    expect(arabicDialectNames.length, greaterThanOrEqualTo(25));
    expect(arabicDialectNames.containsKey('mauritanian'), isTrue);
    expect(arabicDialectNames.containsKey('chadian'), isTrue);
  });

  test('all three requested operating modes exist', () {
    expect(dubbingModes, containsAll({'HYBRID', 'AUDIO_ONLY', 'SUBTITLE_ONLY'}));
  });

  test('quality choices are constrained to supported modes', () {
    expect(qualityModes, containsAll({'AUTO', 'FAST', 'ACCURATE'}));
  });
}
