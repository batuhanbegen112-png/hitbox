#!/usr/bin/env python3
"""Google'in resmi Android 5 arm64 emulator imajini QEMU'da acmayi dener (yalnizca test, imaj dagitilmaz)."""
import hashlib, re, subprocess, urllib.request, zipfile, glob, shutil, os
import xml.etree.ElementTree as ET
base = "https://dl.google.com/android/repository/sys-img/android/"
def note(t, s):
    print("::notice title=%s::%s" % (t, s.replace("%", "%25").replace("\r", "").replace("\n", "%0A")))
root = None
for x in ("sys-img2-1.xml", "sys-img2-3.xml"):
    try: root = ET.fromstring(urllib.request.urlopen(base + x).read())
    except Exception as e: continue
    pk = [p for p in root.iter("remotePackage") if p.get("path") == "system-images;android-21;default;arm64-v8a"]
    if pk: break
a = pk[0].find(".//complete"); url, sha = a.findtext("url"), a.findtext("checksum")
urllib.request.urlretrieve(base + url, "img.zip")
assert hashlib.sha1(open("img.zip", "rb").read()).hexdigest() == sha, "ozet uyusmadi"
zipfile.ZipFile("img.zip").extractall("img")
d = os.path.dirname(glob.glob("img/**/system.img", recursive=True)[0])
note("imaj", url + " " + str(sorted(os.listdir(d))))
subprocess.check_call("truncate -s 256M cache.img && mkfs.ext4 -q -F cache.img", shell=True)
shutil.copy(d + "/userdata.img", "data.img"); subprocess.call("truncate -s 2G data.img", shell=True)
cmd = ["qemu-system-aarch64", "-M", "virt", "-cpu", "cortex-a57", "-smp", "2", "-m", "1536", "-display", "none",
       "-serial", "stdio", "-monitor", "none", "-nic", "none", "-kernel", d + "/kernel-ranchu",
       "-initrd", d + "/ramdisk.img", "-append",
       "console=ttyAMA0 earlycon=pl011,0x9000000 earlyprintk androidboot.hardware=ranchu androidboot.console=ttyAMA0 androidboot.selinux=permissive"]
# virt makinesinde virtio-mmio aygitlari ters sirada numaralanir
for i, f in enumerate(["data.img", "cache.img", d + "/system.img"]):
    cmd += ["-drive", "if=none,format=raw,file=%s,id=d%d" % (f, i), "-device", "virtio-blk-device,drive=d%d" % i]
import time
p = subprocess.Popen(cmd, stdin=subprocess.PIPE, stdout=open("serial.log", "wb"), stderr=open("qemu.err", "w"))
time.sleep(420)
for c in ["echo ===PS===", "ps | grep -E 'zygote|system_server|servicemanager|surfaceflinger|installd'",
          "echo ===BOOT=$(getprop sys.boot_completed)=$(getprop ro.build.version.release)===",
          "echo ===LOG===", "logcat -d | grep -E ' [EF]/|System.*Server|boot_progress' | tail -25"]:
    p.stdin.write((c + "\n").encode()); p.stdin.flush(); time.sleep(25)
time.sleep(40); p.kill()
log = open("serial.log", errors="replace").read() if os.path.exists("serial.log") else ""
note("qemu", open("qemu.err").read()[-800:] or "hata yok")
note("ozet", "satir=%d zygote=%s system_server=%s surfaceflinger=%s" % (log.count("\n"), "zygote" in log, "system_server" in log, "surfaceflinger" in log))
t = log[log.find("===PS==="):] if "===PS===" in log else "KABUK CEVAP VERMEDI\n" + log[-1500:]
t = "\n".join(l for l in t.splitlines() if "untracked pid" not in l and "audit" not in l and "healthd" not in l)
note("kabuk", t[:3900])
note("kabuk-son", t[-3900:])
