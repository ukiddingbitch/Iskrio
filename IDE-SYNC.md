# Android Studio dependency synchronization

## Resolved on November 18, 2026

Android Studio had restored a cached project model and skipped Gradle synchronization. Command-line compilation found the dependencies, while the editor reported unresolved okhttp3/OkHttpClient and com.arthenica symbols. A full IDE Gradle synchronization refreshed the model. The Android OkHttp dependency is now declared explicitly as com.squareup.okhttp3:okhttp-android:5.5.1, avoiding an extra multiplatform facade during IDE import.

The maintained FFmpeg coordinate remains dev.ffmpegkit-maintained:ffmpeg-kit-full-gpl:8.1.9. Its Java API intentionally uses the com.arthenica.ffmpegkit package; do not rename those imports to the Maven group name.

After the dependency change, Android Studio completed synchronization successfully and its Project Errors view reported "No errors found by the IDE". Offline assembleDebug, all 44 JVM tests and lintDebug passed; lint had 0 errors. Runtime application assets and native libraries are unchanged by this dependency-model correction.

## When opening or updating the project

1. Open the Iskrio folder containing settings.gradle, not an individual Java file or the parent download folder.
2. Let the initial Gradle synchronization finish. On a new computer, allow dependency downloads for the development environment.
3. After changing dependencies or replacing source externally, choose File > Sync Project with Gradle Files (Ctrl+Shift+O). Building an APK alone does not always refresh the IDE model.
4. Use Android Studio's bundled Gradle JDK. Cached dependencies allow subsequent offline builds; the installed application's offline behavior is independent of development-time downloads.

Yellow inspections such as an unused field, ignored File.delete return value or the valid MP4 signature ftyp are separate from missing-library compilation errors. No blanket inspection suppression, cache deletion or fake replacement API was used.

OkHttp's publication model is documented in the [upstream README](https://github.com/square/okhttp/blob/master/README.md).
