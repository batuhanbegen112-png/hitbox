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
C=""
for c in ranchu64_defconfig ranchu_defconfig goldfish_defconfig defconfig; do [ -f arch/arm64/configs/$c ] && { C=$c; break; }; done
echo "CONFIGLER: $(ls arch/arm64/configs | tr '\n' ' ') | SECILEN: $C" > ../configs.txt
"${M[@]}" $C
for f in android/configs/android-base.cfg kernel/configs/android-base.config android/configs/android-recommended.cfg kernel/configs/android-recommended.config; do
  [ -f $f ] && ./scripts/kconfig/merge_config.sh -m .config $f >/dev/null
done
"${M[@]}" olddefconfig
./scripts/config -e FB -e FB_VIRTUAL -e VIRTIO_CONSOLE -e VIRTIO -e VIRTIO_MMIO -e VIRTIO_BLK -e VIRTIO_NET -e SERIAL_AMBA_PL011 -e SERIAL_AMBA_PL011_CONSOLE -e EXT4_FS -e EXT4_FS_SECURITY \
  -e STAGING -e ANDROID -e ANDROID_BINDER_IPC -e ASHMEM -e ANDROID_LOGGER -e ANDROID_LOW_MEMORY_KILLER -e ANDROID_TIMED_OUTPUT -e SYNC -e SW_SYNC -e ION -e SECURITY_SELINUX -e INPUT_EVDEV -e TUN
"${M[@]}" olddefconfig
grep -E "CONFIG_FB=|CONFIG_FB_VIRTUAL|VIRTIO_CONSOLE" .config > ../fbconfig.txt || true
cat ../fbconfig.txt
"${M[@]}" -j"$(nproc)" Image 2>&1 | tail -40
cp arch/arm64/boot/Image ../kernel-avm
git rev-parse HEAD > ../kernel-commit.txt
