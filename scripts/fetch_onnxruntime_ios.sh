#!/usr/bin/env bash
# Fetches the OFFICIAL ONNX Runtime iOS xcframework from Microsoft's NuGet package (owner decision 26.11.2026:
# official Microsoft binaries only, never third-party mirrors) and places it where the local Swift package
# iosApp/Vendor/OnnxRuntimeC expects it. The binary is gitignored; nothing from the archive is executed.
set -euo pipefail

VERSION="1.32.0"
# SHA-512 (base64) published by NuGet for Microsoft.ML.OnnxRuntime 1.32.0 (catalog packageHash).
SHA512="fj2P9s5o2s5MvwwdDiCF4frwXUJed1gLh1wb0igCUnonbrvfoHMmAFtaj9atgYbBflcQtE3FQ6zGv/s75FQEsQ=="
URL="https://api.nuget.org/v3-flatcontainer/microsoft.ml.onnxruntime/${VERSION}/microsoft.ml.onnxruntime.${VERSION}.nupkg"

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
CACHE="${QH_ORT_CACHE:-$HOME/Library/Caches/quran-hifz/onnxruntime/${VERSION}}"
PKG="$CACHE/microsoft.ml.onnxruntime.${VERSION}.nupkg"
DEST="$ROOT/iosApp/Vendor/OnnxRuntimeC"

mkdir -p "$CACHE"
if [ ! -f "$PKG" ]; then
  echo "Downloading $URL"
  curl -fL --retry 3 -o "$PKG.part" "$URL"
  mv "$PKG.part" "$PKG"
fi

ACTUAL="$(openssl dgst -sha512 -binary "$PKG" | base64)"
if [ "$ACTUAL" != "$SHA512" ]; then
  echo "SHA-512 mismatch for $PKG — refusing to use it." >&2
  exit 1
fi
echo "SHA-512 OK"

WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT
unzip -q "$PKG" 'runtimes/ios/native/onnxruntime.xcframework.zip' LICENSE ThirdPartyNotices.txt -d "$WORK"
unzip -q "$WORK/runtimes/ios/native/onnxruntime.xcframework.zip" -d "$WORK/xc"

rm -rf "$DEST/onnxruntime.xcframework"
cp -R "$WORK/xc/onnxruntime.xcframework" "$DEST/onnxruntime.xcframework"
mkdir -p "$DEST/licenses"
cp "$WORK/LICENSE" "$DEST/licenses/ONNXRUNTIME_LICENSE.txt"
cp "$WORK/ThirdPartyNotices.txt" "$DEST/licenses/ONNXRUNTIME_ThirdPartyNotices.txt"
echo "ONNX Runtime $VERSION xcframework is in $DEST/onnxruntime.xcframework"
