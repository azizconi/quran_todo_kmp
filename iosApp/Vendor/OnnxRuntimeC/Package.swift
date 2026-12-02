// swift-tools-version:5.9
// Local wrapper around the official ONNX Runtime iOS xcframework (Microsoft.ML.OnnxRuntime from NuGet).
// The xcframework itself is NOT in git: run scripts/fetch_onnxruntime_ios.sh once before building.
import PackageDescription

let package = Package(
    name: "OnnxRuntimeC",
    platforms: [.iOS(.v17)],
    products: [
        .library(name: "OnnxRuntimeC", targets: ["OnnxRuntimeC"]),
    ],
    targets: [
        .binaryTarget(name: "onnxruntime", path: "onnxruntime.xcframework"),
        .target(
            name: "OnnxRuntimeC",
            dependencies: ["onnxruntime"],
            linkerSettings: [
                .linkedLibrary("c++"),
                .linkedFramework("Foundation"),
                .linkedFramework("CoreML"),
            ]
        ),
    ]
)
