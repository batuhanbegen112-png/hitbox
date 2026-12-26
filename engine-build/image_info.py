import urllib.request, os, xml.etree.ElementTree as ET
base = "https://dl.google.com/android/repository/sys-img/android/"
for x in ("sys-img2-1.xml", "sys-img2-3.xml"):
    try: root = ET.fromstring(urllib.request.urlopen(base + x).read())
    except Exception: continue
    pk = [p for p in root.iter("remotePackage") if p.get("path") == "system-images;android-21;default;arm64-v8a"]
    if pk:
        a = pk[0].find(".//complete")
        os.makedirs("app/src/main/assets", exist_ok=True)
        open("app/src/main/assets/image.txt", "w").write(base + a.findtext("url") + " " + a.findtext("checksum"))
        break
else: raise SystemExit("imaj bulunamadi")
