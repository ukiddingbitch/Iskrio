# Privacy and permissions

Editing, playback, projects, waveform analysis, GIF decoding, effects, recording and export run locally. The app has no account flow, advertising SDK, analytics integration, generative AI or cloud processing service. Photo-to-text uses bundled English/Slovak Tesseract models without network access or model downloads. Project files and selected media are not uploaded by these workflows.

The manifest declares INTERNET, CAMERA and RECORD_AUDIO. Camera permission is requested when opening the private in-app CameraX screen; leaving that screen releases the camera. It does not depend on an external camera app. Android's document picker provides access to user-selected files; no broad storage permission is requested. Microphone recording is explicit and stops when the app leaves the foreground.

Optional HTTPS link imports require the Internet access switch. The native importer enforces a gate, public-address DNS/URL checks, bounded redirects/body sizes, cancellation and connection cleanup. The gate turns off and the session closes before downloaded media are decoded. Importing contacts the chosen source host, which receives the request/IP and URL parameters. Projects retain local media rather than live download links.

The switch is an application control, not an OS firewall and not revocation of Android's normal INTERNET permission. Sources requiring authentication, DRM, streaming manifests or unsupported media indexing may be unavailable. Keep Android and WebView updated; bounded parsing is not a guarantee against all malformed media or platform decoder bugs.

## Photo-to-text and YouTube

Captured photos use private temporary files removed after processing/cancellation. The source preview and editable text stay in memory for the current session, outside project backups and the gallery. Users can copy the recognized text; restarting the app can discard the transient result.

YouTube import uses bundled yt-dlp metadata extraction through a temporary CONNECT-only proxy restricted to public YouTube/CDN HTTPS hosts; guarded OkHttp downloads the media. Cancellation or gate shutdown closes the proxy and stops the extractor. The gate closes before local muxing/decoding. There are no login cookies, runtime self-updates or remote plugins. Imports contact the selected platform and its CDN hosts. Public YouTube video/Shorts imports are limited to 10 minutes and 1 GiB total; private, age/login-restricted, live and DRM input is unsupported. External platform changes can prevent imports.
