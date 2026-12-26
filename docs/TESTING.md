# Testing

## Local checks

```sh
bash ./gradlew testDebugUnitTest compileDebugJavaWithJavac lintDebug
node tools/test-js.mjs
```

Use gradlew.bat on Windows. The clean source copy was checked without local.properties by supplying the SDK through ANDROID_HOME. Current source passes 108 JVM tests and nine dependency-free JavaScript suites. Debug/release lint on the development project reports zero errors and 16 warnings; debug assembly and release Java compilation passed. Debug tests require no private release credentials.

## Recorded native checks — 2.9.5

108 JVM tests and all nine JavaScript suites passed. Fifteen native audit cases completed: two deterministic fault groups, eleven real downloaded-and-decoded media cases, and two explicitly unsuccessful forms of the now-unavailable reported X post. Seven video/audio cases also passed local editor import. An instrumentation process completing successfully is not by itself a successful platform download.

`import-faults` and `transfer-faults` use deterministic synthetic fixtures. `import-live` with `mediaUrl=<public HTTPS URL>` performs real resolution/download/decode/import; `import-audio-live` selects audio only. Live modes intentionally contact the source and belong on a disposable emulator. They delete their downloaded media. See IMPORT-AUDIT-2.9.5.md and verification-2.9.5/import-audit.json for provenance, exact results and physical-device limits. Prior checks below were not repeated as a full camera/OCR/device matrix.

## Recorded native checks — 2.9.4

Offline emulator checks cover static and animated overlays, original Track occlusion, timing windows, selected-section exports, full MP4 video/audio decoding, non-silent PCM, GIF/PNG/WAV outputs and active-session cancellation. See FIXES-2.9.4.md and verification/export-2.9.4.json. Prior 2.9.3 native checks below were not repeated as part of this focused update.

`overlay-export` needs a redistributable H.264/AAC synthetic fixture at `cache/overlay-source.mp4`. For old/new image comparisons, run the current test APK against 2.9.3 first, then upgrade to 2.9.4 without clearing private cache. `overlay-formats` uses the same fixture for GIF/PNG/WAV checks. Tests modify app-private data and belong on a disposable emulator.

## Recorded native checks — 2.9.3

- Capture discovery, full-photo URI/ClipData recovery, preview/text delivery, cancellation/review/recreation and premature-result deferral.
- Automatic OCR on 24 multilingual synthetic images and 14 extra clear/soft JPEGs, without a worse character result in either comparison.
- Exact interrupted-range reconstruction, HTTP retry, space/size guards, overlapping requests, cancellation of every concurrent Call and temporary cleanup.
- Short export picture/timing/placement/audio comparisons, independent decoding and a complete 601-second export/audio extraction.
- A real public 490-second YouTube audiovisual import, independently decoded with both streams and a closed importer pool.

Public synthetic results are in verification-2.9.3/. FIXES-2.9.3.md records methods and uncertainty. No controlled network-speed multiplier is claimed. Physical affected-camera confirmation and a complete API 26-to-current/ARM device matrix remain pending. Synthetic OCR/decode success does not establish arbitrary real-paper or visual accuracy.

## Optional instrumentation

OfflineMediaTest is fixture-driven, not a zero-setup complete UI suite. Build/install the debug app and test APK on a disposable emulator. Select its serial explicitly; tests can recreate activities and modify the test app's private data.

```sh
bash ./gradlew assembleDebug assembleDebugAndroidTest
adb -s EMULATOR_SERIAL install -r app/build/outputs/apk/debug/app-debug.apk
adb -s EMULATOR_SERIAL install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s EMULATOR_SERIAL shell am instrument -w -e feature camera-routing sk.iskrio.studio.test/sk.iskrio.studio.OfflineMediaTest
adb -s EMULATOR_SERIAL shell am instrument -w -e feature camera-result sk.iskrio.studio.test/sk.iskrio.studio.OfflineMediaTest
adb -s EMULATOR_SERIAL shell am instrument -w -e feature transfer-faults sk.iskrio.studio.test/sk.iskrio.studio.OfflineMediaTest
adb -s EMULATOR_SERIAL shell am instrument -w -e feature ocr-benchmark sk.iskrio.studio.test/sk.iskrio.studio.OfflineMediaTest
```

These modes use synthetic data/bundled fixtures. Precision-trial mode skips models not selected for distribution. Export timing/duration and default audio-range modes need their input files in private cache; use redistributable fixtures. The default audio-range filename is Iskrio25-range.mp4, with indexed AAC and a substantially larger video payload, because selective audio reads are checked against source size.

Optional link/audioUrl/YouTube modes deliberately contact public sources. Never publish signed/private URLs, credentials or personal media. Current README screenshots are Chromium UI previews with synthetic demo state, separate from native OCR/device checks.
