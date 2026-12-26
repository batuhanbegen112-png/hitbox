#!/usr/bin/env bash
# Bu betik KENDI bilgisayarinda calistirilmali (bu konteynerde calistirilmadi).
set -euo pipefail

QEMU_VERSION="v9.1.0"
TARGET_DIR="qemu-src"

if [ -d "$TARGET_DIR" ]; then
  echo "qemu-src zaten var, atlaniyor."
  exit 0
fi

git clone --depth 1 --branch "$QEMU_VERSION" https://github.com/qemu/qemu.git "$TARGET_DIR"
echo "QEMU $QEMU_VERSION indirildi: $TARGET_DIR"
