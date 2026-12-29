#!/usr/bin/env bash
# Installs everything BD Studios native Android build needs Android build needs (CI parity):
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
sudo ln -sfn /usr/lib/jvm/java-17-openjdk-amd64 /opt/java17 2>/dev/null || true
echo "== done"
ls "$ANDROID_HOME/ndk"
