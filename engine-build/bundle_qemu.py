#!/usr/bin/env python3
"""Termux'un resmi deposundan QEMU ve bagimliliklarini indirir, SHA-256 dogrular, APK'ya koyar."""
import hashlib, io, os, re, shutil, subprocess, tempfile, urllib.request
BASE = "https://packages.termux.dev/apt/termux-main/"
def get(u):
    return urllib.request.urlopen(urllib.request.Request(u, headers={"User-Agent": "avm-build"}), timeout=120).read()
pk = {}
for block in get(BASE + "dists/stable/main/binary-aarch64/Packages").decode().split("\n\n"):
    d = dict(re.findall(r"^([\w-]+): (.*)$", block, re.M))
    if "Package" in d: pk[d["Package"]] = d
root = tempfile.mkdtemp(); seen = set()
todo = ["qemu-system-aarch64-headless", "qemu-utils"]
while todo:
    n = todo.pop()
    if n in seen or n not in pk: continue
    seen.add(n); p = pk[n]
    data = get(BASE + p["Filename"])
    assert hashlib.sha256(data).hexdigest() == p["SHA256"], "hash uyusmadi: " + n
    deb = os.path.join(root, n + ".deb"); open(deb, "wb").write(data)
    subprocess.check_call(["dpkg-deb", "-x", deb, root])
    for dep in p.get("Depends", "").split(","):
        dep = dep.split("|")[0].split("(")[0].strip()
        if dep: todo.append(dep)
usr = root + "/data/data/com.termux/files/usr"
out = "app/src/main/jniLibs/arm64-v8a"; assets = "app/src/main/assets"
os.makedirs(out, exist_ok=True); os.makedirs(assets, exist_ok=True)
def needed(f):
    return re.findall(r"\(NEEDED\).*\[(.*)\]", subprocess.check_output(["readelf", "-d", f]).decode())
exe = usr + "/bin/qemu-system-aarch64"
shutil.copy(exe, out + "/libqemu_system_aarch64.so")
SYSTEM = {"libc.so", "libm.so", "libdl.so", "liblog.so", "libandroid.so"}
shutil.copy(usr + "/bin/qemu-img", out + "/libqemu_img.so")
queue, mapping = needed(exe) + needed(usr + "/bin/qemu-img"), {}
while queue:
    n = queue.pop()
    if n in mapping or n in SYSTEM: continue
    src = usr + "/lib/" + n
    assert os.path.exists(src), "eksik kutuphane: " + n
    mapping[n] = "libdep%d.so" % len(mapping)
    shutil.copy(os.path.realpath(src), out + "/" + mapping[n])
    queue += needed(src)
open(assets + "/libmap.txt", "w").write("".join(f"{k}={v}\n" for k, v in mapping.items()))
open(assets + "/third_party.txt", "w").write("".join(f"{n} {pk[n]['Version']}\n" for n in sorted(seen)))
print("paket:", len(seen), "kutuphane:", len(mapping))
