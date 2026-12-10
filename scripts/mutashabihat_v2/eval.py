#!/usr/bin/env python3
"""Evaluation of the mutashabihat prototype: 30 reference sets, Waqar144 recall, Sakhawi gold (if present), miss analysis, precision sample,
Juz 1 / Juz 30 listings, parameter sweep. Usage:
  python3 eval.py            full report -> M1_REPORT.md (precision labels are read from precision_labels.json if present)
  python3 eval.py sweep      parameter sweep table only
  python3 eval.py sample     print the 100 random NEAR families to be judged
"""
import collections, json, os, random, sys
import proto
from proto import *
import gold
import rules

HERE = os.path.dirname(os.path.abspath(__file__))
REFS = [
 ("2:35","7:19"),("2:58","7:161"),("2:49","7:141","14:6"),("2:173","16:115","6:145"),("2:62","5:69"),("3:126","8:10"),
 ("2:136","3:84"),("2:61","3:112"),("2:120","2:145"),("3:62","38:65"),("3:11","8:52"),("2:57","7:160"),("5:6","4:43"),
 ("14:35","2:126"),("6:151","17:31"),("7:80","27:54"),("11:84","7:85"),("7:59","11:50"),("10:61","34:3"),("2:40","2:47"),
 ("7:73","11:61"),("28:20","36:20"),("3:40","3:47"),("6:95","3:27"),("2:48","2:123"),("7:12","38:76"),
 ("11:39","39:40"),("11:93","39:39"),("6:135","39:39"),("11:93","6:135"),
]
DISPLAY_MAX = 15      # display filter: families with more members are not shown as "similar"
DISPLAY_CONF = 30
DISPLAY_FORK_CONF = 60   # FORK families are shown from this confusability (like IDENTICAL before)

def fams_of(C, fams, key):
    ai = C.index_of[key]
    return [f for f in fams if any(m["ayah"] == ai for m in f["members"])]

def ref_report(C, fams, out):
    found = 0
    for ref in REFS:
        ais = [C.index_of[k] for k in ref]
        best = None
        for f in fams:
            have = {m["ayah"] for m in f["members"]}
            c = sum(a in have for a in ais)
            if best is None or c > best[0]: best = (c, f)
        c, f = best
        ok = c == len(ais)
        found += ok
        out.append("%s %-24s %s" % ("FOUND  " if ok else ("PARTIAL" if c >= 2 else "MISSING"), " / ".join(ref), ("fam #%d (n=%d, %s)" % (f["id"], len(f["members"]), f["kind"])) if c else ""))
        if c >= 2:
            for m in f["members"]:
                if m["ayah"] in ais:
                    out.append("      %-7s %-22s | %s" % (C.keys[m["ayah"]], proto.member_tag(m), proto.render_full(C, m)))
        else:
            for k in ref:
                out.append("      %s in families: %s" % (k, [x["id"] for x in fams_of(C, fams, k)]))
    out.append("reference sets found: %d of %d" % (found, len(REFS)))
    return found

def ref_count(C, fams):
    n = 0
    for ref in REFS:
        ais = [C.index_of[k] for k in ref]
        if any(all(a in {m["ayah"] for m in f["members"]} for a in ais) for f in fams): n += 1
    return n

# ---- Waqar144 recall ---------------------------------------------------------------------------------------------
def link_index(C, fams):
    idx = collections.defaultdict(set)
    for f in fams:
        for m in f["members"]: idx[m["ayah"]].add(f["id"])
    return idx

def pair_found(C, idx, s, m):
    sa = [C.index_of[k] for k in s]; ma = [C.index_of[k] for k in m]
    for a in sa:
        for b in ma:
            if idx.get(a, set()) & idx.get(b, set()): return True
    return False

def waqar_recall(C, fams, gp, kinds=("NEAR", "IDENTICAL", "FORK"), conf=0, maxn=None):
    sel = [f for f in fams if f["kind"] in kinds and f["confusability"] >= conf and (maxn is None or len(f["members"]) <= maxn)]
    idx = link_index(C, sel)
    ok = sum(pair_found(C, idx, s, m) for s, m, _, _ in gp)
    return ok

def display_ok(f):
    """the proposed display filter: at most 15 members; NEAR families at any confusability (judged noise 6%), IDENTICAL repeats only from confusability 30 (below it 22% noise)"""
    return len(f["members"]) <= DISPLAY_MAX and (f["kind"] == "NEAR" or f["confusability"] >= (DISPLAY_FORK_CONF if f["kind"] == "FORK" else 30))

def waqar_table(C, fams, gp, out):
    n = len(gp)
    out.append("Gold: %d distinct unordered pairs (Waqar144). Found = both sides linked by one family (multi-ayah side: any of its ayahs)." % n)
    out.append("%-34s %6s %6s %6s %6s %6s" % ("filter", "conf0", "conf30", "conf40", "conf60", "conf80"))
    for label, kinds, maxn in (("any kind", ("NEAR", "IDENTICAL", "FORK"), None), ("any kind, family size<=15", ("NEAR", "IDENTICAL", "FORK"), DISPLAY_MAX),
                               ("NEAR only", ("NEAR",), None), ("NEAR only, family size<=15", ("NEAR",), DISPLAY_MAX)):
        row = [waqar_recall(C, fams, gp, kinds, c, maxn) for c in (0, 30, 40, 60, 80)]
        out.append("%-34s " % label + " ".join("%5.1f%%" % (100 * r / n) for r in row) + "   (%s of %d)" % ("/".join(str(r) for r in row), n))
    sel = [f for f in fams if display_ok(f)]
    r = sum(pair_found(C, link_index(C, sel), s, m) for s, m, _, _ in gp)
    out.append("PROPOSED DISPLAY FILTER (<=15 members; NEAR any conf, IDENTICAL / FORK conf>=%d): %d families, recall %.1f%% (%d of %d)" % (DISPLAY_FORK_CONF, len(sel), 100.0 * r / n, r, n))

# ---- Sakhawi gold (scratchpad/gold/sakhawi.json) -------------------------------------------------------------------
def gskel(w):
    """gold-side comparison key (only used to LOCATE a gold phrase inside an ayah): alef / waw / ya removed so that any spelling matches"""
    for ch in "اويى": w = w.replace(ch, "")
    return w

def find_phrase(C, ai, phrase_words):
    """(start, end) word positions of the phrase in ayah ai (compare without alef), else None"""
    ws = [gskel(C.rev[w]) for w in C.ids[ai]]; ph = [gskel(w) for w in phrase_words]
    for i in range(len(ws) - len(ph) + 1):
        if ws[i:i + len(ph)] == ph: return (i, i + len(ph))
    return None

def sakhawi_report(C, fams, out):
    data = gold.load_sakhawi()
    if data is None:
        out.append("(no sakhawi.json found)"); return None
    found = 0; rows = []
    for r in data:
        need = {}
        for g in r["groups"]:
            for k in g["ayahs"]:
                need[k] = g.get("form") or r["phrase"]
        ais = {C.index_of[k]: need[k] for k in need if k in C.index_of}
        if not ais: continue
        miss_keys = [k for k in need if k not in C.index_of]
        best = None
        pw = [normalize_word(w) for w in r["phrase"].split()]
        for f in fams:
            by = {m["ayah"]: m for m in f["members"]}
            have = [a for a in ais if a in by]
            if best is None or len(have) > best[0]: best = (len(have), f, by)
            if len(have) < len(ais): continue
            cov = True
            for a in ais:
                span = by[a]["span"]
                loc = find_phrase(C, a, pw)
                if loc is not None and not (span[0] <= loc[0] and loc[1] <= span[1]): cov = False
            if cov:
                best = (len(have), f, by, True); break
        ok = best is not None and len(best) == 4
        found += ok
        rows.append("%s %-8s %-30s %s" % ("FOUND  " if ok else ("PARTIAL" if best and best[0] >= 2 else "MISSING"), r["id"], r["phrase"][:30],
                                          ("fam #%d n=%d %d/%d ayahs" % (best[1]["id"], len(best[1]["members"]), best[0], len(ais))) if best and best[0] else ""))
    out.extend(rows)
    out.append("Sakhawi rules found: %d of %d" % (found, len(data)))
    return found, len(data)


# ---- variant rule layer (rules.py) -----------------------------------------------------------------------------------
ARTIFACTS = {"S24": {"15:32"}, "S30": {"70:24", "70:25"}}    # gold entries that are not one phrase: 15:32 has different wording; 70:24-25 spans two ayahs

def rule_sakhawi(C, fams, rls, out):
    """A Sakhawi rule is found by the rule layer when ONE variant rule contains every ayah of all its gold groups (artifact ayahs of S24 / S30 are
    removed and reported apart). Also reports which rules were found by a family OR a rule."""
    data = gold.load_sakhawi()
    if data is None: return None
    fam_found = set()
    tmp = []
    sakhawi_report(C, fams, tmp)
    for line in tmp:
        if line.startswith("FOUND"): fam_found.add(line.split()[1])
    res = {}
    for r in data:
        need = {C.index_of[k] for g in r["groups"] for k in g["ayahs"] if k in C.index_of}
        clean = {C.index_of[k] for g in r["groups"] for k in g["ayahs"] if k in C.index_of and k not in ARTIFACTS.get(r["id"], ())}
        pw = {gskel(proto.soft_key(normalize_word(w))) for w in r["phrase"].split()}
        def on_topic(x):
            cw = {gskel(w) for w in x["core_words"]}
            return cw <= pw or pw <= cw
        best = max((x for x in rls if on_topic(x) and len(x["ayahs"]) <= 3 * len(clean) + 2), key=lambda x: (len(clean & x["ayahs"]), -len(x["ayahs"])), default=None)
        have = len(clean & best["ayahs"]) if best else 0
        res[r["id"]] = (r, have, len(clean), best, clean <= best["ayahs"] if best else False, need <= best["ayahs"] if best else False)
    out.append("%-7s %-8s %-26s %-6s %s" % ("status", "id", "phrase", "family", "best rule (ayahs of the gold set inside it / gold ayahs)"))
    n_rule = n_any = 0; n_rule_clean = 0
    for sid, (r, have, tot, best, ok_clean, ok_full) in res.items():
        inf = sid in fam_found
        ok = ok_full
        n_rule += ok; n_rule_clean += ok_clean; n_any += (ok_clean or inf)
        tag = "RULE   " if ok_clean else ("PART   " if have >= 2 else "-      ")
        out.append("%s %-8s %-26s %-6s %s" % (tag, sid, r["phrase"][:26], "FOUND" if inf else "-",
                   ("R%d core '%s' %d/%d ayahs (rule has %d)%s" % (best["id"], best["core_text"], have, tot, len(best["ayahs"]), "" if ok_full or sid not in ARTIFACTS else "; full gold incl. artifact ayahs: no")) if best and have else ""))
    out.append("Sakhawi found by the rule layer: %d of %d (artifact ayahs removed for S24, S30: %d)" % (n_rule, len(data), n_rule_clean))
    out.append("Sakhawi found by a family OR a rule: %d of %d (families alone: %d)" % (n_any, len(data), len(fam_found)))
    return res

def rules_report(C, fams, rls, out, n_examples=10, seed=3):
    out.append("variant rules: %d (cores of 2-4 words, >= %d ayahs, >= 2 variants, minority <= %d%%); places in rules: %d ayahs" % (
        len(rls), rules.R["MIN_AYAHS"], round(100 * rules.R["MINORITY_MAX"]), len({a for r in rls for a in r["ayahs"]})))
    sz = collections.Counter(min(r["n"] // 10 * 10, 60) for r in rls)
    out.append("rules by number of ayahs (decade, 60 = 60+): " + ", ".join("%d:%d" % kv for kv in sorted(sz.items())))
    out.append("largest rule: %d ayahs; rules with > 25 ayahs (would not fit a family): %d" % (max(r["n"] for r in rls), sum(1 for r in rls if r["n"] > 25)))
    out.append("")

def rule_sensitivity(C, fams, out):
    out.append("Sensitivity of the minority limit (share of places outside the majority variant):")
    for lab, over in (("<= 40%", {}), ("<=40% + plurality tier (sets of >= 8 places with a majority > 50%)", {"RELAX_N": 8}), ("<= 45%", {"MINORITY_MAX": 0.45}), ("<= 50%", {"MINORITY_MAX": 0.5}), ("<= 55%", {"MINORITY_MAX": 0.55})):
        r2 = rules.build_rules(C, over); tmp = []
        res = rule_sakhawi(C, fams, r2, tmp)
        ids = [sid for sid, v in res.items() if v[4]]
        out.append("%s: %d rules, Sakhawi found by the rule layer %d: %s" % (lab, len(r2), len(ids), " ".join(ids)))

def rule_examples(C, rls, out, names=("سوف تعلمون", "خالدين فيها", "اليوم الءاخر", "الفوز العظيم", "بغير", "غفور حليم"), n=20, seed=3):
    out.append("Sakhawi-like rules (picked by core text; a Sakhawi set that is not a rule at the 40% limit is absent):")
    shown = set()
    for nm in names:
        for r in rls:
            if nm in r["core_text"] and r["id"] not in shown:
                out.append(rules.describe_rule(C, r, 10)); shown.add(r["id"]); break
    out.append("\nSets that fail the 40% limit but have a plurality (only with RELAX_N=8, not in the default list):")
    relaxed = rules.build_rules(C, {"RELAX_N": 8})
    for nm in ("سوف تعلمون", "الفوز العظيم", "بغير الحق"):
        for r in relaxed:
            if r["core_text"].endswith(nm) or r["core_text"] == nm:
                out.append(rules.describe_rule(C, r, 10)); break
    path = os.path.join(HERE, "precision_labels.json")
    labels = json.load(open(path, encoding="utf-8")) if os.path.exists(path) else {}
    smp = random.Random(seed).sample(rls, n)
    key = lambda r: "RULE|%s|%d" % (r["core_text"], r["n"])
    cnt = collections.Counter(labels.get(key(r), "unjudged") for r in smp)
    out.append("\n%d random rules (seed %d), judged by reading: genuine %d, stock %d, wrong %d, unjudged %d" % (n, seed, cnt["genuine"], cnt["stock"], cnt["wrong"], cnt["unjudged"]))
    for r in smp: out.append("[%s] %s" % (labels.get(key(r), "unjudged"), rules.describe_rule(C, r, 8)))
    out.append("\nFirst 10 rules by size:")
    for r in rls[:10]: out.append(rules.describe_rule(C, r, 6))

# ---- misses --------------------------------------------------------------------------------------------------------
def diagnose(C, cand, s, m):
    """why this gold pair is not linked: best pair of ayahs (s x m) by exact words of the local alignment; reason from pair_span"""
    best = None
    for k1 in s:
        for k2 in m:
            a, b = C.index_of[k1], C.index_of[k2]
            A = proto.align(C.ids[a], C.soft[a], C.ids[b], C.soft[b], C.rev)
            ex = A.exact if A else 0
            if best is None or ex > best[0]: best = (ex, a, b, A)
    ex, a, b, A = best
    why = []
    r = proto.pair_span(C, a, b, why)
    seeded = (min(a, b), max(a, b)) in cand
    reason = why[0] if why else None
    return dict(a=a, b=b, exact=ex, A=A, kept=r is not None, reason=reason, seeded=seeded)

def miss_analysis(C, cand, fams, gp, out, nsample=40, seed=5):
    idx = link_index(C, fams)
    missed = [(s, m, c, f) for s, m, c, f in gp if not pair_found(C, idx, s, m)]
    out.append("Missed gold pairs (any family kind, no filter): %d of %d" % (len(missed), len(gp)))
    cnt = collections.Counter()
    infos = []
    for s, m, c, f in missed:
        d = diagnose(C, cand, s, m)
        multi = len(s) > 1 or len(m) > 1
        if d["kept"]: cls = "kept pair-span but no common family"
        elif d["reason"] is None: cls = "?"
        else: cls = d["reason"][0]
        if d["exact"] <= 1: cls = "no lexical overlap (<=1 shared word)"
        elif d["exact"] == 2 and cls == "too_short": cls = "too_short (2 words)"
        cnt[cls] += 1
        infos.append((s, m, d, cls))
    out.append("Auto classes of the misses (exact = shared words of the best local alignment):")
    for k, v in cnt.most_common(): out.append("  %-42s %4d" % (k, v))
    rng = random.Random(seed)
    sample = rng.sample(infos, min(nsample, len(infos)))
    out.append("\n%d sampled misses (seed %d): text of both ayahs (normalized words), shared words, auto class" % (len(sample), seed))
    for n, (s, m, d, cls) in enumerate(sample, 1):
        a, b = d["a"], d["b"]
        out.append("%2d. %s | %s   exact=%d  [%s] %s" % (n, "+".join(s), "+".join(m), d["exact"], cls, ("" if d["reason"] is None else str(d["reason"][1]))))
        out.append("      %s: %s" % (C.keys[a], " ".join(C.rev[w] for w in C.ids[a])))
        out.append("      %s: %s" % (C.keys[b], " ".join(C.rev[w] for w in C.ids[b])))
        if d["A"] and d["A"].exact >= 2:
            out.append("      shared: " + " ".join(C.rev[C.ids[a][i]] for i, j, k in d["A"].cols if k == "M"))
    return infos

# ---- precision -----------------------------------------------------------------------------------------------------
def display_set(fams):
    """the filter the app would use: at most DISPLAY_MAX members and confusability >= DISPLAY_CONF, any kind"""
    return [f for f in fams if display_ok(f)]

def fam_key(C, f):
    return "%s+%d|%s" % (C.keys[f["first"]], len(f["members"]), " ".join(C.rev[w] for w in f["cons"][:3]))

def sample_precision(C, fams, kind="NEAR", n=100, seed=2024):
    pool = [f for f in fams if f["kind"] == kind and len(f["members"]) <= DISPLAY_MAX]
    return random.Random(seed).sample(pool, min(n, len(pool))), len(pool)

SAMPLES = (("NEAR", 40, 2025), ("IDENTICAL", 20, 78), ("FORK", 40, 31))

def precision_report(C, fams, out):
    path = os.path.join(HERE, "precision_labels.json")
    labels = json.load(open(path, encoding="utf-8")) if os.path.exists(path) else {}
    for kind, n, seed in SAMPLES:
        smp, pool = sample_precision(C, fams, kind, n, seed)
        out.append("%s families with <= %d members: pool %d; random sample %d (seed %d), judged by reading the Arabic" % (kind, DISPLAY_MAX, pool, len(smp), seed))
        out.append("  confusability cut-off:  " + "  ".join("%6s" % ("c>=%d" % c) for c in (0, 30, 40, 60)))
        rows = collections.defaultdict(dict)
        for c in (0, 30, 40, 60):
            sub = [f for f in smp if f["confusability"] >= c]
            cnt = collections.Counter(labels.get(fam_key(C, f), "unjudged") for f in sub)
            rows["shown"][c] = len(sub); rows["genuine"][c] = cnt["genuine"]; rows["stock"][c] = cnt["stock"]; rows["wrong"][c] = cnt["wrong"]
            rows["unjudged"][c] = cnt["unjudged"]
        for r in ("shown", "genuine", "stock", "wrong", "unjudged"):
            out.append("  %-22s " % r + "  ".join("%6d" % rows[r][c] for c in (0, 30, 40, 60)))
        out.append("  noise (stock+wrong)/shown: " + "  ".join("%5.1f%%" % (100.0 * (rows["stock"][c] + rows["wrong"][c]) / max(1, rows["shown"][c])) for c in (0, 30, 40, 60)))
        for f in smp:
            lab = labels.get(fam_key(C, f))
            if lab in ("stock", "wrong"): out.append("  [%s, c=%d] %s" % (lab, f["confusability"], describe_family(C, f, None, 3).replace("\n", "\n      ")))
    return None

# ---- scopes --------------------------------------------------------------------------------------------------------
def top_scope(C, fams, ayahs, mode, title, out, n=25, filt=True):
    res = proto.families_in(fams, ayahs, mode)
    res.sort(key=lambda t: -t[0]["confusability"])
    out.append("\n### %s (%s): %d families, top %d by confusability" % (title, mode, len(res), n))
    for f, ms in res[:n]:
        out.append(proto.describe_family(C, f, ms, maxm=8))

# ---- old index comparison (kept from the prototype) ------------------------------------------------------------
def load_old(C):
    pairs = set(); path = proto.REPO + "/composeApp/src/commonMain/composeResources/files/quran/similar.tsv"
    groups = []
    for line in open(path, encoding="utf-8"):
        if line.startswith("#") or not line.strip(): continue
        f = line.rstrip("\n").split("\t")
        if f[0] == "P":
            a = C.index_of[f[1]]
            for e in f[2:]:
                k = e.split("=")[0]; b = C.index_of[k]; pairs.add((min(a, b), max(a, b)))
        elif f[0] == "R":
            groups.append([C.index_of[k] for k in f[2:]])
    return pairs, groups

def stats(C, cand, pairs, fams, rt, out):
    out.append("candidates %d, kept pair-spans %d, families %d, runtime %.1fs" % (len(cand), len(pairs), len(fams), rt))
    out.append("kinds: " + str(dict(collections.Counter(f["kind"] for f in fams))))
    out.append("sub-families (extends another family): %d" % sum(1 for f in fams if f.get("extends")))
    fk = [f for f in fams if f["kind"] == "FORK"]
    out.append("FORK families: %d (members with a diverging neighbour: %d of %d members)" % (len(fk), sum(f["fork_n"] for f in fk), sum(len(f["members"]) for f in fk)))
    out.append("members with FORK_AFTER: %d, FORK_BEFORE: %d (all kinds, divergent only)" % tuple(
        sum(1 for f in fams for m in f["members"] for k in m.get("forks", ()) if k["op"] == op and not k["major"]) for op in ("FORK_AFTER", "FORK_BEFORE")))
    bp = os.path.join("/private/tmp/claude-501/s/595498838090/scratchpad/m1", "before_fams.json")
    if os.path.exists(bp):
        before = json.load(open(bp, encoding="utf-8")); tr = collections.Counter()
        for f in fams:
            b = before.get("%d|%s" % (f["first"], " ".join(C.rev[w] for w in f["cons"])))
            tr[(b[0] if b else "new", f["kind"])] += 1
        out.append("kind before -> after (matched by first ayah + consensus; 'new' = no such family before): " + ", ".join("%s->%s %d" % (a, b, n) for (a, b), n in sorted(tr.items())))
    sizes = collections.Counter(min(len(f["members"]), 16) for f in fams)
    out.append("members distribution (16 = 16+): " + ", ".join("%d:%d" % kv for kv in sorted(sizes.items())))
    out.append("max family size %d" % max(len(f["members"]) for f in fams))
    allay = {m["ayah"] for f in fams for m in f["members"]}
    near = {m["ayah"] for f in fams if f["kind"] == "NEAR" for m in f["members"]}
    out.append("ayahs in any family: %d; in NEAR families: %d" % (len(allay), len(near)))
    for th in (30, 40, 60, 80):
        s = {m["ayah"] for f in fams if f["kind"] == "NEAR" and f["confusability"] >= th for m in f["members"]}
        nf = sum(1 for f in fams if f["kind"] == "NEAR" and f["confusability"] >= th)
        out.append("  NEAR with confusability >= %d: %d families, %d ayahs" % (th, nf, len(s)))
    d = display_set(fams)
    out.append("display set (display filter: <=%d members, NEAR any conf, IDENTICAL conf>=30, FORK conf>=%d): %d families, %d ayahs" % (DISPLAY_MAX, DISPLAY_FORK_CONF, len(d), len({m["ayah"] for f in d for m in f["members"]})))

def rasm_check(C, fams, out):
    """Change regions whose two sides are the same letters (spelling / word-division only, e.g. لكيلا / لكي لا) are not differences: they must not be
    in any member's ops. Counts regions that are suppressed (rendered as plain words) and any that leaked into ops."""
    leaked = 0; supp = 0
    for f in fams:
        for m in f["members"]:
            for o in m["ops"]:
                if o[0] != "SUBST" or o[1] < 0 or o[3] < 0: continue
                xw = "".join(C.rev[f["cons"][i]] for i in range(o[1], o[2])); yw = "".join(C.rev[C.ids[m["ayah"]][j]] for j in range(o[3], o[4]))
                if xw == yw: leaked += 1
            supp += m.get("spacing", 0)
    out.append("same-letter (spelling / word-division) change regions leaked into ops: %d; suppressed: %d" % (leaked, supp))

# ---- sweep ---------------------------------------------------------------------------------------------------------
SWEEP = [
 ("baseline", {}),
]

def run_with(over):
    saved = dict(proto.P)
    proto.P.update(over)
    proto._soft_cache.clear()
    try:
        return proto.run(verbose=False)
    finally:
        proto.P.clear(); proto.P.update(saved)

def sweep(rows, gp):
    lines = ["%-46s %5s %5s %7s %7s %7s %6s %6s %6s" % ("config", "refs", "fams", "W-all", "W-near", "W-disp", "ayahs", "disp", "rt")]
    for name, over in rows:
        C, cand, pairs, fams, rt = run_with(over)
        n = len(gp)
        wa = waqar_recall(C, fams, gp); wn = waqar_recall(C, fams, gp, ("NEAR",)); wd = waqar_recall(C, fams, gp, ("NEAR", "IDENTICAL", "FORK"), 0, DISPLAY_MAX)
        ds = display_set(fams)
        lines.append("%-46s %2d/30 %5d %6.1f%% %6.1f%% %6.1f%% %6d %6d %5.1fs" % (name, ref_count(C, fams), len(fams), 100 * wa / n, 100 * wn / n, 100 * wd / n,
                                                                       len({m["ayah"] for f in fams for m in f["members"]}), len(ds), rt))
        print(lines[-1], file=sys.stderr)
    return lines

def main():
    arg = sys.argv[1] if len(sys.argv) > 1 else ""
    C, cand, pairs, fams, rt = proto.run(verbose=False)
    gp = gold.waqar_pairs(C.keys)
    if arg == "sweep":
        import sweep_rows
        print("\n".join(sweep(sweep_rows.ROWS, gp))); return
    if arg == "sample":
        for kind, n, seed in SAMPLES:
            smp, pool = sample_precision(C, fams, kind, n, seed)
            print("==", kind, "pool", pool)
            for i, f in enumerate(smp, 1):
                print("[%d] key=%s n=%d c=%d | %s" % (i, fam_key(C, f), len(f["members"]), f["confusability"], " ".join(C.rev[w] for w in f["cons"])))
        return
    out = []
    notes = os.path.join(HERE, "M1_NOTES.md")
    out.append(open(notes, encoding="utf-8").read() if os.path.exists(notes) else "# M1 report: mutashabihat prototype v2")
    out.append("\n# Generated tables (python3 eval.py)\n\nParameters: `%s`\n" % str(proto.P))
    sw = os.path.join(HERE, "sweep_results.txt")
    if os.path.exists(sw): out.append("## Parameter sweep (table is from before the FORK change; re-run python3 eval.py sweep to refresh it; python3 eval.py sweep; refs = of 30, W-all = Waqar recall any family, W-near = NEAR only, W-disp = any kind <= 15 members, disp = families of the old display filter conf>=30 <= 15 members)\n```\n" + open(sw, encoding="utf-8").read().rstrip() + "\n```")
    out.append("## a) Reference sets (30)\n```")
    ref_report(C, fams, out)
    out.append("```\n## b) Stats\n```")
    stats(C, cand, pairs, fams, rt, out)
    rasm_check(C, fams, out)
    out.append("```\n## c) Waqar144 recall\n```")
    waqar_table(C, fams, gp, out)
    out.append("```\n## d) Sakhawi gold\n```")
    sakhawi_report(C, fams, out)
    out.append("```\n## d2) Variant rules (rules.py, not families)\n```")
    rls = rules.build_rules(C)
    rules_report(C, fams, rls, out)
    rule_sakhawi(C, fams, rls, out)
    out.append("")
    rule_sensitivity(C, fams, out)
    out.append("```\n## d3) Variant rule examples and precision sample\n```")
    rule_examples(C, rls, out, n=20)
    out.append("```\n## e) Waqar144 misses\n```")
    miss_analysis(C, cand, fams, gp, out)
    out.append("```\n## f) Precision sample\n```")
    precision_report(C, fams, out)
    out.append("```\n## g) Juz 1 and Juz 30, inside\n```")
    top_scope(C, fams, proto.juz_ayahs(C, 1), "inside", "Juz 1", out, 30)
    top_scope(C, fams, proto.juz_ayahs(C, 30), "inside", "Juz 30", out, 30)
    out.append("```")
    text = "\n".join(out)
    open(os.path.join(HERE, "M1_REPORT.md"), "w", encoding="utf-8").write(text + "\n")
    print(text)

if __name__ == "__main__": main()
