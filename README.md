<h1 align="center">Iskrio</h1>
<p align="center"><strong>Make memes. Cut videos. Create GIFs. Keep your work local.</strong></p>
<p align="center">Android 8.0+ · Portrait editor · Java + JavaScript · Version 2.9.5</p>

Iskrio is an open-source Android creative studio with meme, image, GIF, video and audio editing in one app. Editing, playback, rendering and export run on the device. There are no ads, accounts, subscriptions, app watermarks or generative AI tools.

Optional **Import link** downloads supported public media only after you turn on the app's Internet access switch. The importer closes its network session and turns the switch off before local processing. The first developer build needs Internet access to obtain its dependencies.

## Screenshots

<table>
<tr><th>My creations</th><th>Meme editor</th><th>GIF editor</th><th>Track editor</th></tr>
<tr>
<td><img src="docs/screenshots/my-creations.png" width="210" alt="Iskrio project library with four original demo creations"></td>
<td><img src="docs/screenshots/meme-editor.png" width="210" alt="Meme editor with text styling over an original geometric landscape"></td>
<td><img src="docs/screenshots/gif-editor.png" width="210" alt="GIF editor with frame timeline and animation controls"></td>
<td><img src="docs/screenshots/track-editor.png" width="210" alt="Track editor with layered media, timed text and an audio waveform"></td>
</tr>
</table>

These screenshots render the 2.9.3 web editor assets, unchanged through 2.9.5, in Chromium with original synthetic demo projects. They are UI captures, not physical-device photographs; Android rendering can differ. The Text preview uses a synthetic source image and a supplied demo result. Actual offline OCR was checked separately in the native regression corpus. No personal media or downloaded social-media posts are included.

<p align="center"><img src="docs/screenshots/text-recognition.png" width="290" alt="Current Text page with a synthetic source image and continuous editable text"></p>

## New in 2.9.5

- More reliable public X/Twitter imports through an additional first-party extraction path.
- Updated bundled yt-dlp, clearer source errors, safer retries and complete-download checks.
- Improved YouTube redirects and one-time refresh of expired media links while retaining known video/audio quality.
- Stronger cancellation and cleanup, with existing offline editing/export and permissions preserved.

Real video, audio-only, GIF and image downloads were verified. Platform availability still depends on the source; see [the import audit](docs/IMPORT-AUDIT-2.9.5.md) for exact coverage.

## Previous update — 2.9.4

- Faster video exports with static text, stickers and images: prepare overlay pixels once and skip redundant encodes when Track ordering permits.
- Continuous, monotonic rendering progress and cancellation of the active export session.
- Preserve timed graphics, animated transforms, Track underlays, output quality and local processing.

A single 320x180 emulator fixture improved from 24.3 to 3.2 seconds; this is not a general phone benchmark. See [measured export checks](docs/FIXES-2.9.4.md).

## What you can make

- **Photo to text:** open the phone's camera or import an image; see the source photo above editable OCR results with automatic script detection, copy text and open the photo viewer with zoom. Recognition runs offline with bundled models.
- **Media imports:** supported public X/Twitter posts, YouTube video/Shorts links, Tenor, Giphy and direct HTTPS media; choose video with audio or audio only. YouTube imports use bundled yt-dlp within the explicit network gate.
- **Memes and images:** text, stickers, shapes, drawing, filters, color-key removal, charts, collages, canvas sizes and editable layers.
- **GIFs:** import original frames, timing, transparency and loops; change speed, reverse, reorder, remove frames and add overlays. Unchanged new GIF-editor imports can export the original GIF byte for byte.
- **Video timelines:** five starting Tracks, up to 20 Track containers, multiple items in a Track, trim, Split, duplicate, move, Freeze and Undo/Redo. Track 1 is the upper main layer.
- **Video adjustments:** crop directly in the preview, rotation/flips, fitting, fades, filters, local blur/pixelation regions, stabilization, speed changes, speed ramps and reverse. Sequence projects support nine transitions.
- **Audio:** waveform items inside Tracks, trim/Split, placement, volume, fades, pitch, EQ, noise reduction, normalization, effects, voiceover and timing-preserving detachment from ramped/reversed clips.
- **Motion and overlays:** timed text, stickers, keyframes, subtitles/SRT, up to three dedicated video overlays, circle masks and chroma key.
- **Exports:** MP4, GIF, PNG, JPEG, AAC/M4A, MP3, WAV and editable project/library backups. Export dimensions follow the project canvas automatically within encoder limits.

Templates start empty: add and reuse your own images. Projects and imported media stay in app-private storage; portable backups let you move editable work between installations.

## Run the project

Requirements:

- Android Studio with **JDK 25** available for the Gradle daemon; Java source compatibility is 17.
- Android SDK **Platform 37** and **Build Tools 36.0.0**.
- A **64-bit ARM or x86_64** device/emulator running Android 8.0 / API 26 or later. 32-bit-only devices are unsupported.
- An up-to-date Android System WebView.

1. Clone or download this repository and open its root folder in Android Studio.
2. Select JDK 25 for Gradle and allow Gradle Sync to download dependencies.
3. Install the requested SDK components if prompted.
4. Select the `app` configuration and run it on your device or emulator.

The committed Gradle wrapper pins Gradle 9.6.0; the build uses AGP 9.4.1. Android Studio creates your own `local.properties`. No machine-specific SDK path or signing key is included.

From a terminal:

```sh
# macOS / Linux
bash ./gradlew assembleDebug testDebugUnitTest lintDebug

# Windows PowerShell
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`. For a signed, non-debuggable release build, see [release instructions](docs/RELEASE.md). Keep keys and passwords outside Git.

## Tests

```sh
# Node.js 18+; no npm packages required
node tools/test-js.mjs
```

Version 2.9.5 passed **108 JVM tests**, **9 JavaScript suites**, debug/instrumentation assembly, signed release assembly and debug/release lint with zero errors (16 existing warnings). Eleven real downloads covered video, audio-only, GIF and images; seven video/audio cases also entered local editor storage. Deterministic tests covered interrupted ranges, partial files, rate limiting, storage, cancellation and cleanup. The signed release retains the original certificate with debugging disabled. Tests ran on the x86_64 emulator; physical ARM64 verification remains pending. Earlier camera/OCR/export checks are historical, not a new complete device matrix.

See [testing](docs/TESTING.md) for scope and optional native integration checks.

## Limits and current caveats

| Area | Limit / behavior |
| --- | --- |
| Complete video timeline | 30 minutes |
| Video/audio input | 30 minutes and 2 GiB per file |
| Main timeline | 20 video/photo items, 20 audio items, up to 20 Tracks |
| Dedicated overlays | 3 video overlays; up to 24 rasterized graphic layers in native export |
| Photo-to-text input | 40 MiB; automatic bundled multi-script OCR; editable results |
| YouTube input | Public video/Shorts up to 30 minutes and 2 GiB total; no live/login-only/DRM input |
| Original GIF import | 40 MiB, 900 frames, 2048 px per side; decoded-pixel/storage budgets apply |
| Edited GIF output | 40 MiB; encoding/frame/storage budgets apply |
| Native video/audio output | 2 GiB |
| Portable media backup | 2 GiB total; 2581 entries including metadata |
| Library | 60 projects and 100 personal templates; metadata size bounds apply |

Advanced effects can require a locally composed preview. Large/reversed/high-resolution projects need more working storage and processing time. The affected external-camera return and runtime behavior on the oldest supported Android version still need physical-device verification.

Original-byte GIF export applies to unchanged GIF-editor imports. GIFs placed in video Tracks are converted to video assets, and edited GIF/video compositions involve encoding. GIF has binary transparency and a 256-color palette per frame.

Link import depends on a public downloadable source. Authentication, private posts, DRM, some streaming formats and external service changes can prevent import. Audio-only MP4 import requires supported AAC sample indexing and byte-range support; it does not silently download a full video as fallback.

## Privacy and permissions

`INTERNET` and `RECORD_AUDIO` are declared. Take photo uses an external capture-capable camera app and a temporary private-file URI grant; the external app manages its own Camera permission. Iskrio does not declare `CAMERA`. Microphone permission is used for explicit local recording. Files use Android's document picker, with no broad storage permission. Photos and recognized text are processed locally and kept in the current session, outside project backups. The Internet switch is an application-level gate, not an Android firewall or temporary permission revocation.

See [privacy and permissions](docs/PRIVACY.md).

## Project layout

```text
app/src/main/java/       Android bridge, media storage, import and native rendering
app/src/main/assets/     Offline editor UI, JavaScript, styles, font and notices
app/src/test/            JVM tests, JavaScript tests and small synthetic fixtures
app/src/androidTest/     Native OCR, lifecycle and audio-range integration checks
app/src/main/res/        Android styles, app icon and bundled yt-dlp resource
gradle/                 Gradle wrapper and daemon JVM criteria
docs/                   Build, privacy, licensing and test documentation
tools/test-js.mjs       Dependency-free JavaScript test runner
```

## Updating an existing repository

For the supplied 2.9.4 repository, extract the 2.9.5 update ZIP and upload its contents at the repository root, where `app/`, `docs/` and `README.md` belong. Preserve existing files absent from this incremental update. No deletions are required. Follow [the update checklist](docs/GITHUB-UPDATE.md) and [release checklist](docs/RELEASE-2.9.5.md). APKs, signing keys, SDK paths and build caches stay outside the source tree.

## Contributing

Bug reports, reproducible test cases and focused improvements are welcome. Read [CONTRIBUTING.md](CONTRIBUTING.md). Keep editing/export local and preserve the existing limits, privacy controls and undoable workflows.

## License

Iskrio-authored source retains its [MIT license](LICENSE). The app links the GPL-enabled FFmpegKit engine and GPL yt-dlp Android wrapper, so the **combined distributed application is GPL version 3**, with dependency notices and source-access requirements. This is not an MIT-only APK.

Read [LICENSING.md](LICENSING.md), [COPYING-GPL-3.0.txt](COPYING-GPL-3.0.txt) and [native source information](docs/FFMPEG-SOURCES.md). Dependencies and the Manrope font retain their own licenses. APKs and the separate native build-source archive belong in release assets, not the Git source tree.
