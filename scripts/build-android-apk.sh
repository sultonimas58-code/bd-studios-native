#!/usr/bin/env bash
# Builds the BD Studios Android APK end to end.
#   scripts/build-android-apk.sh [arm64-v8a|x86_64] [debug|release]
# Needs: scripts/setup-android-toolchain.sh already run (ANDROID_HOME, NDK, JDK 17, Rust).
set -euo pipefail
abi=${1:-arm64-v8a}
profile=${2:-release}
case $abi in
  arm64-v8a) target=aarch64-linux-android ;;
  x86_64)    target=x86_64-linux-android ;;
  *) echo "usage: $0 [arm64-v8a|x86_64] [debug|release]" >&2; exit 2 ;;
esac
repo=$(cd "$(dirname "$0")/.." && pwd)
export ANDROID_HOME=${ANDROID_HOME:-$HOME/android-sdk}
export ANDROID_NDK_HOME=${ANDROID_NDK_HOME:-$(ls -d "$ANDROID_HOME"/ndk/28.* | sort -V | tail -1)}
export JAVA_HOME=${JAVA_HOME:-$(ls -d /usr/lib/jvm/*17* 2>/dev/null | head -1)}
export PATH=/usr/local/cargo/bin:$HOME/.cargo/bin:$PATH

echo "== [1/4] FFmpeg for $target";   "$repo/src/scripts/ffmpeg-mobile.sh" "$target"
echo "== [2/4] Android libs";         "$repo/src/scripts/android-libs.sh" "$target"
echo "== [3/4] Rust engine";          "$repo/android-native/build-rust.sh" "$profile" "$target"
echo "== [4/4] Gradle APK"
cd "$repo/android-native"
if [ "$profile" = debug ]; then ./gradlew --no-daemon assembleDebug -Pabis="$abi"
else ./gradlew --no-daemon assembleRelease -Pabis="$abi"; fi
find "$repo/android-native/app/build/outputs/apk" -name '*.apk' -exec ls -lh {} \;
