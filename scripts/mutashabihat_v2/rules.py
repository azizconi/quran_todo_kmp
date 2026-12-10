#!/usr/bin/env python3
"""VARIANT RULE layer (not families): a short core phrase (2-4 words) that stands in many ayahs in a few spellings that differ only by
a conjunction / preposition prefix (و ف ب ل), the definite article, or one added / omitted adjacent word (al-Sakhawi's "rule + exceptions":
فسوف تعلمون x6, سوف تعلمون x3, وسوف, لسوف). No member cap. stdlib only.

Core = a run of 2-4 words compared through the SOFT key (proto.soft_key: leading و/ف, then ب/ل, then ال removed); the core must occur in >= MIN_AYAHS
ayahs (one place per ayah). An occurrence may have ONE inserted stock word between two core words (ولا باليوم الاخر against واليوم الاخر).
Variants are read on one axis:
  form    the hard words of the core span: spellings that differ by a conjunction / preposition prefix, the article, or the inserted stock word;
  after / before   (only when all places have the same form) the most frequent neighbour word is present or not (خالدين فيها [ابدا] x11 against x29).
A rule is emitted when there are >= 2 variants and the minority variants together are <= MINORITY_MAX of the places (a real exception, not an even
split). Cores made only of stock words (soft df >= STOP_DF) or of fewer than MIN_SOFT_LETTERS letters are dropped. A rule whose ayahs (>= NEST_OVERLAP)
sit inside a bigger accepted rule that shares a core word is dropped (one phrase, one rule)."""
import collections, sys
import proto
from proto import soft_of

PROTECT = {"الله", "الذي", "الذين", "التي", "اللذين", "اللاتي", "اللائي", "الان", "الي"}
R = dict(MIN_AYAHS=4, MAX_AYAHS=120, MIN_N=2, MAX_N=4, MINORITY_MAX=0.40, STOP_DF=250, PARTICLE_DF=500, MIN_SOFT_LETTERS=5,
         ATTACH_MIN=2, ATTACH_FRAC=0.20, NEST_OVERLAP=0.8, GAP=True, RELAX_N=8)

def build_rules(C, over=None):
    cfg = dict(R); cfg.update(over or {})
    # own soft key: proto.soft_key, except that words whose article-less form is a different word keep their ال (الله / له, الذي / ذي, الان / ان ...)
    svocab, srev, soft = {}, {}, []
    for ids in C.ids:
        sl = []
        for w in ids:
            t = C.rev[w]; k = t if t in PROTECT else proto.soft_key(t)
            if k not in svocab: svocab[k] = len(svocab); srev[svocab[k]] = k
            sl.append(svocab[k])
        soft.append(sl)
    sdf = collections.Counter()
    for sl in soft:
        for w in set(sl): sdf[w] += 1
    stop = lambda w: sdf[w] >= cfg["STOP_DF"]
    particle = lambda w: sdf[w] >= cfg["PARTICLE_DF"] and srev[w] != "الله"
    idx = collections.defaultdict(list)     # soft n-gram -> [(ai, pos)] contiguous
    for ai, sl in enumerate(soft):
        for n in range(cfg["MIN_N"], cfg["MAX_N"] + 1):
            for k in range(len(sl) - n + 1): idx[tuple(sl[k:k + n])].append((ai, k))
    w_ays = collections.defaultdict(set)
    for ai, sl in enumerate(soft):
        for w in set(sl): w_ays[w].add(ai)
    pos_of = []                           # per ayah: soft id -> positions
    for sl in soft:
        d = collections.defaultdict(list)
        for k, w in enumerate(sl): d[w].append(k)
        pos_of.append(d)

    def gap_matches(ai, core):
        """occurrences of core with exactly one inserted stock word between two consecutive core words: [(start, end)]"""
        sl = soft[ai]; out = []
        for k in pos_of[ai].get(core[0], ()):
            for cut in range(1, len(core)):         # insert after core word cut-1
                pat = list(core[:cut]) + [None] + list(core[cut:])
                if k + len(pat) > len(sl): continue
                if all(p is None and stop(sl[k + t]) or p == sl[k + t] for t, p in enumerate(pat)): out.append((k, k + len(pat)))
        return out

    cands = []
    for core, occ in idx.items():
        ays = {ai for ai, _ in occ}
        if len(ays) < 2 or len(ays) > cfg["MAX_AYAHS"]: continue
        if all(stop(w) for w in core): continue
        if sum(1 for w in core if not particle(w)) < max(2, len(core) - 1): continue
        if sum(len(srev[w]) for w in core) < cfg["MIN_SOFT_LETTERS"]: continue
        places = {}                         # ayah -> (start, end), first occurrence
        for ai, k in sorted(occ):
            if ai not in places: places[ai] = (k, k + len(core))
        if cfg["GAP"]:
            cand_ay = set.intersection(*(w_ays[w] for w in core)) - set(places)
            for ai in sorted(cand_ay):
                g = gap_matches(ai, core)
                if g: places[ai] = g[0]
        if len(places) < cfg["MIN_AYAHS"] or len(places) > cfg["MAX_AYAHS"]: continue
        cands.append((core, places))

    rules = []
    for core, places in cands:
        N = len(places)
        spell = collections.Counter(tuple(C.ids[ai][s:e]) for ai, (s, e) in places.items() if e - s == len(core))
        if not spell: spell = collections.Counter(tuple(C.ids[ai][s:e]) for ai, (s, e) in places.items())
        disp = max(spell, key=lambda t: (spell[t], -sum(len(C.rev[w]) for w in t)))
        ctext = " ".join(C.rev[w] for w in disp)
        # axis 1 "form": the hard words of the core span (prefix / article / one stock word inside differ)
        axes = []
        form = collections.defaultdict(list)
        for ai, (s, e) in sorted(places.items()): form[" ".join(C.rev[w] for w in C.ids[ai][s:e])].append(ai)
        axes.append(("form", None, dict(form)))
        # axes 2 / 3 "after" / "before": the most frequent neighbour (compared by soft key) is present or not
        for sd in (("after", "before") if len(form) == 1 else ()):     # the core already varies by prefix / article: that is the rule, a neighbour axis would only hide it
            cnt = collections.Counter(); nb = {}
            for ai, (s, e) in places.items():
                k = s - 1 if sd == "before" else e
                if 0 <= k < len(soft[ai]): cnt[soft[ai][k]] += 1; nb.setdefault(soft[ai][k], C.rev[C.ids[ai][k]])
            if not cnt: continue
            w, c = cnt.most_common(1)[0]
            if c < cfg["ATTACH_MIN"] or c < cfg["ATTACH_FRAC"] * N: continue
            yes, no = [], []
            for ai, (s, e) in sorted(places.items()):
                k = s - 1 if sd == "before" else e
                (yes if 0 <= k < len(soft[ai]) and soft[ai][k] == w else no).append(ai)
            if not yes or not no: continue
            lab_yes = (nb[w] + " " + ctext) if sd == "before" else (ctext + " " + nb[w])
            lab_no = ("[no %s] %s" % (nb[w], ctext)) if sd == "before" else ("%s [no %s]" % (ctext, nb[w]))
            axes.append((sd, nb[w], {lab_yes: yes, lab_no: no}))
        for axis, word, vd in axes:
            if len(vd) < 2: continue
            vl = sorted(vd.items(), key=lambda kv: (-len(kv[1]), kv[0]))
            maj_n = len(vl[0][1])
            if N - maj_n > cfg["MINORITY_MAX"] * N and not (N >= cfg["RELAX_N"] and maj_n * 2 > N): continue   # RELAX_N: sets of >= RELAX_N places also pass with a plain majority (> 50%); 0 = off
            rules.append(dict(core=core, core_words=[srev[w] for w in core], core_text=ctext, n=N, axis=axis, word=word,
                              variants=[dict(text=t, count=len(a), ayahs=a) for t, a in vl], ayahs=set(places), minority=N - maj_n, places=dict(places)))
            break
    # nesting: a rule whose ayahs are (>= NEST_OVERLAP) inside a bigger accepted rule with a contained / containing core is dropped
    rules.sort(key=lambda r: (-r["n"], -len(r["core"]), r["core_text"]))
    def contains(a, b):
        return any(a[i:i + len(b)] == b for i in range(len(a) - len(b) + 1))
    kept = []
    for r in rules:
        dup = False
        for k in kept:
            if set(k["core"]) & set(r["core"]) and len(r["ayahs"] & k["ayahs"]) >= cfg["NEST_OVERLAP"] * len(r["ayahs"]):
                dup = True; break
        if not dup: kept.append(r)
    for i, r in enumerate(kept): r["id"] = i + 1
    return kept

def describe_rule(C, r, maxay=8):
    lines = ["R%d  core: %s   (%d ayahs, majority %d, exceptions %d; axis %s)" % (r["id"], r["core_text"], r["n"], r["variants"][0]["count"], r["minority"], r["axis"] + (" " + r["word"] if r["word"] else ""))]
    for j, v in enumerate(r["variants"]):
        ay = " ".join(C.keys[a] for a in v["ayahs"][:maxay]) + (" ..+%d" % (len(v["ayahs"]) - maxay) if len(v["ayahs"]) > maxay else "")
        lines.append("   %s %-34s x%-3d %s" % ("*" if j == 0 else " ", v["text"], v["count"], ay))
    return "\n".join(lines)

if __name__ == "__main__":
    C = proto.Corpus()
    rs = build_rules(C)
    print("rules:", len(rs))
    for r in rs[:int(sys.argv[1]) if len(sys.argv) > 1 else 20]: print(describe_rule(C, r))
