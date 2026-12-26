# Architecture

MainActivity hosts a local WebView editor. The assets directory supplies the offline interface, project state, drawing, GIF encoding and timeline controls. StudioCore/StudioEdit share timing/edit operations; the UI, Track, crop, subtitle and workspace modules implement interactions and live preview.

The Android bridge handles document selection, private media storage, explicit HTTPS imports, microphone recording and native work. StudioEngine renders local FFmpeg graphs. An eligible single-item MP4 uses one render; empty final compositions copy encoded video. Static graphic pixels are prepared once, and eligible full-frame video bases avoid redundant Track composition encodes. Layers, transformed Tracks, range exports and other formats retain the composition pipeline. Ordinary preview can compose directly; advanced effects can require a locally rendered preview.

FrameStore retains decoded GIF frames and original bytes for unchanged GIF-editor export. StudioMedia/VideoStore retain local video, image and audio assets. VideoArchive streams editable backups with bounded paths, metadata, entries and sizes. The complete video timeline and video/audio inputs/outputs retain the 30-minute/2-GiB limits.

## Photo to text

CameraCapture discovers advertised external capture activities and passes a private FileProvider output URI. MainActivity preserves pending capture state and defers premature results. CameraPhotoResult recovers supported full-photo content URIs and preserves genuine cancellation. The external camera owns its permission dialog; Iskrio does not declare CAMERA or substitute a tiny returned thumbnail for the full photo.

OcrEngine bounds/normalizes the image, provides a local preview and runs bundled Tesseract on a worker. Compact models estimate the script; focused shared/script recognition follows. OcrModelSelection can choose the measured Czech, German or Polish precision model from distinctive recognized evidence. Models are bundled and unpacked locally when needed. ocr.js displays the source, zoom viewer and editable continuous text. These transient results are separate from saved projects.

## Optional network import

LinkImporter, SafeUrlPolicy and PageMediaResolver implement guarded public HTTPS import and metadata resolution. YouTubeExtractor runs bundled yt-dlp metadata extraction through a temporary restricted HTTPS proxy. The same runtime provides a separately scoped first-party X fallback when syndication is blocked or unreadable. ImportTransport and XMedia hold bounded transport, refresh and metadata decisions. Guarded OkHttp downloads the media; RangeDownload uses up to three concurrent verified ranges for large YouTube parts. Calls remain tracked until response-body closure. Cancellation closes all requests, and the gate/session closes before local muxing or decoding. Indexed audio-only MP4 import avoids downloading a whole video as a silent fallback.

Native processing receives canonical local files and file/pipe protocols. The Internet switch is an application control, not an OS firewall. See PRIVACY.md, TESTING.md and LICENSING.md.

The media import audit and exact platform scope are in [IMPORT-AUDIT-2.9.5.md](IMPORT-AUDIT-2.9.5.md).
