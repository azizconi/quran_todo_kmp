#!/bin/sh
# Creates the Pixel Tablet AVD for the store shots (Play tablets, 2560x1600) if it is missing. Start it with:
#   $ANDROID_HOME/emulator/emulator -avd QH_Tablet_API_35 -no-snapshot -no-boot-anim &
set -e
SDK=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}}
NAME=QH_Tablet_API_35
IMAGE="system-images;android-35;google_apis_playstore;arm64-v8a"
AVDM="$SDK/cmdline-tools/latest/bin/avdmanager"
SDKM="$SDK/cmdline-tools/latest/bin/sdkmanager"
[ -x "$AVDM" ] || AVDM="$SDK/tools/bin/avdmanager"
[ -x "$SDKM" ] || SDKM="$SDK/tools/bin/sdkmanager"

if "$SDK/emulator/emulator" -list-avds | grep -qx "$NAME"; then
  echo "$NAME already exists"
  exit 0
fi
if [ ! -d "$SDK/system-images/android-35/google_apis_playstore/arm64-v8a" ]; then
  echo "installing $IMAGE"
  yes | "$SDKM" --install "$IMAGE"
fi
echo "creating $NAME (pixel_tablet)"
echo no | "$AVDM" create avd -n "$NAME" -k "$IMAGE" -d pixel_tablet
echo "created $NAME"
