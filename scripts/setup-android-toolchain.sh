#!/usr/bin/env bash
# Installs everything the BD Studios native Android build needs (CI parity):
# JDK 17, Android SDK (platform 35, build-tools 35), NDK 28.2.13676358,
# Rust 1.95.0 + Android targets, cargo-ndk, cmake, libclang.
set -euo pipefail
export DEBIAN_FRONTEND=noninteractive
echo "== apt"
sudo apt-get update -qq
sudo apt-get install -y -qq openjdk-17-jdk-headless unzip zip cmake libclang-dev ninja-build pkg-config nasm yasm >/dev/null

echo "== Rust 1.95.0"
if ! command -v cargo >/dev/null; then curl -fsSL https://sh.rustup.rs | sh -s -- -y --profile minimal --default-toolchain 1.95.0 >/dev/null; fi
export PATH=/usr/local/cargo/bin:$PATH
rustup toolchain install 1.95.0 --profile minimal >/dev/null
rustup default 1.95.0
rustup target add aarch64-linux-android x86_64-linux-android
cargo install --locked cargo-ndk --version 3.5.4 >/dev/null 2>&1 || cargo install --locked cargo-ndk >/dev/null

echo "== Android SDK"
export ANDROID_HOME=$HOME/android-sdk
mkdir -p "$ANDROID_HOME/cmdline-tools"
if [ ! -d "$ANDROID_HOME/cmdline-tools/latest" ]; then
  cd /tmp
  curl -fsSL -o clt.zip https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip
  unzip -q clt.zip -d "$ANDROID_HOME/cmdline-tools"
  mv "$ANDROID_HOME/cmdline-tools/cmdline-tools" "$ANDROID_HOME/cmdline-tools/latest"
fi
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
yes | sdkmanager --licenses >/dev/null
sdkmanager "platform-tools" "platforms;android-35" "build-tools;35.0.0" "ndk;28.2.13676358" >/dev/null
sudo ln -sfn "$(ls -d /usr/lib/jvm/*17* | head -1)" /opt/java17 2>/dev/null || true
# NDK 28 dropped the old platforms/ layout that CMake's Android module still
# looks for; link the sysroot there so whisper.cpp's build finds it.
NDK=$(ls -d "$ANDROID_HOME"/ndk/28.* | sort -V | tail -1)
SR="$NDK/toolchains/llvm/prebuilt/linux-x86_64/sysroot"
ln -sfn linux-x86_64 "$NDK/toolchains/llvm/prebuilt/linux-x86"   # CMake 3.28 strips the host tag
for a in 21 26 35; do
  mkdir -p "$NDK/platforms/android-$a"
  for k in arm64 x86_64; do ln -sfn "$SR" "$NDK/platforms/android-$a/arch-$k"; done
done
STL="$NDK/sources/cxx-stl"
mkdir -p "$STL/llvm-libc++/libs/arm64-v8a" "$STL/llvm-libc++/libs/x86_64" "$STL/llvm-libc++abi"
ln -sfn "$SR/usr/include/c++/v1" "$STL/llvm-libc++/include"
ln -sfn "$SR/usr/include/c++/v1" "$STL/llvm-libc++abi/include"
ln -sfn "$SR/usr/lib/aarch64-linux-android/libc++_static.a" "$STL/llvm-libc++/libs/arm64-v8a/libc++_static.a"
ln -sfn "$SR/usr/lib/x86_64-linux-android/libc++_static.a" "$STL/llvm-libc++/libs/x86_64/libc++_static.a"
sudo apt-get install -y -qq libssl-dev >/dev/null
echo "== done"
ls "$ANDROID_HOME/ndk"
