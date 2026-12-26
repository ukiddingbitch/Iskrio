# Incremental GitHub update — 2.9.4 to 2.9.5

The supplied Iskrio-main.zip matches the public main tree at commit `6b5b11a821f2b5afcebb544e93741d066f79c779` byte for byte. This package contains only new/replacement public files for 2.9.5/code28; it is not a standalone Android project.

Extract the ZIP and upload its contents at the repository root where app/, docs/ and README.md already exist. Preserve every existing file that is absent from the update. No deletions are required. Create release/tag 2.9.5 only after the updated source has been committed; use [RELEASE-2.9.5.md](RELEASE-2.9.5.md) for assets and release text.

README layout, existing screenshots, issue/PR templates, licensing and public documentation are preserved or updated for the new version. Historical internal diagnostics, builds, APKs, SDK/IDE settings and private signing/recovery material are excluded. APK is supplied separately. No remote repository/release was modified automatically.

## Included files

27 replacement files and 9 new files.

```text
CHANGELOG.md
README.md
SECURITY.md
app/build.gradle
app/src/androidTest/java/sk/iskrio/studio/ImportAuditChecks.java
app/src/androidTest/java/sk/iskrio/studio/OfflineMediaTest.java
app/src/androidTest/java/sk/iskrio/studio/OverlayExportChecks.java
app/src/main/java/sk/iskrio/studio/ExtractorProxy.java
app/src/main/java/sk/iskrio/studio/ImportFailure.java
app/src/main/java/sk/iskrio/studio/ImportTransport.java
app/src/main/java/sk/iskrio/studio/LinkImporter.java
app/src/main/java/sk/iskrio/studio/MainActivity.java
app/src/main/java/sk/iskrio/studio/PageMediaResolver.java
app/src/main/java/sk/iskrio/studio/XMedia.java
app/src/main/java/sk/iskrio/studio/YouTubeExtractor.java
app/src/main/java/sk/iskrio/studio/YouTubeUrl.java
app/src/main/res/raw/ytdlp
app/src/test/java/sk/iskrio/studio/ImportFailureTest.java
app/src/test/java/sk/iskrio/studio/ImportTransportTest.java
app/src/test/java/sk/iskrio/studio/LinkResolutionTest.java
app/src/test/java/sk/iskrio/studio/PageMediaResolverTest.java
app/src/test/java/sk/iskrio/studio/XMediaTest.java
app/src/test/java/sk/iskrio/studio/YouTubeUrlTest.java
docs/ARCHITECTURE.md
docs/FFMPEG-SOURCES.md
docs/GITHUB-UPDATE.md
docs/IMPORT-AUDIT-2.9.5.md
docs/PRIVACY.md
docs/RELEASE-2.9.5.md
docs/RELEASE.md
docs/REPOSITORY.md
docs/TESTING.md
docs/VERIFICATION.md
docs/YOUTUBE-IMPORT.md
docs/verification-2.9.5/import-audit.json
docs/ytdlp-assets.json
```
