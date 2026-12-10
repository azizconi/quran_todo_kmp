"""Gold sets for the mutashabihat evaluation. Parses only txt/json DATA files (never runs anything from the downloaded repo).
Waqar144/Quran_Mutashabihat_Data (CC0, evaluation only, not shipped): txts/N.txt lines `src|mut,mut` ; multi-ayah side = comma-joined keys,
a trailing/inner `/` separates several multi-ayah entries on the right; a literal `\\n` suffix means "show context". (The README describes ',' and '/' the
other way round; the json file, 0-based absolute ayah numbers, confirms the reading used here, see check_json().)"""
import glob, json, os

WAQAR_DIR = "/private/tmp/claude-501/s/595498838090/scratchpad/m1/waqar_data"
SAKHAWI = "/private/tmp/claude-501/s/595498838090/scratchpad/gold/sakhawi.json"

def parse_waqar(keys=None):
    """-> list of (src_keys tuple, mut_keys tuple, ctx flag, file). One entry per (src group, mut group)."""
    out = []
    for path in sorted(glob.glob(os.path.join(WAQAR_DIR, "txts", "*.txt")), key=lambda p: int(os.path.basename(p).split(".")[0])):
        for line in open(path, encoding="utf-8"):
            line = line.strip()
            if not line or "|" not in line: continue
            ctx = line.endswith("\\n") or "\\n" in line
            line = line.replace("\\n", "")
            left, right = line.split("|", 1)
            right = right.split("|")[0]   # one typo in the data (4:95|9:20|61:11): the json keeps only the first part
            src = tuple(x for x in left.split(",") if x)
            if "/" in right: groups = [tuple(y for y in g.split(",") if y) for g in right.split("/") if g.strip(",")]
            else: groups = [(y,) for y in right.split(",") if y]
            for g in groups:
                if g: out.append((src, g, ctx, os.path.basename(path)))
    return out

def check_json(keys):
    """Convert the json (0-based absolute ayah numbers) and compare with the txt reading. Returns (n_json, n_txt, only_json, only_txt)."""
    d = json.load(open(os.path.join(WAQAR_DIR, "mutashabiha_data.json"), encoding="utf-8"))
    def keyof(v): return tuple(keys[x] for x in (v if isinstance(v, list) else [v]))
    js = set()
    for para, lst in d.items():
        for e in lst:
            for m in e["muts"]: js.add((keyof(e["src"]["ayah"]), keyof(m["ayah"])))
    tx = {(s, m) for s, m, _, _ in parse_waqar()}
    return len(js), len(tx), sorted(js - tx)[:10], sorted(tx - js)[:10]

def waqar_pairs(keys):
    """Distinct gold pairs, unordered (a pair seen in both directions counts once)."""
    seen = {}
    for s, m, ctx, f in parse_waqar():
        k = frozenset([s, m])
        if k not in seen: seen[k] = (s, m, ctx, f)
    return list(seen.values())

def load_sakhawi():
    if not os.path.exists(SAKHAWI): return None
    return json.load(open(SAKHAWI, encoding="utf-8"))
