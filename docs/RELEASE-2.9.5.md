# Release 2.9.5 checklist

1. Extract the incremental ZIP and upload its contents to the repository root, preserving paths. Do not upload the ZIP itself as source. No source deletions are required. Existing screenshots remain valid because the web editor assets are unchanged.
2. Confirm app/build.gradle has versionName 2.9.5 and versionCode 28. Commit the source update before creating the release/tag, so GitHub's automatic source archives match this APK.
3. Create a release named Iskrio 2.9.5 with tag `2.9.5` on the updated commit. Attach the separately supplied `Iskrio-2.9.5.apk`, not the source-update transport ZIP.
4. APK SHA-256: `d9277dbafba2e1165ecfbc8e95d52ca8e3fe433e8a5c49ba514cb92068f5f632`. Size: 125,952,945 bytes. Its original release certificate and disabled debugging were verified.
5. Retain the source access/build recipes and notices required by this project's [licensing guidance](../LICENSING.md). FFmpeg source information is in [FFMPEG-SOURCES.md](FFMPEG-SOURCES.md); Python/QuickJS/wrapper and the new pinned engine source are in [YOUTUBE-IMPORT.md](YOUTUBE-IMPORT.md) and [ytdlp-assets.json](ytdlp-assets.json). Existing public releases currently attach APKs only. This update does not fabricate a complete native source bundle or certify a byte-reproducible native build; preserve corresponding source access with the binary release.
6. Optional maintenance: gradlew is currently mode100644. Existing `bash ./gradlew` instructions work; if you want direct `./gradlew` execution on Linux/macOS, commit `git update-index --chmod=+x gradlew`. Automated CI can be added later; no workflow or remote settings were changed here.

## Release description

## What's new

- More reliable public X/Twitter imports with an additional extraction path.
- Updated the bundled media extractor.
- Clearer errors for unavailable, restricted, blocked or rate-limited sources.
- Improved YouTube redirects and automatic refresh of expired media links.
- Preserve audio, frame rate and quality when refreshing downloads.
- Better detection of incomplete downloads, with improved retries, cancellation and cleanup.

Editing and export remain fully offline. No new Android permissions were added.

This is a signed release with debugging disabled.
