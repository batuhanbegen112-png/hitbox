#!/usr/bin/env bash
# Android 5 misafiri icin, sanal ekran (vfb) acik goldfish cekirdegi derler (GPL-2.0).
set -euo pipefail
git clone -q --depth 1 -b android-goldfish-3.18 https://android.googlesource.com/kernel/goldfish k
git clone -q --depth 1 -b android-9.0.0_r1 https://android.googlesource.com/platform/prebuilts/gcc/linux-x86/aarch64/aarch64-linux-android-4.9 tc
cd k
python3 - <<'P'
import re
p='drivers/video/fbdev/vfb.c'; s=open(p).read()
for k,v in dict(xres=480,yres=800,xres_virtual=480,yres_virtual=800,bits_per_pixel=32).items():
    s,n=re.subn(r'(\.%s\s*=\s*)\d+'%k, r'\g<1>%d'%v, s, count=1); assert n,k
s,n=re.subn(r'retval = fb_find_mode\(.*?info->var = vfb_default;', 'info->var = vfb_default;', s, flags=re.S); assert n
open(p,'w').write(s)
P
export ARCH=arm64 CROSS_COMPILE="$PWD/../tc/bin/aarch64-linux-android-"
M=(make HOSTCFLAGS=-fcommon)
"${M[@]}" ranchu64_defconfig
./scripts/config -e FB -e FB_VIRTUAL -e VIRTIO_CONSOLE -e VIRTIO_MMIO -e VIRTIO_BLK
"${M[@]}" olddefconfig
"${M[@]}" -j"$(nproc)" Image 2>&1 | tail -40
cp arch/arm64/boot/Image ../kernel-avm
git rev-parse HEAD > ../kernel-commit.txt
