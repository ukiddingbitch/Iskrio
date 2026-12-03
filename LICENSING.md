# Licensing

## Iskrio-authored code

The original MIT grant and copyright notice are preserved in LICENSE and app/src/main/assets/licenses/APP-LICENSE.txt. This repository preparation does not revoke that grant or change upstream ownership.

## Combined Android application

The project links `dev.ffmpegkit-maintained:ffmpeg-kit-full-gpl:8.1.9`. The GPL-enabled engine means the combined distributed application is distributed under GPL version 3. The GPL text is in COPYING-GPL-3.0.txt; component-specific notices remain in app/src/main/assets/licenses/ffmpeg/ and the upstream dependency. An APK built from this repository is not covered solely by the repository's MIT notice.

Native source locations, pinned versions, wrapper/build source and the pinned upstream native archive are described in docs/FFMPEG-SOURCES.md. Keep that source access and the notices with binary redistribution. The native archive is separate from the Git tree to avoid vendoring a large upstream ZIP.

## Other components

- OkHttp, Okio, Kotlin standard library and AndroidX Media3: their bundled Apache-2.0 notices apply.
- Android GIF Drawable and Jsoup: their bundled MIT notices apply.
- GIFLIB: its bundled license applies.
- Core-library desugaring: the bundled GPLv2 + Classpath Exception notices apply.
- Manrope: SIL Open Font License; see app/src/main/assets/fonts/OFL-Manrope.txt.

Full notices are retained under app/src/main/assets/licenses/. The UI screenshots use original procedural demo artwork and are covered by the Iskrio-authored MIT grant. They do not include downloaded social-media content or another editor's proprietary assets.

## Added OCR, camera and YouTube components

Activity 1.13.0, Core 1.19.1 and ExifInterface 1.4.2 use Apache-2.0. Tesseract4Android 4.9.0, Tesseract and the bundled dictionary-free tessdata_fast/tessdata_best models retain their upstream licenses. Exact model commits, hashes and source URLs are in docs/ocr-assets.json; OCR notices are bundled under app/src/main/assets/licenses/.

The GPL-3.0 yt-dlp Android wrapper 0.18.1 bundles Python, QuickJS and native dependencies with their own licenses. The app supplies pinned official yt-dlp/EJS; docs/ytdlp-assets.json records its version, upstream source and SHA-256. Preserve corresponding source access/build instructions and notices for these components as well as FFmpeg when distributing binaries. See docs/YOUTUBE-IMPORT.md and app/src/main/assets/licenses/ytdlp/. The historical FFmpeg source attachment does not cover the added YouTube runtime. This source update does not create an APK or a complete native source-release bundle.
