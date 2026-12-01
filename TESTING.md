# Testing

## Self-contained checks

```sh
bash ./gradlew assembleDebug testDebugUnitTest lintDebug
node tools/test-js.mjs
```

Use gradlew.bat on Windows. Java tests use small synthetic metadata fixtures in app/src/test/resources/. The JavaScript suites use Node's standard library only. The 2.8.1 source passed 66 JVM tests and nine JavaScript suites; Android lint reported zero errors. Portrait-orientation/JavaScript warnings include intentional app behavior.

## Recorded runtime verification

The owned x86_64 Android API 37 emulator was used for subtitle save/library loading, native Freeze with following audio and Undo/Redo, ramp/reverse/constant audio detachment, a four-project/65-media backup restoration, and rotated preview/export comparison. The independent decoder accepted the generated AAC assets. Browser UI checks covered images, personal templates, GIFs, editing, exports and editable backups.

The earlier 2.6 audit also exercised a 45-case native export matrix and fully decoded 52 generated media files; 2.7 used focused regressions rather than repeating that entire matrix. Raw historical debug dumps, personal paths and downloaded source media are not committed in this public copy.

## Optional native audio integration runner

`app/src/androidTest/.../OfflineMediaTest.java` is an existing fixture-driven instrumentation runner, not a zero-setup general UI suite. Build its APK with `assembleDebugAndroidTest` and install the debug app and test APK on a disposable emulator.

Its offline mode expects an indexed MP4 with AAC audio at app-private `cache/Iskrio25-range.mp4` (the historical fixture name). The video payload should be substantially larger than the audio because the runner asserts that selective audio reads use less than half of the source bytes. Generate your own redistributable fixture with FFmpeg, push it to `/data/local/tmp/`, then copy it into the debug app's cache with `adb shell run-as sk.iskrio.studio cp ...`.

Run:

```sh
adb shell am instrument -w sk.iskrio.studio.test/sk.iskrio.studio.OfflineMediaTest
```

The optional `-e audioUrl HTTPS_URL` argument exercises a public HTTPS indexed audio source instead; external services and range support can change. It deliberately contacts that host. Never use private/signed URLs in public logs.

## Remaining scope

Physical ARM hardware, API 26 runtime behavior, long 4K/60 exports, storage exhaustion, all codec variants, all external hosts and every edit combination are not exhaustively verified. A native decode success does not establish visual parity. Validate the changed interaction and export content as well as stream integrity.

## Release packaging verification — 2.7.1

Release and debug variants are built separately. Signing, manifest flags, WebView debugging behavior and a release launch are checked in addition to the existing JVM/JavaScript suites. Release packaging keeps minification disabled to preserve the tested editor/native behavior. See RELEASE.md.

## OCR/camera verification — 2.8.1

On the x86_64 emulator with networking disabled, checks covered English/Slovak recognition and bounded local JPEG previews. Actual UI checks covered Camera permission denial/retry/grant, the in-app preview/capture, automatic return with a visible photo and OCR text, image selection through DocumentsUI, photo zoom and camera cancel preserving the previous result. Activity recreation was exercised during processing, a pending picker and pending camera return. See verification-2.8.1/.

The dependency-free ocr-ui suite checks photo display, text escaping, external-image URL rejection, editing/copy/clear, photo removal and bounded zoom. speed-input covers numeric video/audio speed selections and rollback. Version 2.8.0 recorded live Tenor/Giphy/direct MP4 and public YouTube imports, audio-only output, cancellation and a decoded 2x export. These services were not re-downloaded for the camera-only fix. See verification-2.8/results.json.

The optional self-contained OCR instrumentation modes are:

```sh
adb shell am instrument -w -e feature ocr sk.iskrio.studio.test/sk.iskrio.studio.OfflineMediaTest
adb shell am instrument -w -e feature ocr-lifecycle sk.iskrio.studio.test/sk.iskrio.studio.OfflineMediaTest
```

Install the debug app/test APK on a disposable emulator first. These modes generate their own synthetic image and do not need the audio-range fixture. The lifecycle test launches/recreates activities and resets the test app's activity task. Camera hardware/permission behavior still needs UI/device checks. Always select the intended disposable emulator serial when several devices are connected.
