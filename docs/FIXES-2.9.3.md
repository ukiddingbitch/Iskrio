# Camera return, local export and OCR — 2.9.3

## Camera return

A read-only physical-device reproduction found that the capture file and its temporary URI grant had already disappeared while the external camera was still waiting for confirmation. Package-scoped discovery found a valid capture component even though the generic implicit query did not. No private photograph, recognized text or raw device diagnostic log is included here.

Capture now tries explicitly advertised capture components before implicit dispatch. A normal camera launcher is not a capture fallback. A result received while the external capture is pending is deferred until Iskrio resumes; an empty premature cancellation cannot remove the still-active output. URI access is revoked after recovering the confirmed photo, or on final cancellation/cleanup. Debug-only diagnostics record lifecycle states and byte counts, never photo content or URIs. The external camera still owns its permission dialog; Iskrio does not add CAMERA permission.

Injected native tests verify full-photo URI/ClipData recovery, preview and recognized text, review/discard for contradictory cancellation statuses, recreation, true empty cancellation, and a premature cancellation followed by successful full-photo confirmation. These checks do not replace a final confirmation on the affected physical camera app.

## Export and preview

A single full-timeline MP4 item without composition layers now passes through the clip renderer once. Trim, crop, speed, effects, fit, color conversion, audio processing and encoding remain in that renderer. Transformed/hidden Tracks, partial ranges, graphics, captions, audio items, overlays and non-MP4 output retain the composition path. A composition without extra visual/audio elements copies the already encoded video instead of encoding it again. Encoder, quality and format controls are unchanged.

On the owned API 37 x86_64 emulator, three measured runs after one warm-up exported a 12-second 640×360/30-fps dynamic fixture in 38,178 / 48,507 / 24,750 ms before and 4,090 / 4,338 / 3,870 ms after. This is a fixture result, not a promised device-wide multiplier. Layered timings were noisy and do not establish an improvement: 15,122 / 15,009 / 14,733 ms before and 14,395 / 19,143 / 23,007 ms after. Host contention was not controlled.

All four resulting MP4s independently decoded completely without FFmpeg errors. Old/new output SSIM was 0.992645 for the single item and 0.998862 for layers. At the inspected overlap frame, timing, placement and colors agreed. Both paths retained 576,000 mono comparison samples at 48 kHz (12 seconds). Layered audio was sample-identical; single-item audio RMS was 0.0883084 before and 0.0883086 after, with difference RMS 0.0000427. Fewer lossy encoding generations need not produce byte-identical video or AAC.

## Optional HTTPS download

YouTube parts larger than 8 MiB use up to three concurrent 4-MiB ranges after the initial validated chunk. Each request retains the existing guarded HTTPS client, redirect/DNS policy, limits, retries, range checks and ETag checks. Writes are streamed to separate file offsets with bounded buffers. Each response retains its Call in the active set until its body is closed; early completion events from an interceptor do not end that ownership. All active requests are tracked for cancellation/closure. Local muxing and editing still start after the Internet gate is closed. Direct image/GIF/video imports retain the existing transport with a larger 64-KiB copy buffer.

A deterministic interrupted 9,437,237-byte transfer was reconstructed byte-for-byte, including HTTP 503 retry and resume after an interrupted body. Space/size limits, cancellation and temporary cleanup passed. A separate blocking-body test confirms overlapping requests and that every concurrent Call is cancelled when access is switched off. The repeated live before/after benchmark was stopped because the public transfer was slow; it does not support a numerical network-speed claim. Network throughput remains dependent on the source and connection.

## Offline OCR

Seven dictionary-free floating-point language models were compared against the previous shared/script models on 14 clear/soft synthetic JPEGs. Czech, German and Polish improved measured character and word accuracy and were selected. English and Slovak tied; Greek tied and was slower; Vietnamese regressed. Those four trial models are not distributed. Trial results remain under verification-2.9.3 for transparency.

The selected three add 22,600,766 bytes; bundled models total 42,630,934 bytes. They are unpacked only when distinctive recognized language evidence selects them. Ambiguous Latin, conflicting language evidence and mixed scripts retain the shared/script path. No language picker, remote OCR, spelling replacement or generated text was added. Models retain pinned upstream components, Apache-2.0 notices and reproducible hashes in ocr-assets.json.

Synthetic fixtures do not establish real-paper, handwriting or arbitrary-font accuracy. Uncertain results remain editable. Final automatic-selection measurements and build/check results are recorded in VERIFICATION.md and verification-2.9.3.

The final 24-image automatic corpus improved from 8 to 6 character edits / 849 characters (CER 0.9423% → 0.7067%) and 7 to 5 word edits / 135 words (WER 5.1852% → 3.7037%). Only the German and Polish results changed; neither another result nor another script regressed. On the additional 14 JPEGs, automatic selection improved 25 to 18 character edits / 958 characters and 12 to 5 word edits / 154 words. Raw paragraph/newline differences count in CER; the UI still joins lines into continuous text.

The automatic 24-case run sampled peak PSS 269,473 KiB and took 200.373 seconds; the historical 2.9.2 run took 83.151 seconds. The current run shared the host with other work and included additional model initialization. This does not establish an OCR speed improvement or a controlled memory comparison. Accuracy was prioritized; difficult photos still require review.

The full 601-second regression produced 601,000-ms MP4 with one video and one audio stream, and 601,002-ms indexed audio-only extraction. Rendering elapsed 77.495 seconds under the current emulator conditions; this is a duration/correctness check, not a controlled speed comparison.

A live public YouTube import completed for the 490,104-ms hYEjM7PjD0Q fixture (11,974,625 bytes). The importer closed its connection pool; independent FFmpeg decoding explicitly mapped both video and audio and completed without errors. This verifies the actual media path, not a controlled before/after speed comparison.
