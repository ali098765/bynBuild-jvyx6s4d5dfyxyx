# FAYROOZ MOTARJEM — Release gate (30 requirements)

This is an engineering checklist, not a claim of completion. `Source path` means code exists; it does not mean the feature has passed an Android-device test. No release ZIP or APK should be called complete until every required row has test evidence.

| # | Requirement | Current implementation state | Evidence still required / blocker |
|---:|---|---|---|
| 1 | Faithful translation | Gemini 3.8 Live system instructions request no omissions, additions, sanitization, and context-aware translation. | Multilingual scene test set and human review for meaning, profanity, idioms, and context. |
| 2 | Streaming speed | 10 ms nominal PCM chunks, streaming WebSocket, selectable speed/accuracy prompt, bounded audio queue. | Measure end-to-end first-word latency, jitter, stale-content handling, and weak-network behavior on devices. |
| 3 | Male/female speaker detection | Not implemented. | Needs reliable diarization plus gender/voice classification; Gemini transcription events currently do not supply a verified speaker identity. |
| 4 | Separate gendered character voices and emotion | One Gemini prebuilt voice is configured per session; model prompt asks to preserve emotion. | Per-speaker voice routing and tests for whisper/shout/laughter/crying are not implemented. |
| 5 | Duplicate playback and correction handling | Audio queue is bounded and cleared on reconnect/error; own app UID is excluded from capture; text merger preserves repeated utterances. | No source segment IDs to reliably distinguish a repeated API chunk from a genuinely repeated word; correction cancellation and overlap tests remain. |
| 6 | Floating subtitle window | Existing Android overlay supports move, resize by edge zones, persisted geometry, line count, font, color, transparency, and spacing. Flutter controls added for available preferences. | Full touch/UI tests, speaker labels, independent width/height persistence verification, and accessibility tests. |
| 7 | Arabic dialects | Flutter selector and prompt rules include Iraqi, MSA, and major regional varieties. | Human evaluation for every listed dialect; prompt guidance does not guarantee perfect dialect output. |
| 8 | Audio quality and synchronization | PCM playback, playback-rate control, low-latency AudioTrack, bounded queue; prompt requests emotional cues and complete words. | Duration alignment, clipping, scene-cut continuity, noise handling, and real recordings need device tests. |
| 9 | Weak or interrupted internet | WebSocket reconnect uses capped exponential backoff and keeps retrying until the user stops; stale audio is not replayed after reconnect. | Network-loss/recovery test matrix; no offline translation model is bundled. |
| 10 | Character identity and relationships | Context is retained within a live Gemini session only. | Persistent character diarization, relationship graph, identity recall across later scenes, and speaker-name overlay are not implemented. |
| 11 | Difficult dialogue | Prompt asks for context, idiom, sarcasm, and technical terms; discourages guessing. | Medical/scientific/technical benchmark and human review. |
| 12 | Audio controls | Dubbing volume, mute, and playback speed persist. | Independent external source-app volume cannot be controlled through public playback-capture APIs; the app intentionally does not expose a fake control. |
| 13 | Source apps | MediaProjection + AudioPlaybackCapture; optional package UID filter for installed launcher apps. | YouTube/browser/player tests. Netflix/DRM and apps that disallow capture cannot be guaranteed. |
| 14 | Dark Arabic RTL UI | Flutter Material 3 dark theme and RTL direction configured. | Device-level layout, font scaling, accessibility, and screen-size tests. |
| 15 | Privacy | Audio is streamed from memory; no local audio file or automatic translation history; encrypted API key; explicit share chooser for reports. | Security review and traffic inspection; Google receives the audio needed for cloud processing. |
| 16 | Battery and memory | Short audio chunks and bounded playback queue. | Battery, memory, thermal, and long-session profiling on physical devices. |
| 17 | Original and translated text | Flutter mode selector and live source/translation text cards; overlay supports source/translation/both. | Long-session, partial transcript, and short-sentence retention tests. |
| 18 | Automatic recovery | WebSocket reconnect and service exception handling exist. | Failure-injection tests for socket, AudioRecord, AudioTrack, and MediaProjection revocation. |
| 19 | Stable Gemini model | Configured `models/gemini-3.8-live` (GA/stable in current Google documentation). | Verify current API availability and run authenticated live session with a real user key. |
| 20 | Settings survive updates | Android DataStore persists settings; API key encrypted. | Upgrade/migration tests across installed APK versions. |
| 21 | Operating modes | Translation-only, dubbing-only, and combined mode selection; stop action also stops overlay. | Live mode-switch and stop-all device tests. |
| 22 | Speed/accuracy balance | AUTO/FAST/ACCURATE prompt modes. | Benchmark quality and latency; model behavior must be reviewed. |
| 23 | Source languages | Empty source language means automatic detection; prompt requests mixed-language handling. The current stable Live model documents 24 supported languages, so this does not prove coverage of every language. | Coverage tests across source languages and code-switching scenes. |
| 24 | Per-app profiles | Selected app package and a DataStore/SharedPreferences profile store are wired; capture can filter by selected UID. | Switching profiles, reinstall/uninstall, and live-session behavior need device tests. |
| 25 | Translation history | No persistent history is written by this implementation. | Verify no accidental persistence in logs, backups, or crash files. |
| 26 | Update approval | No silent updater or auto-installer is included; APK is a user-triggered GitHub Actions artifact. | If update checking is later added, require explicit user confirmation. |
| 27 | Network status/speed | Live connection status and WebSocket upload/download byte rates are exposed. | Verify rates and offline state on Wi-Fi/mobile networks. |
| 28 | Error reports | Local report opens Android share chooser; no report is sent automatically. | Confirm the chooser content excludes API key, audio, and transcripts. |
| 29 | Permissions | Runtime request for playback-capture permission and notification permission; overlay permission is requested separately. | Review each Android version and remove any unnecessary permission. |
| 30 | Build and tests | Flutter project structure, Flutter tests, native Kotlin unit tests, and CI build workflow are configured. | Flutter SDK/Gradle downloads are unavailable in this execution environment; GitHub Actions must pass analyze, tests, and APK build, then APK must be installed and tested on a phone. |

## Release gate

The project is **not complete** while any requirement above lacks implementation or the stated evidence. In particular, requirements 3, 4, and 10 are not implemented; requirement 12 is only partially possible under Android's public APIs; and the complete Flutter/Android build and device test have not yet passed.
