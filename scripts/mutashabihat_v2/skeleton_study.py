#!/usr/bin/env python3
"""Validation of the word comparison form (see proto.normalize_word). Writes skeleton_merges.txt.
Old form  = marks dropped, dagger alef U+0670 dropped (the prototype).
New form  = marks dropped, dagger alef kept as alef except on a final alef maqsura (proto.normalize_word).
Section 1: groups of raw Uthmani spellings that are now ONE word although the old form kept them apart (the rasm-only variants that used to be
           reported as differences). Section 2: old-form words that the new form SPLITS (old form joined different words, e.g. عمل / عامل).
Section 3: the rejected alternative: remove every non-initial alef (skeleton), what it would have merged (false merges such as كتب / كتاب)."""
import collections, sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import proto

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "skeleton_merges.txt")

def old_norm(word):
    out = []
    for c in word:
        if c in proto.ALEF_LIKE: c = "ا"
        elif c in proto.YEH_LIKE: c = "ي"
        elif c == "ة": c = "ه"
        elif c in proto.HAMZA_CARRIERS: c = "ء"
        code = ord(c)
        if 0x0621 <= code <= 0x063A or 0x0641 <= code <= 0x064A: out.append(c)
    return "".join(out)

def main():
    raw = collections.defaultdict(collections.Counter)    # new form -> raw spelling -> count
    first = {}
    for line in open(proto.QURAN, encoding="utf-8"):
        f = line.rstrip("\n").split("\t")
        if f[0] != "A": continue
        for t in f[-1].split():
            n = proto.normalize_word(t)
            if not n: continue
            raw[n][t] += 1
            first.setdefault(t, "%s:%s" % (f[2], f[3]))
    new_of_old = collections.defaultdict(set); old_count = collections.Counter(); old_of_new = collections.defaultdict(set)
    for n, spell in raw.items():
        for t, c in spell.items():
            o = old_norm(t); new_of_old[o].add(n); old_of_new[n].add(o); old_count[o] += c
    L = []
    # 1. new-form words reached by raw spellings that the OLD form kept apart
    merged = [(n, sorted(os_)) for n, os_ in old_of_new.items() if len(os_) > 1]
    L.append("# 1. Words that are now ONE word although the old form had them apart (rasm-only variants): %d" % len(merged))
    L.append("#    new form | old forms (each with its raw Uthmani spellings, count, first place)")
    def spells(o, n):
        return ["%s x%d %s" % (t, c, first[t]) for t, c in raw[n].most_common() if old_norm(t) == o]
    for n, os_ in sorted(merged, key=lambda x: -sum(old_count[o] for o in x[1])):
        L.append("%s  <=  %s" % (n, "  ||  ".join("%s [%s]" % (o, "; ".join(spells(o, n)[:3])) for o in os_)))
    # 2. old-form words that the new form splits
    split = [(o, sorted(ns)) for o, ns in new_of_old.items() if len(ns) > 1]
    L.append("")
    L.append("# 2. Old-form words that the new form SPLITS into different words (the old form joined them): %d" % len(split))
    for o, ns in sorted(split, key=lambda x: -old_count[x[0]]):
        L.append("%s (x%d) => %s" % (o, old_count[o], "  |  ".join("%s [%s]" % (n, "; ".join("%s x%d %s" % (t, c, first[t]) for t, c in raw[n].most_common(2))) for n in ns)))
    # 3. rejected: alef-removal skeleton on the new form
    skel = lambda w: w[:1] + w[1:].replace("ا", "")
    grp = collections.defaultdict(list)
    for n in raw: grp[skel(n)].append(n)
    bad = [sorted(g, key=lambda n: -sum(raw[n].values())) for g in grp.values() if len(g) > 1]
    L.append("")
    L.append("# 3. REJECTED: removing every non-initial alef would merge %d groups of DIFFERENT words (examples by frequency):" % len(bad))
    for g in sorted(bad, key=lambda g: -sum(sum(raw[n].values()) for n in g))[:60]:
        L.append("   " + "  =  ".join("%s (x%d, %s)" % (n, sum(raw[n].values()), first[raw[n].most_common(1)[0][0]]) for n in g[:5]))
    open(OUT, "w", encoding="utf-8").write("\n".join(L) + "\n")
    print("rasm-only merged words:", len(merged), "| old forms split:", len(split), "| rejected skeleton merges:", len(bad))
    print("occurrences covered by merged groups:", sum(sum(old_count[o] for o in os_) for n, os_ in merged))

if __name__ == "__main__": main()
