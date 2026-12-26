# Changelog

## 2.9.5

- Add a first-party-host-restricted maintained X metadata fallback while retaining syndication, quality choices and audio grouping. Pin the verified official yt-dlp 2026.12.12 resource; keep the existing Android wrapper.
- Correct access/extraction/network error categories and redact diagnostic details; HTTP 403 alone no longer implies private content or login.
- Route redirected YouTube links correctly, accept trailing-slash short links and fix generic HTML/streaming metadata MIME handling.
- Respect rate limiting and Retry-After, reject partial-resource success, refresh expired YouTube metadata at most once and preserve known audio, FPS and quality.
- Harden proxy address fallback, cancellation races and YouTube media redirect policy without adding dependencies or permissions.
- Add deterministic/native import regressions and actual public video, audio-only, GIF and image download/decode/local-import checks. See IMPORT-AUDIT-2.9.5.md for coverage and the unresolved supplied X post.

## 2.9.4

- Process static text, sticker and image overlay pixels once and repeat the prepared frame only during the layer timing window. Bound animated PNG inputs to the project duration.
- Reuse the prepared full-frame video when Track ordering permits, avoiding blank-timeline and redundant composition encodes. Retain the full renderer for transformed videos and graphics beneath video.
- Report monotonic export progress from per-session encoded timeline time; cancel only the active render session.
- Add native picture-order, keyframe, timing, section-export, audio-decode and cancellation regressions, plus focused planning/progress tests.

## 2.9.3

- Try advertised capture components before implicit camera launch; defer premature cancellation and keep the output URI usable until the external camera returns.
- Render an eligible single-item MP4 export/preview once; copy existing encoded video through an empty final composition.
- Stream large YouTube media parts through up to three guarded resumable ranges and cancel all active requests together.
- Add measured Czech, German and Polish precision models with automatic selection; preserve the existing shared model for ambiguous/mixed text. No language picker or remote OCR is added.
- Add export-plan, model-selection, native result, quality and transport regressions; preserve the existing editing, permissions and release-signing behavior.

## 2.9.2

- Preserve full camera result data and recover photos from returned content URIs when the camera does not write the requested output file.
- Keep valid photos with a contradictory cancellation status available for explicit Use photo / Discard; preserve genuine cancellation and pending review across recreation.
- Remove Iskrio's redundant CAMERA permission request; the external camera manages its own permission prompt.
- Prefer capture-capable components and support typed camera intents before unadvertised launcher fallbacks.
- Remove Text script selection. Detect scripts automatically using bundled compact models, followed by focused recognition for accuracy.
- Present recognized text continuously by replacing line breaks with spaces while preserving word spacing and user edits.

## 2.9.1

- Fix the stale ten-minute per-video export guard; use the shared 30-minute output limit with actionable empty/over-limit messages.
- Align indexed AAC parsing, video packet-recovery limits and video/audio/overlay/image position controls with the 30-minute timeline.
- Add duration boundary tests and a full 601-second native MP4/audio extraction regression, independently decoded without errors.

- Prefer the phone's registered default camera and discover capture/launcher components dynamically, without manufacturer package names.
- Retry explicit camera components when implicit capture cannot start, including cameras that expose only a still-camera launcher. Preserve full-resolution output and URI grants.
- Request Camera permission on Take photo, handle denial and restore pending permission state after activity recreation. Image import remains available without Camera permission.
- Keep camera/autofocus hardware optional and add camera routing fault checks.

## 2.9.0

- Improve offline OCR with shared dictionary-free models, ten script choices, conditional orientation/deskew/contrast/sharpness/perspective retries and bounded uncertain-word re-analysis.
- Use the external system camera with TakePicture/FileProvider; remove CameraX, its activity and CAMERA permission. Preserve full output, EXIF handling, photo preview and cancellation/recreation recovery.
- Raise video/audio/link input, output and complete timeline limits to 30 minutes and 2 GiB; handle submillisecond metadata rounding and 60-FPS packet-count boundaries.
- Preserve meaningful import failures; add transfer-activity watchdogs, streamed resumable YouTube ranges, transient retries, phase progress and targeted mux cancellation.
- Add reproducible model manifests and measured OCR/native/transport verification. Release signing/debug policy is unchanged.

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
