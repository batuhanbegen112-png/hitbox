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
send("id; ls -l /dev/graphics /dev/vport*; dmesg | grep -iE 'vfb|fb0|frame'", 20)
for i in range(24):
    send("echo BOOT=$(getprop sys.boot_completed)", 20)
    if i % 4 == 3: send("screencap -p > $(ls /dev/vport*)", 40)
    if has("BOOT=1"): break
time.sleep(60)
send("input keyevent 82", 30)
send("screencap -p > $(ls /dev/vport*)", 90)
send("getprop | grep init.svc; ps | grep -E 'system_server|surfaceflinger|launcher|zygote'", 30)
send("logcat -d -s SurfaceFlinger:* DEBUG:* gralloc:* AndroidRuntime:E libEGL:* > /dev/ttyAMA0", 60)
p.kill()
