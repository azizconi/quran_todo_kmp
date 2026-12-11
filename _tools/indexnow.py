"""Pings IndexNow (Bing, Yandex, Seznam, Naver) with every page URL of the sitemap. Run AFTER the site is deployed:
  python3 _tools/indexnow.py            (add --dry to only print the request)
The key file <key>.txt at the site root must already be live at https://quranhifz.net/<key>.txt."""
import json, os, re, sys, urllib.request

KEY = "1295120f6f7fdfa4d775619ad25ba0d4"
HOST = "quranhifz.net"
os.chdir(os.path.join(os.path.dirname(os.path.abspath(__file__)), ".."))
urls = re.findall(r"<loc>([^<]+)</loc>", open("sitemap.xml", encoding="utf-8").read())
body = {"host": HOST, "key": KEY, "keyLocation": f"https://{HOST}/{KEY}.txt", "urlList": urls}
print(f"{len(urls)} urls")
if "--dry" in sys.argv:
    print(json.dumps(body, indent=1))
    sys.exit(0)
req = urllib.request.Request("https://api.indexnow.org/IndexNow", data=json.dumps(body).encode(),
                             headers={"Content-Type": "application/json; charset=utf-8"})
try:
    with urllib.request.urlopen(req, timeout=30) as r:
        print("HTTP", r.status)
except urllib.error.HTTPError as ex:
    print("HTTP", ex.code, ex.read().decode()[:300])
    sys.exit(1)
