#!/bin/sh
# Runs as the last build phase of the iosApp target.
# Xcode 26 + Firebase SPM: App Store upload fails with ITMS-90208 unless we
#  1) drop stub dynamic FirebaseAnalytics / GoogleAppMeasurement frameworks that
#     the app binary does not link (the real code is static; stubs say MinimumOSVersion 100.0);
#  2) make onnxruntime.framework's Info.plist MinimumOSVersion match its binary (plist 15.1, binary 18.0).
set -eu

FW="${TARGET_BUILD_DIR}/${FRAMEWORKS_FOLDER_PATH}"
APP_BIN="${TARGET_BUILD_DIR}/${EXECUTABLE_PATH}"
[ -d "$FW" ] || exit 0

for stub in FirebaseAnalytics GoogleAppMeasurement; do
  if [ -d "$FW/$stub.framework" ]; then
    if otool -L "$APP_BIN" | grep -q "$stub.framework"; then
      echo "warning: $stub.framework is linked by the app, keeping it"
    else
      rm -rf "$FW/$stub.framework"
      echo "Removed unused stub $stub.framework"
    fi
  fi
done

ORT="$FW/onnxruntime.framework"
if [ -f "$ORT/Info.plist" ] && [ -f "$ORT/onnxruntime" ]; then
  minos=$(xcrun vtool -show-build "$ORT/onnxruntime" | awk '$1=="minos"{print $2; exit}')
  cur=$(/usr/libexec/PlistBuddy -c "Print :MinimumOSVersion" "$ORT/Info.plist" 2>/dev/null || true)
  if [ -n "$minos" ] && [ "$cur" != "$minos" ]; then
    /usr/libexec/PlistBuddy -c "Set :MinimumOSVersion $minos" "$ORT/Info.plist" \
      || /usr/libexec/PlistBuddy -c "Add :MinimumOSVersion string $minos" "$ORT/Info.plist"
    echo "onnxruntime.framework MinimumOSVersion $cur -> $minos"
    if [ "${CODE_SIGNING_ALLOWED:-NO}" = "YES" ] && [ -n "${EXPANDED_CODE_SIGN_IDENTITY:-}" ]; then
      codesign --force --sign "$EXPANDED_CODE_SIGN_IDENTITY" --preserve-metadata=identifier,entitlements,flags --timestamp=none "$ORT"
    fi
  fi
fi
