#!/usr/bin/env bash
# Bu betik KENDI bilgisayarinda, Android NDK kurulu halde calistirilmali.
# Bu konteynerde NDK bulunmadigi icin calistirilmadi / calistirilamadi.
set -euo pipefail

: "${ANDROID_NDK_HOME:?ANDROID_NDK_HOME ortam degiskenini ayarla (orn. ~/Android/Sdk/ndk/27.2.12479018)}"

API_LEVEL=29
TOOLCHAIN="$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64"
export CC="$TOOLCHAIN/bin/aarch64-linux-android${API_LEVEL}-clang"
export CXX="$TOOLCHAIN/bin/aarch64-linux-android${API_LEVEL}-clang++"
export AR="$TOOLCHAIN/bin/llvm-ar"
export STRIP="$TOOLCHAIN/bin/llvm-strip"

cd qemu-src
mkdir -p build-android-arm64 && cd build-android-arm64

../configure \
  --target-list=aarch64-softmmu \
  --cross-prefix="" \
  --cc="$CC" \
  --cxx="$CXX" \
  --enable-tcg \
  --disable-kvm \
  --disable-werror \
  --static

make -j"$(nproc)"

echo ""
echo "Derleme tamamlandiysa cikti: build-android-arm64/qemu-system-aarch64"
echo "Bunu kopyala: app/src/main/jniLibs/arm64-v8a/libqemu_system_aarch64.so"
