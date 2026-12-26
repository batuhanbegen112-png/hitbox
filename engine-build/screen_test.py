import hashlib, os, subprocess, time, urllib.request, zipfile, glob, shutil
exec(open("engine-build/image_info.py").read())
url, sha = open("app/src/main/assets/image.txt").read().split()
urllib.request.urlretrieve(url, "img.zip")
assert hashlib.sha1(open("img.zip", "rb").read()).hexdigest() == sha
zipfile.ZipFile("img.zip").extractall("img")
d = os.path.dirname(glob.glob("img/**/system.img", recursive=True)[0])
for n in ("data.img", "cache.img"):
    shutil.copy(d + "/userdata.img", n); subprocess.check_call(["truncate", "-s", "2G", n])
cmd = ["qemu-system-aarch64", "-M", "virt", "-cpu", "cortex-a57", "-smp", "2", "-m", "1536", "-nodefaults",
  "-display", "none", "-serial", "stdio", "-monitor", "none", "-kernel", "kernel-avm", "-initrd", d + "/ramdisk.img",
  "-append", "console=ttyAMA0 androidboot.hardware=ranchu androidboot.console=ttyAMA0 androidboot.selinux=permissive qemu=1 qemu.gles=0 vfb.vfb_enable=1 vfb.videomemorysize=8388608",
  "-device", "virtio-serial-device", "-chardev", "file,id=shot,path=screen.png", "-device", "virtserialport,chardev=shot,name=shot"]
for i, f in enumerate(["data.img", "cache.img", d + "/system.img"]):
    cmd += ["-drive", "if=none,format=raw,file=%s,id=d%d" % (f, i), "-device", "virtio-blk-device,drive=d%d" % i]
p = subprocess.Popen(cmd, stdin=subprocess.PIPE, stdout=open("serial.txt", "wb"), stderr=subprocess.STDOUT)
def send(c, w=20):
    p.stdin.write((c + "\n").encode()); p.stdin.flush(); time.sleep(w)
time.sleep(300)
for i in range(20):
    send("echo BOOT$i=$(getprop sys.boot_completed)", 45)
    if ("BOOT=1" in open("serial.txt", errors="replace").read()): break
time.sleep(60)
send("ls -l /dev/graphics /dev/vport*; ps; getprop", 30)
send("input keyevent 82", 30)
send("screencap -p > /dev/vport0p1", 90)
send("logcat -d > /dev/ttyAMA0", 90)
p.kill()
