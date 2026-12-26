set -e
test -s rd.img
mkdir rdc && cd rdc && zcat ../rd.img | cpio -idm --quiet 2>/dev/null || true
grep -q '/dev/vport\*' ueventd.rc
! sed -n '/^service console /,/^\(service [^c]\|on \)/p' init.rc | grep -E '^ *(user|group|seclabel) '
echo ramdisk tamam
