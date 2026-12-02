# OnnxRuntimeC

Swift access to the ONNX Runtime **C API** for the voice check (`iosApp/iosApp/Services/Recitation/OnnxHearing.swift`).

- Source: the official NuGet package `Microsoft.ML.OnnxRuntime` 1.32.0 (owner: Microsoft), file
  `runtimes/ios/native/onnxruntime.xcframework.zip`. Third-party mirrors are not allowed (owner decision 26.11.2026).
- The package's SHA-512 is checked against the hash NuGet publishes; a mismatch stops the script.
- The xcframework (~250 MB unpacked, static) is gitignored. Before the first iOS build run:

```bash
scripts/fetch_onnxruntime_ios.sh
```

The download is cached in `~/Library/Caches/quran-hifz/onnxruntime/1.32.0`. License: MIT (`licenses/`, copied by the script).
