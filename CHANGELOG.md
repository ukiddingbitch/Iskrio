# Changelog

## 2.8.1

- Use an in-app offline CameraX screen for Take photo, with runtime Camera permission and clear cancellation/denial handling.
- Keep the source photo visible above recognized text for camera captures and imported images; add a larger photo viewer with 100–400% zoom and separate photo removal.
- Fix OCR activity recovery so interrupted processing cannot leave future imports blocked. Preserve pending picker/camera results across recreation.
- Bound local preview images and keep photos/text out of project backups.
- Add OCR photo UI and Android lifecycle regression checks.

## 2.8.0

- Add bundled English/Slovak offline text recognition from photos.
- Add public YouTube video and audio-only import using bundled yt-dlp and guarded HTTPS sessions.
- Fix video/audio speed selections being stored as strings instead of numbers.
- Guard native callbacks during WebView reload.



## 2.7.1

- Add a dedicated private-key release signing configuration without committing credentials.
- Explicitly disable application and JNI debugging in release builds; existing conditional WebView debugging is also off.
- Keep debug builds available for development and retain the current optimizer/media/editor behavior.
- Increment versionCode to 20 and versionName to 2.7.1.
- Add a local DPAPI-aware Windows release build helper and public signing/upgrade instructions.

## 2.7.0

Subtitle/autosave validation, shared backup capacity, rotated preview fitting, timing-preserving audio detachment and mixed-media Freeze fixes. See TESTING.md in docs for existing verification scope.
