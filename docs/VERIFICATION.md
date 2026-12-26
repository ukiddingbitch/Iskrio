# Current verification — 2.9.5

108 JVM tests, all nine JavaScript suites, debug/instrumentation assembly and signed release assembly passed. Debug/release lint each reported zero errors and the existing 16 warnings. The release retains the original certificate, has debugging disabled and contains the pinned yt-dlp resource with the expected SHA-256.

Fifteen native audit cases completed: two synthetic transport fault groups, eleven downloaded-and-decoded public media cases (seven also entered local editor storage), and two explicitly unsuccessful forms of the supplied X post. Working cases covered X video/audio-only, YouTube video/audio-only, Tenor/Giphy GIFs, direct MP4/WebM/GIF/WebP and indexed audio-only import. The unavailable original post is not counted as a working download. No new permissions or platform adapters were added; physical ARM64 coverage remains pending.

See [the audit](IMPORT-AUDIT-2.9.5.md) and [results/source hashes](verification-2.9.5/import-audit.json). Earlier checks below are historical.

# Historical verification — 2.9.4

83 JVM tests and all nine JavaScript suites passed. Debug/release lint report zero errors and the existing 16 warnings. Debug assembly, release compilation and signed release assembly passed. The release APK retains the original release certificate and has debugging disabled. Runtime source in this update is byte-identical to the tested development project.

Focused offline x86_64 API 37 checks compared 15 frames across static graphics, keyframed text, Track underlays and section export. All five MP4 results passed complete independent Android MediaCodec video/audio decoding and non-silent PCM checks. GIF (120 frames / 4 seconds), timed PNG and audio-only WAV checks also passed. In-flight cancellation removed temporary job files and finished in 111 ms.

See [FIXES-2.9.4.md](FIXES-2.9.4.md) and [machine-readable results](verification/export-2.9.4.json) for exact scope and fixture timings. These are focused export regressions, not a complete new camera/OCR/network/device matrix. Physical ARM64 behavior remains unverified for this update. No dependencies or Android permissions changed.

# Historical verification — 2.9.3

77 JVM tests and all nine JavaScript suites passed. Debug and release lint each report zero errors/fatal issues and 16 warnings (orientation, JavaScript configuration, scheduler, backup compatibility and free-space suggestions). Debug assembly and release Java compilation passed. The main-project APK matches the tested staging APK's DEX, manifest and compiled resources. Bundled model byte sizes and SHA-256 hashes were checked against all 14 manifest entries.

Native checks passed advertised capture routing, full-photo URI/ClipData recovery, preview/recognized text, cancellation/review/recreation and premature-cancellation deferral. No Iskrio CAMERA permission was added. The affected physical-camera return still needs confirmation with the updated APK; the physical diagnosis was read-only.

Automatic OCR passed both the 24-case multilingual corpus and 14 extra clear/soft JPEGs without a worse character result in either set. The former improved 8 → 6 character edits; the latter 25 → 18. These are synthetic fixtures, not a guarantee of real-paper/handwriting accuracy. Timing was uncontrolled and OCR is not claimed to be faster.

Transport tests passed byte-exact interrupted-range reconstruction, HTTP retry, space/size guards, overlapping parallel calls, cancellation of every concurrent Call and temporary cleanup. MP4 export checks retained picture/timing/placement/audio; full independent decode passed on all short comparison exports. The full 601-second MP4/audio extraction regression passed. The repeated live network benchmark was stopped due to slow public transfer; no numerical network-speed improvement is claimed.

A live public YouTube import completed for the 490,104-ms hYEjM7PjD0Q fixture (11,974,625 bytes). The importer closed its connection pool; independent FFmpeg decoding explicitly mapped both video and audio and completed without errors. This verifies the actual media path, not a controlled before/after speed comparison.

The development APK is debug-signed; no signed release was produced by these checks. Release source still disables application/JNI/WebView debugging and requires the original private signing key. See FIXES-2.9.3.md and verification-2.9.3 for measured results, remaining limits and public synthetic evidence. Historical sections below are not new full-suite reruns.

