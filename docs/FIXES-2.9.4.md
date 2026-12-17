# Video overlay export — 2.9.4

## Cause and change

Text, stickers and photos entered FFmpeg as endlessly repeated PNG streams. Scaling, premultiplication, rotation and per-pixel alpha calculation ran again for every video frame. The old progress callback reported 70 before synchronous composition and 95 after completion, concealing work in between. Track projects also encoded a blank canvas and composed the already prepared full-frame video onto it before applying graphics.

Static graphic inputs now supply a single frame. Their prepared pixels repeat through FFmpeg overlay framesync during the original visibility window. Animated PNG streams are bounded to the timeline and retain their original per-frame transforms. A prepared, opaque, untransformed video covering the timeline can become the composition base when every visible graphic is on the same Track, above it, or global. Underlays, hidden/unknown Track relationships, transformed video and oversized combined graphic budgets use the original Track renderer. Graphic order within each Track and global layers stays unchanged.

Session-specific FFmpeg statistics map encoded timeline time into each processing phase. Progress is serialized, monotonic and capped below phase completion until the operation succeeds. Cancellation targets the current session, including cancellation arriving near native startup. Output codec, bitrate policy, frame rate, quality, scalar ARM64 workaround, permissions, offline processing and private release signing remain unchanged.

## Verification

83 JVM tests and all nine JavaScript suites passed. Debug and release lint report no errors and the existing 16 warnings. Debug APK, instrumentation APK and release Java compilation passed. Native checks ran with Wi-Fi and mobile data disabled on the x86_64 API 37 emulator.

| Scenario | 2.9.3 | 2.9.4 | Compared frames | Worst RGB MSE |
| --- | ---: | ---: | ---: | ---: |
| Static text and timed photo | 24.304 s | 3.234 s | 4 | 26.76 |
| Keyframed text and timed photo | 17.700 s | 11.398 s | 4 | 25.73 |
| Photo beneath opaque video | 9.420 s | 7.908 s | 4 | 0 |
| Split timeline, selected section | 15.743 s | 6.079 s | 3 | 0 |

These are single sequential fixture runs at 320x180, 30 FPS, using four seconds of synthetic video and sine audio; the section output lasts two seconds. They are not general phone performance guarantees. Removing redundant lossy encodes causes small expected pixel differences in the fast path. Ordering/timing comparisons include frames before, during and after photo visibility.

An additional 640x360 static-overlay export finished in 5.939 s. Native progress advanced through 74, 78, 84, 89 and 94 during composition, with a longest progress gap of 1.085 s. Each of the five outputs passed full independent Android MediaCodec video and audio decoding to EOS, duration checks and non-silent PCM checks. Targeted in-flight cancellation completed in 111 ms and removed job files. The original 640x360 cold-emulator export exceeded a 150-second timeout; that unmatched cold run is excluded from the speed ratios.

No network download test is involved: the local fixture exercises the same private imported-media representation used after link download. Physical ARM64 verification and arbitrary codecs/HDR/large multi-Track compositions remain outside this run. Section export still composes the timeline before precise trimming, and animated per-pixel effects remain more expensive than static graphics.

Additional native format checks passed: the GIF contains 120 fully decoded frames over 4,000 ms; GIF and PNG show the timed photo at the requested time and size. WAV export contains one audio stream, no video, and non-silent independently decoded PCM. Run feature `overlay-formats` to repeat these checks.

Machine-readable results and source hashes: [export-2.9.4.json](verification/export-2.9.4.json). Reproduce with OfflineMediaTest feature `overlay-export`: first install 2.9.3 with the current test APK and `cache/overlay-source.mp4`, then install 2.9.4 without clearing cache. The test stores baseline frames and compares the optimized output, then runs the larger fixture and cancellation check.

FFmpeg references: [overlay and framesync](https://ffmpeg.org/ffmpeg-filters.html#overlay), [session statistics API](https://arthenica.github.io/ffmpeg-kit/android/javadoc/com/arthenica/ffmpegkit/FFmpegSession.html).
