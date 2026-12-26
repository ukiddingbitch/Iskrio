# Media import audit and repairs — 2.9.5

## Evidence-based X diagnosis

The supplied post, normalized to `https://x.com/i/status/2135563291535585772`, and its `/video/1?s=19` form reach an HTTP 200 page shell. That alone does not establish an anonymously downloadable video. The existing native syndication endpoint returned HTTP 403 with `Forbidden.` for both the reported and comparison public posts. The previous importer converted every HTTP 401/403 into the same private/blocked/login message; it did not establish the underlying access condition and had no alternative X extraction route.

The original bundled yt-dlp 2026.11.23 and tested official 2026.12.12 both returned no video for the supplied post. A scoped GraphQL inspection found `tweetResult` with an empty result, without a private/authentication reason. The official oEmbed endpoint returned 404 for this post and 200 for the comparison post. Normal official embed headers did not change the syndication 403. Therefore this audit does not claim the specific post is deleted, private, login-only, or repaired. Browser playback with an existing session is not equivalent to anonymous API availability.

The public comparison `https://x.com/MesoMax919/status/1575560063510810624` returned a Tweet with one media item. The repaired Android fallback obtained three MP4 choices, downloaded 4,316,144 bytes, independently decoded video/audio completely, and imported it into local editor storage. The `/video/1?s=19` form also passed audio-only import: 354,705 ranged bytes were read from a 4,316,144-byte video, yielding one audio stream and no video. No cookies, credentials, proxy service or private-content bypass was used.

## Existing architecture and actual platform scope

The app combines a guarded OkHttp importer, native X syndication parsing, bundled yt-dlp/Python/QuickJS for selected metadata, inert generic page metadata parsing, indexed AAC/elementary audio extraction, and local FFmpeg muxing. The Android wrapper remains 0.18.1, the current Maven release at the recorded check. Existing dependencies and Android permissions were not expanded. The official yt-dlp resource is pinned to 2026.12.12 with its published SHA-256 verified; runtime self-updates and remote plugins remain disabled.

| Existing route | Verification status |
| --- | --- |
| X/Twitter | Real MP4 video+audio and selective audio-only downloads, independent decode and local import passed using the new maintained fallback. Supplied post remains unavailable through the tested anonymous routes. |
| YouTube | Real audiovisual download, local MP4 stream-copy mux, full independent decode and local editor import passed. Dedicated audio-only download/import passed with zero video streams. |
| YouTube Shorts, watch, embed, mobile, youtu.be | Canonical URL forms are covered by automated tests; real watch and youtu.be imports exercised the shared downloader. A separate live Shorts clip was not tested. |
| Tenor | Real share-page resolution, original GIF download and complete 24-frame decode passed. |
| Giphy | Real share-page and direct GIF downloads passed, each decoding six frames. |
| Direct public HTTPS media | Real MP4, WebM, GIF and WebP downloads decoded successfully; video/audio files also entered local editor storage. Indexed audio-only download from direct MP4 passed. PNG/JPEG recognition is covered by existing deterministic tests; separate live PNG/JPEG samples were not used. |
| Generic public HTML pages | Standard Open Graph, Twitter card, JSON-LD and HTML video metadata parsing is bounded and tested. Tenor/Giphy exercised this route live. |
| Instagram/Reels, TikTok, Facebook, Reddit, Vimeo, Twitch | No dedicated platform extractor existed or was added. Shared standard-metadata fixtures passed; live proprietary platform flows were not verified and are not claimed supported. |
| Direct HLS/DASH manifests | Remain unsupported. Opaque streaming MIME types now receive the intended unsupported-playlist message before file-signature detection. |

## Repairs

- Retain the fast X syndication route and invoke the existing maintained engine once on eligible blocking/format/extraction failures, restricted to first-party X/Twitter/twimg hosts and canonical post IDs. Explicit private/authentication/region/rate-limit/unavailable failures do not trigger this importer fallback. The upstream engine may perform its own bounded documented recovery.
- Preserve known X media quality order, choices and audio grouping. Duplicate/rejected syndication variants cannot change a different media item's group. The UI and its two-step token calculation remain unchanged.
- Re-route recognized YouTube destinations after shortener/generic redirects. Normalize trailing-slash youtu.be links and remove tracking parameters.
- Correct case-insensitive HTML/streaming MIME rejection and secure-video metadata association. Keep scripts inert and existing HTML/JSON/node/size limits.
- Separate private, authentication, regional, rate-limit, blocking, unavailable, unsupported, extraction, network/timeout, download, processing and unknown failures. HTTP-looking digits inside post IDs cannot masquerade as 401/403/429. Error logs contain only category, phase, HTTP status, public hostname and extractor version, never raw metadata URLs, cookies, tokens or body content.
- Stop automatic guarded-HTTP 429 retries. Respect short Retry-After delays for transient statuses; longer server delays return immediately for a later user retry. Retry sleeps remain bounded and cancellable.
- Require unsolicited HTTP 206 responses to describe the entire resource. Partial/truncated resources cannot be reported completed merely because their response Content-Length matches a prefix. Reject unsupported MIME before signature probing and partial ranges before interpreting a truncated header.
- Refresh an expired/blocked YouTube media link at most once through fresh metadata. Reject refreshes that lose known audio, resolution, FPS or audio bitrate. Prefer the best eligible AVC video plus AAC audio before lower-quality combined fallbacks; retain existing output formats and selection bounds.
- Keep YouTube redirects on the permitted media-host family. Each proxy address is validated and attempted within a bounded connect budget; accepted/connecting sockets are registered before use and closed across cancellation races.
- Preserve the existing network gate, progress, cancellation, private paths, 30-minute/2-GiB video bounds, local muxing, offline editing/export and original release-signing policy. No new platform adapters, account flow or third-party proxy service were added.

## Tests and reproduction

108 JVM tests and all nine JavaScript suites passed. Debug/release lint each reported zero errors and the existing 16 warnings. Debug app and instrumentation builds, release compilation and signed release assembly passed.

Two native fault groups passed byte-exact reconstruction of 9,437,237 bytes through HTTP 503 and an interrupted range, size/storage guards, concurrent-call cancellation and cleanup, full-resource validation, MIME classification, one-request rate limiting and expired-URL rejection. Eleven real downloads passed output decoding; seven video/audio cases additionally passed the actual local-import code path. GIFs were decoded frame by frame and video/audio through Android MediaCodec independently of FFmpeg muxing. Audio-only streams contained no video. Every successful live importer reported zero pooled connections after closing.

Build `assembleDebug assembleDebugAndroidTest`, install both APKs on a disposable emulator, and run OfflineMediaTest with `feature=import-faults` or `feature=transfer-faults`. `feature=import-live` plus `mediaUrl=<public HTTPS URL>` performs real resolution/download/decode/import; `feature=import-audio-live` selects audio-only. A live result has an explicit `downloaded-and-decoded` or `external-or-source-failure` status; a successful instrumentation process is not itself proof of a successful platform download. These tests modify the disposable app's private data and delete their downloaded media.

See [machine-readable results and source hashes](verification-2.9.5/import-audit.json). Timings are uncontrolled end-to-end fixture measurements, not bandwidth benchmarks. No public media, account state or raw authenticated diagnostics are included in this repository. Physical ARM64/API-26 testing and arbitrary real-world platform/codec coverage remain unverified. Earlier OCR/camera/export checks were not repeated as a new full-device matrix.

References: [official yt-dlp 2026.12.12](https://github.com/yt-dlp/yt-dlp/releases/tag/2026.12.12), [official checksums](https://github.com/yt-dlp/yt-dlp/releases/download/2026.12.12/SHA2-256SUMS), [Android wrapper source](https://github.com/yausername/youtubedl-android/tree/0.18.1), [maintained X extractor](https://github.com/yt-dlp/yt-dlp/blob/2026.12.12/yt_dlp/extractor/twitter.py).
