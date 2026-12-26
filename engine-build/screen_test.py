import hashlib, os, subprocess, time, urllib.request, zipfile, glob, shutil
exec(open("engine-build/image_info.py").read())
url, sha = open("app/src/main/assets/image.txt").read().split()
urllib.request.urlretrieve(url, "img.zip")
assert hashlib.sha1(open("img.zip", "rb").read()).hexdigest() == sha
zipfile.ZipFile("img.zip").extractall("img")
d = os.path.dirname(glob.glob("img/**/system.img", recursive=True)[0])
for n in ("data.img", "cache.img"):
    shutil.copy(d + "/userdata.img", n); subprocess.check_call(["truncate", "-s", "2G", n])
# ramdisk: konsol kabugu root olsun (yalnizca misafir), vport yazilabilsin
subprocess.check_call("""mkdir rd && cd rd && zcat ../%s/ramdisk.img | sudo cpio -idm --quiet
sudo sed -i '/^service console /,/^service [^c]/{/^ *user shell/d;/^ *group /d;/^ *seclabel /d}' init.rc
echo '/dev/vport* 0666 root root' | sudo tee -a ueventd.rc >/dev/null
sudo find . | sudo cpio -o -H newc --quiet | gzip > ../rd.img""" % d, shell=True)
cmd = ["qemu-system-aarch64", "-M", "virt", "-cpu", "cortex-a57", "-smp", "2", "-m", "1536", "-nodefaults",
  "-display", "none", "-serial", "stdio", "-monitor", "none", "-kernel", "kernel-avm", "-initrd", "rd.img",
  "-append", "console=ttyAMA0 androidboot.hardware=ranchu androidboot.console=ttyAMA0 androidboot.selinux=permissive qemu=1 qemu.gles=0 video=vfb:enable vfb.vfb_enable=1 vfb.videomemorysize=8388608",
  "-device", "virtio-serial-device", "-chardev", "file,id=shot,path=screen.png", "-device", "virtserialport,chardev=shot,name=shot"]
for i, f in enumerate(["data.img", "cache.img", d + "/system.img"]):
    cmd += ["-drive", "if=none,format=raw,file=%s,id=d%d" % (f, i), "-device", "virtio-blk-device,drive=d%d" % i]
p = subprocess.Popen(cmd, stdin=subprocess.PIPE, stdout=open("serial.txt", "wb"), stderr=subprocess.STDOUT)
def send(c, w=20):
    p.stdin.write((c + "\n").encode()); p.stdin.flush(); time.sleep(w)
def has(x): return x in open("serial.txt", errors="replace").read()
time.sleep(240)
for i in range(30):
    send("echo BOOT=$(getprop sys.boot_completed)", 20)
    if has("BOOT=1"): break
time.sleep(60)
send("P=$(ls /dev/vport*); svc power stayon true; input keyevent 224; input keyevent 82", 40)
send("input keyevent 3", 40)
send("dd if=/dev/graphics/fb0 of=$P bs=4096 count=750; echo FB=$?", 90)
p.kill()
raw = open("screen.png", "rb").read()
import zlib, struct
def png(path, data):
    rows = b"".join(b"\0" + b"".join(data[y*1920+x:y*1920+x+3] for x in range(0, 1920, 4)) for y in range(800))
    def ch(t, d): return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d))
    open(path, "wb").write(b"\x89PNG\r\n\x1a\n" + ch(b"IHDR", struct.pack(">IIBBBBB", 480, 800, 8, 2, 0, 0, 0)) + ch(b"IDAT", zlib.compress(rows, 9)) + ch(b"IEND", b""))
print("fb bayt", len(raw))
if len(raw) >= 1536000:
    n = len(raw) // 1536000
    best = max((raw[i*1536000:(i+1)*1536000] for i in range(n)), key=lambda b: len(zlib.compress(b, 1)))
    png("screen.png", best)
