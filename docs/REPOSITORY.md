# GitHub repository settings

- Name: `iskrio`
- Visibility: **Public**
- Description: An offline-first Android studio for memes, GIFs, video, audio and photo-to-text. Multitrack editing, local OCR and exports, with optional media imports.
- Homepage: leave blank until a real project website exists.

## Topics

GitHub supports at most 20 topics. These 20 use lowercase letters and hyphens:

```text
android, android-app, offline-first, video-editor, video-editing, meme-generator, gif-editor, gif-maker, image-editor, audio-editor, timeline-editor, ffmpeg, ffmpegkit, java, javascript, android-webview, privacy, open-source, ocr, youtube-downloader
```

[GitHub topic rules](https://docs.github.com/en/repositories/managing-your-repositorys-settings-and-features/customizing-your-repository/classifying-your-repository-with-topics)

## Uploading the source

Create an empty public repository named `iskrio`. Do not generate another README or license when creating it: those files already exist here. Upload the contents of this source folder at the repository root, or initialize Git locally and push it. If using Git on Windows, preserve executable permission for the wrapper with `git update-index --chmod=+x gradlew` after staging it.

The ZIP is a transport copy: extract it and commit the source files, rather than committing the ZIP itself. Build outputs, SDK paths, IDE caches and signing keys are intentionally omitted. Release attachments belong outside the normal source tree.

For a binary release, build/review with the current source and your signing key, attach the APK and matching source access/native archive, and preserve notices. The historical 2.7.1 APK was release-signed with debugging disabled; 2.7.0 was debug-signed. This 2.9.5 source-only update contains no APK. A signed 2.9.5 APK was built and verified separately with debugging disabled and the original release certificate. Preserve the release key for future updates; see RELEASE.md. No repository, release or external upload has been created automatically.

For the supplied 2.9.4 repository, follow GITHUB-UPDATE.md. This incremental 2.9.5 update needs no deletions. Upload the source update before creating tag 2.9.5. See RELEASE-2.9.5.md.
