# Native engine sources and licensing

Iskrio 2.9.3 links dev.ffmpegkit-maintained:ffmpeg-kit-full-gpl:8.1.9. Its GPL-enabled native engine requires the combined distributed application to comply with GPL version 3. Iskrio-authored source files retain the original MIT grant, which is GPL-compatible; native dependencies and fonts retain their own notices. The application source is supplied in this repository. The GPL text is in COPYING-GPL-3.0.txt and the app's license screen. Native dependency notices are bundled under assets/licenses/ffmpeg and in the upstream AAR resources.

The matching native wrapper, JNI code, Android build scripts, source version pins and patches are available in the pinned upstream source archive below. Binary releases must also retain corresponding native source access; this source-only package does not attach a new native source bundle. This is the upstream v8.1.9-lts-android source archive, not a claim of a byte-reproducible native rebuild.

- Release and binary/source tier definitions: https://github.com/ffmpegkit-maintained/ffmpeg/releases/tag/v8.1.9-lts-android
- Pinned source archive: https://github.com/ffmpegkit-maintained/ffmpeg/archive/refs/tags/v8.1.9-lts-android.zip
- Native build root: android-8.1-lts/
- Source locations and version pins: android-8.1-lts/scripts/source.sh and scripts/android/*.sh in that archive. These identify upstream FFmpeg and enabled codec/filter library sources; corresponding source downloads are directed by those build scripts.
- FFmpeg upstream source, as pinned by this release: https://github.com/FFmpeg/FFmpeg/tree/n8.1.3
- x264 source: https://code.videolan.org/videolan/x264
- x265 source: https://bitbucket.org/multicoreware/x265_git/
- Native library licenses: app/src/main/assets/licenses/ffmpeg/

All APK runtime processing is local. FFmpeg inputs are resolved to canonical private files and protocol-whitelisted to file/pipe. The media engine does not use a proprietary editor SDK or remote processing API. Photo-to-text separately uses the bundled local Tesseract models described in TEXT-RECOGNITION.md. Rebuilding Android Studio's APK uses the pinned Maven binary; rebuilding the native engine itself requires the upstream build environment and source downloads described in the supplied scripts.

When redistributing the combined APK, supply the corresponding application/native source access and notices with it. The previously verified upstream native source archive SHA-256 is:
097ab125ed973d80a88e3b6ddc81d25e2baddb8db4a8cf6ba91c861273aad31c
