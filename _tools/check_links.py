"""Every src/href/poster in every language page must resolve to a file. Run from the site root: python3 _tools/check_links.py"""
import os, re, sys
os.chdir(os.path.join(os.path.dirname(os.path.abspath(__file__)), ".."))
pages = ["index.html"] + sorted(f"{d}/index.html" for d in os.listdir(".") if re.fullmatch(r"[a-z]{2}", d) and os.path.exists(f"{d}/index.html"))
bad, n = [], 0
for p in pages:
    s = open(p, encoding="utf-8").read()
    for m in re.finditer(r'\s(?:src|href|poster)="([^"]+)"', s):
        u = m.group(1)
        if re.match(r"(https?:|mailto:|tel:|data:|#|//)", u):
            continue
        n += 1
        t = os.path.normpath(os.path.join(os.path.dirname(p), u.split("#")[0].split("?")[0]))
        if not (os.path.isfile(t) or (os.path.isdir(t) and os.path.isfile(os.path.join(t, "index.html")))):
            bad.append((p, u))
    for k in re.findall(r'data-i(?:-alt|-aria)?="([^"]+)"', s):
        pass
print(f"{len(pages)} pages, {n} local links, {len(bad)} broken")
for b in bad[:30]:
    print("  BROKEN", *b)
sys.exit(1 if bad else 0)
