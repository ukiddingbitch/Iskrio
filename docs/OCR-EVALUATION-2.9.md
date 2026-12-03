> Historical 2.9.0 design measurements. Current automatic-selection results and public synthetic evidence are in FIXES-2.9.3.md and verification-2.9.3/. Earlier raw local diagnostic logs are not included in this public copy.

# OCR evaluation and decision, 2026-12-01

The existing runtime was retained. The same 24 synthetic image pixels were tested: English, Slovak, Czech, German, French, Spanish, Polish, Vietnamese, Russian, Greek, Arabic, Hebrew, Hindi, Chinese, Japanese and Korean; serif, sans-serif, monospace and decorative fonts; small/blurred/low-contrast/skewed/rotated text. The known script is selected per image. Windows fonts rendered the fixtures; no font files are bundled. These are small synthetic document/screenshot fixtures, not a representative real-photo benchmark.

| Metric | Original 2.8.1 | Final 2.9.0 |
| --- | ---: | ---: |
| CER | 25.0883% | 0.9423% |
| WER | 50.3704% | 5.1852% |
| Elapsed, 24 images | 12.574 s | 28.774 s |
| Recognition-thread CPU | 12.019 s | 27.233 s |
| Sampled whole-process peak PSS | 148,752 KiB | 143,320 KiB |
| Universal debug APK | 99,111,615 bytes | 108,362,401 bytes |
| Installed app code/native/dex | 166,895,616 bytes | 176,074,752 bytes |
| Private data after Latin OCR, including cache | 8,634,368 bytes | 12,574,720 bytes |

APK growth is 9.25 decimal MB, below the requested 10–20 MB growth ceiling. Both builds contain arm64-v8a and x86_64. Installed size was measured with StorageStatsManager on the owned Android 17 / API 37 x86_64 emulator; ART/native extraction and caching vary by device. After testing every bundled script, final private data was 21,766,144 bytes, including 1,097,728 bytes of cache. YouTube runtime extraction and user media add further storage. Release APK size was not measured: the existing private signing key is not available locally.

CER is aggregate Levenshtein edits/reference code points after NFC normalization; punctuation, spaces and internal newlines count. WER uses whitespace-separated tokens. Raw expected/actual text, case times and sampled PSS are in verification-2.9. The original engine lacked the added scripts, accounting for much of the aggregate gain. Final text has eight character edits on 849 reference characters; German O/l, Polish diacritics, Greek currency and RTL spacing remain imperfect. Clean English/Slovak and the selected Vietnamese fixture were exact. Average elapsed rose from 0.52 to 1.20 seconds per fixture: higher accuracy costs CPU/time. Battery consumption was not measured.

Offline recognition, blank/bad input, cancellation, preview display, lifecycle recovery, synthetic perspective geometry and EXIF 90-degree orientation passed native checks. An actual external-camera capture returned a 1440 × 1920 JPEG (63,636 bytes), displayed its source preview and completed the OCR flow. Camera cancellation removed the temporary file. A generated 24-megapixel source decoded to 4096 × 2730 and its expected text was recognized in 2.539 seconds without an out-of-memory failure. The emulator scene does not establish real-paper OCR accuracy. Physical ARM64, other manufacturers' camera apps and a full Android 8-to-current device matrix remain untested.

## Alternatives

- Existing eng/slk Tesseract: original source models total 8.54 MB; measured baseline above. Retain the compatible native runtime, expand scripts and improve preprocessing.
- Shared INT8 tessdata_fast: official script assets run in the existing LSTM engine. Dictionary-free first nine scripts total 5.95 MB. Used for non-Latin scripts and mixed Latin fallback.
- Higher-accuracy Latin: official floating-point tessdata_best network/alphabet/recoder total 12.494 MB after dictionary removal. Measured better results than the fast Latin candidate; selected default.
- Vietnamese: Latin excludes this language. Its separate INT8 script model is 1.589 MB after dictionary removal; the selected fixture became exact.
- PaddleOCR mobile CNN/CTC/SVTR-family recognition: official weights and Apache-2.0 repository are available. Published Latin recognizer is 14 MB and mobile detector 4.7 MB, before Android runtime and extra scripts. Its published accuracy/latency uses different data/hardware. Full Android operator compatibility, RAM, APK and installed footprint were not built/measured here. Availability/license inspection does not establish a working integration or a like-for-like improvement, so no second runtime was added.
- Custom compact CNN+CTC or Transformer: architecture alone cannot establish licensed multilingual weights, Android operator support, complete size or accuracy. No invented measurements or unverified replacement.
- Quantization/mixed precision: fast models are already INT8; the selected Latin model is floating point. This is different precision across models, not a newly converted mixed-precision tensor graph. Further conversion was not used without calibration and a held-out diacritic corpus.
- Synthetic-font training: useful for future separate training/evaluation splits; pixel fixtures require no bundled fonts. Integer fast models cannot be incrementally fine-tuned. Test images were generated, but no model was retrained and no unseen-font guarantee is claimed.

Primary sources: [Tesseract model types and INT8 limitations](https://github.com/tesseract-ocr/tessdata_fast/blob/main/README.md), [image quality/segmentation/dictionaries](https://tesseract-ocr.github.io/tessdoc/ImproveQuality.html), [container components](https://github.com/tesseract-ocr/tesseract/blob/5.5.1/src/ccutil/tessdatamanager.h), [Paddle model availability, published size and accuracy](https://paddlepaddle.github.io/PaddleX/latest/en/module_usage/tutorials/ocr_modules/text_recognition.html), [mobile detector size](https://paddlepaddle.github.io/PaddleX/latest/en/pipeline_usage/tutorials/ocr_pipelines/PP-StructureV3.html), [Paddle coverage](https://github.com/PaddlePaddle/PaddleOCR/blob/main/docs/version3.x/algorithm/PP-OCRv5/PP-OCRv5_multi_languages.en.md), [Paddle license](https://github.com/PaddlePaddle/PaddleOCR/blob/main/LICENSE), [Android capture restrictions](https://developer.android.com/about/versions/11/behavior-changes-11).
