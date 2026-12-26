# Privacy and permissions

Editing, playback, projects, waveforms, GIF decoding, effects, recording, OCR and export run locally. The app has no account flow, advertising SDK, analytics integration, generative AI or cloud processing service. OCR models are bundled; recognizing text does not download a model or upload a photograph.

| Access | Purpose |
| --- | --- |
| INTERNET | Explicit optional public HTTPS media import |
| RECORD_AUDIO | User-started local recording, requested at runtime |
| External camera | Capture through a temporary private-file URI grant; the camera app manages its own permission |
| Document picker | User-selected files and export destinations, without broad storage permission |

Iskrio does not declare CAMERA. Temporary captures are removed after processing/cancellation; abandoned old captures are cleaned at startup. The visible photograph and recognized text stay in the current session, outside project backups/gallery history. Users can copy the recognized text; process death can discard the result. Microphone recording stops when the app leaves the foreground.

Optional link imports require the Internet access switch. The importer enforces public-address URL/DNS checks, bounded redirects/body sizes, cancellation and connection cleanup. YouTube metadata and the scoped public X fallback use bundled yt-dlp through separate restricted temporary CONNECT proxy policies; media comes through guarded OkHttp. No browser/account cookies, runtime self-update or remote plugin installation is enabled. Automatic anonymous session state stays inside the temporary extractor process. Turning access off closes the session and cancels all concurrent requests. The gate closes before local muxing/decoding and after success/error/cancellation or activity stop. Saved projects contain local media rather than live links.

The source platform/CDN receives the request, IP address and URL parameters during import. Input limits are 30 minutes and 2 GiB aggregate. Private, login/age-restricted, live, DRM or unsupported streaming sources may be unavailable; external platforms can change.

The switch does not revoke Android's normal INTERNET permission and is not an OS firewall. Document-picker cloud providers have their own network behavior. Keep Android/WebView updated; bounded parsing does not guarantee protection from every malformed-media or platform-decoder bug.
