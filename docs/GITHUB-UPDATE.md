# Updating the supplied 2.8.1 repository to 2.9.3

This complete source package was compared with the supplied Iskrio-main.zip. Upload the extracted contents at the repository root, where app/, gradle/ and README.md belong. Do not commit the transport ZIP or introduce an extra nested project folder. Preserve .git when updating a local clone.

## Delete three obsolete files

Uploading replacements does not remove old files from GitHub. Delete:

```text
app/src/main/java/sk/iskrio/studio/TextCameraActivity.java
app/src/main/assets/ocr/eng.traineddata
app/src/main/assets/ocr/slk.traineddata
```

The old activity uses removed CameraX dependencies and must not remain in the new source tree. The old two models are replaced by the current bundled set.

## Included updates

- Current 2.9.3/code 26 Java/JavaScript source, tests, synthetic fixtures and pinned OCR assets.
- External-camera result recovery, automatic multi-script OCR with measured precision models, eligible single-pass MP4 preview/export and bounded concurrent YouTube ranges.
- 30-minute/2-GiB limits, updated architecture/privacy/testing/licensing/release documentation and verification scope.
- Five fresh 2.9.3 UI screenshots using original synthetic demo content, with provenance.
- Existing issue/PR templates, repository guidance and the dependency-free JS test runner.

No builds, APKs, SDK paths, IDE caches, .git history, private signing/recovery material or internal reverse-engineering dumps are included. Build/sign release APKs separately with the original release key for compatible updates. Preserve required dependency source access/notices with binary redistribution. No remote repository/release was modified automatically.
