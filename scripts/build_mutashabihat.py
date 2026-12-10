#!/usr/bin/env python3
"""Builds the index of similar passages (mutashabihat lafziyya) v2 from the Quran text that ships inside the app: PHRASE FAMILIES, not ayah pairs.

Source: composeApp/src/commonMain/composeResources/files/quran/quran-uthmani.tsv (Tanzil text, see build_quran_asset.py). Nothing else is used:
no file of QUL or of any other service goes into the repository or the app, the families are computed from our own text.
Output: composeApp/src/commonMain/composeResources/files/quran/similar.tsv

Usage:
    python3 scripts/build_mutashabihat.py            # build, write the file, print the summary
    python3 scripts/build_mutashabihat.py --check    # print the summary and say whether the committed file equals a fresh build (exit 1 if not); writes nothing
    python3 scripts/build_mutashabihat.py --stdout   # build and print the summary, write nothing

Only the standard library is used. The detector itself (design: docs/redesign/MUTASHABIHAT_ALGORITHM.md, sections 4, 9) is the validated prototype in
scripts/mutashabihat_v2/ (`proto.py` families, `rules.py` variant rules, `eval.py` the evaluation against the gold sets); this script runs it and writes the
file. The thresholds that the owner's review may still change are named constants: the display filter (DISPLAY_*) is in `mutashabihat_v2/proto.py`, the
storage choices (STORE_HIDDEN, REFRAIN_*) are below. About 10 seconds.

How the words are compared (the SAME rules are in Kotlin, common/similar/WordNormalizer.kt `normalizeSimilarWord`; keep them equal):
  * an ayah is split by white space; the Bismillah that opens the first ayah of the surahs 2-114 (except 9) is dropped (its first four words); a token that
    has no letter (the sign of a quarter of a hizb, a pause mark) is no word;
  * a word is normalized: every mark is removed (harakat, Quranic annotation signs, tatweel), the letters that differ only in spelling are made one: alef with
    hamza or madda and alef wasla -> alef, alef maqsura -> yeh, teh marbuta -> heh, waw and yeh with hamza -> hamza;
  * the NEW rule of M1 (the spelling of the Uthmani mushaf is not a difference): the dagger alef U+0670 becomes a real alef (6:135 "amil" = 39:39 "aamil"),
    except on a final alef maqsura (ala, huda), where it is no letter; a small waw / small yeh U+06E5 / U+06E6 INSIDE a word becomes waw / yeh (ibrahim), at the end
    of a word they are dropped (lahu, bihi).

What the file holds
  * FAMILIES: a phrase that stands in several places, with the places (members) and how each place differs from the common phrase (the consensus).
      kinds   N  NEAR       the words differ INSIDE the phrase (a word, a letter, the order, an added or omitted word)
              F  FORK       the same words, but a different beginning or continuation (84:7 / 84:10 "fa amma man utiya kitabahu" + different ending)
              I  IDENTICAL  the same words in every place, a repeated phrase
              R  REFRAIN    the whole ayah is the same in >= REFRAIN_MIN places (Ar-Rahman 13, Al-Mursalat 15, ...), one family per group
  * only families that pass the DISPLAY FILTER are written (STORE_HIDDEN = False): <= DISPLAY_MAX members; NEAR at any confusability; FORK from
    DISPLAY_FORK_CONF; IDENTICAL from DISPLAY_CONF; every REFRAIN. The rest of the families found (the file would be twice as big) only count in the summary.
  * VARIANT RULES ("the usual form x N, except ..."): a short phrase that stands in many ayahs in a few spellings (al-Sakhawi's rules).

File format (UTF-8, LF, no BOM; empty lines and lines that start with '#' are comments; fields are separated by a TAB; word indices are 0-based and count the
normalized words of an ayah as WordNormalizer splits it, the Bismillah of the first ayah dropped; "ranges" are INCLUSIVE: `5` is one word, `5-6` is two):

    V <2>                                         the version, the first line (a V line with only one field)
    F <id> <kind N|F|I|R> <conf> <size> <shown> <parent> <consensus>
                                                  id: 1, 2, ... in the order of the first place; conf: confusability 0-100 (higher = easier to mix up);
                                                  size: how many places the family has in the whole Quran (= its M lines); shown: 1/0 (0 only if STORE_HIDDEN);
                                                  parent: the id of the family whose phrase this one continues ("this phrase goes on further"), or -;
                                                  consensus: the common phrase, normalized words separated by a space
    M <id> <surah:ayah> <from> <to> <ops>         a place of family <id>: its words [from, to) (end exclusive) in the ayah; ops: how it differs from the consensus
                                                  (`=` when it does not), a comma separated list of
        L<r>[=<x>]   Letter    the word differs by a conjunction / preposition / article only (fa- / wa-, bi-, al-); <r> member words, <x> consensus words
        S<r>[=<x>]   Subst     the word(s) <r> stand instead of the consensus word(s) <x>
        A<r>         Add       the member has the word(s) <r> and the consensus has none
        O<at>=<x>    Omit      the member lacks the consensus word(s) <x>; they would stand BEFORE member word <at> (<at> = <to> when they are at the end)
        M<r>=<x>     Moved     the word order differs: member words <r> stand where the consensus has <x> at another place
        Z<r>=<x>     Same letters in another division into words (lakaila / laki la): no difference, kept so that the words can be paired with the consensus
        FA<r> FB<r>  Fork      the words after / before the phrase (<= 3 / <= 2 words) that differ from the other places = the fork. Lower case `fa<r>` `fb<r>` are the
                               same words of a place that follows the usual way (written only when the family has a fork on that side: the other side of the comparison)
        P<x>         Part      the member has only the consensus words <x> (a part of the phrase), the others are not in the ayah; absent = all of it
        #<g>         Form      NEAR only: the number of its form (0 = the usual form, 1, 2 ... by the number of places); two places of one form differ from the
                               consensus in the same way, so they do not differ from each other
      Everything else between the words of the member and the consensus is the same word, in the same order, so a place can be paired with the consensus
      word by word (Kotlin `SimilarMember.consensusMap`; this script checks it for every place: `verify`).
    G <ruleId> <core>                             a variant rule: the core phrase (normalized words)
    V <ruleId> <isMajority 0|1> <form> <s:a,...>  one form of rule <ruleId> and the ayahs that have it. <form> is the core as written there, or `[no X] core` /
                                                  `core [no X]` when the usual form has the word X before / after the core and this one has not. isMajority: the usual form
"""

import argparse
import collections
import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(ROOT, "scripts", "mutashabihat_v2"))
import proto  # noqa: E402  (the prototype: families, the display filter)
import rules as rules_mod  # noqa: E402  (the prototype: variant rules)

QURAN = os.path.join(ROOT, "composeApp", "src", "commonMain", "composeResources", "files", "quran", "quran-uthmani.tsv")
OUTPUT = os.path.join(ROOT, "composeApp", "src", "commonMain", "composeResources", "files", "quran", "similar.tsv")

VERSION = 2
STORE_HIDDEN = False     # True: families that do not pass the display filter are written too (shown = 0); the app does not need them today
REFRAIN_MIN = 3          # a whole ayah that stands in at least this many places with the same words is a REFRAIN family
REFRAIN_MIN_WORDS = 3
REFRAIN_CONF = 30        # their confusability (they are listed in their own block of the sheet, not ranked with the others)
KIND_LETTER = {"NEAR": "N", "FORK": "F", "IDENTICAL": "I"}

proto.QURAN = QURAN


# -- Encoding ---------------------------------------------------------------------------------------------------------------

def rng(a, b):
    """inclusive range a..b as text: `5` or `5-6`"""
    return str(a) if a == b else "%d-%d" % (a, b)


def runs(indices):
    """sorted indices -> list of (first, last) of consecutive ones"""
    out = []
    for j in sorted(indices):
        if out and out[-1][1] == j - 1:
            out[-1][1] = j
        else:
            out.append([j, j])
    return out


def omit_position(m, xlo):
    """the member word before which the consensus word xlo (omitted in the member) would stand"""
    last = None
    for i, j, k in m["cols"]:
        if i == xlo and k == "X":
            return (last + 1) if last is not None else m["span"][0]
        if j >= 0:
            last = j
    return m["span"][1]


def encode_ops(C, f, m, form):
    """the ops text of member m of family f; form: its form number (NEAR) or None"""
    n = len(f["cons"])
    toks = []
    x0, x1 = m["ref_span"]
    if (x0, x1) != (0, n):
        toks.append("P" + rng(x0, x1 - 1))
    moved = {q + t for p, q, k in m["orders"] for t in range(k)}
    for kind, xlo, xhi, ylo, yhi in m["ops"]:
        if kind == "ORDER":
            continue           # the moved words are written from m["orders"] (the op of a swap spans the words between them too)
        if kind == "OMIT":
            toks.append("O%d=%s" % (omit_position(m, xlo), rng(xlo, xhi - 1)))
            continue
        letter = {"LETTER": "L", "SUBST": "S", "ADD": "A"}[kind]
        words = [j for j in range(ylo, yhi) if j not in moved]
        for r, (a, b) in enumerate(runs(words)):
            tok = letter + rng(a, b)
            if letter != "A" and xlo >= 0 and r == 0:
                tok += "=" + rng(xlo, xhi - 1)
            toks.append(tok)
    blocks = []      # moved words as blocks [member start, consensus start, length]; the detector can list a word in two overlapping blocks, one word counts once
    for y, x in sorted({(q + t, p + t) for p, q, k in m["orders"] for t in range(k)}):
        if blocks and blocks[-1][0] + blocks[-1][2] == y and blocks[-1][1] + blocks[-1][2] == x:
            blocks[-1][2] += 1
        else:
            blocks.append([y, x, 1])
    for y, x, k in blocks:
        toks.append("M%s=%s" % (rng(y, y + k - 1), rng(x, x + k - 1)))
    # words that the alignment columns do not mention (between the aligned window and a moved block): added in the member / omitted from it
    cov_y = {c[1] for c in m["cols"] if c[1] >= 0} | moved
    cov_x = {c[0] for c in m["cols"] if c[0] >= 0} | {p + t for p, q, k in m["orders"] for t in range(k)}
    for a, b in runs(j for j in range(m["span"][0], m["span"][1]) if j not in cov_y):
        toks.append("A" + rng(a, b))
    for a, b in runs(x for x in range(x0, x1) if x not in cov_x):
        before = [c[1] for c in m["cols"] if c[0] >= 0 and c[0] < a and c[1] >= 0]
        toks.append("O%d=%s" % ((max(before) + 1) if before else m["span"][0], rng(a, b)))
    for z in m.get("z", ()):
        toks.append("Z%s=%s" % (rng(z[2], z[3] - 1), rng(z[0], z[1] - 1)))
    for fk in m.get("forks", ()):
        aft = fk["op"] == "FORK_AFTER"
        own = m["after"] if aft else m["before"]
        if not own:
            continue
        y0, y1 = m["span"]
        a, b = (y1, y1 + len(own) - 1) if aft else (y0 - len(own), y0 - 1)
        name = ("FA" if aft else "FB") if not fk["major"] else ("fa" if aft else "fb")
        toks.append(name + rng(a, b))
    if form:
        toks.append("#%d" % form)
    return ",".join(toks) if toks else "="


def spacing_regions(m, xs, ys, C):
    """the regions of the alignment that spell the same letters in another division into words (lakaila / laki la): proto drops them from ops"""
    regs = []
    cur = []

    def flush():
        if not cur:
            return
        xi = [c[0] for c in cur if c[0] >= 0]
        yi = [c[1] for c in cur if c[1] >= 0]
        if xi and yi and "".join(C.rev[xs[i]] for i in xi) == "".join(C.rev[ys[j]] for j in yi):
            regs.append((xi[0], xi[-1] + 1, yi[0], yi[-1] + 1))
        cur.clear()

    for c in m["cols"]:
        if c[2] == "M":
            flush()
        else:
            cur.append(c)
    flush()
    return regs


def family_lines(C, f, fid, parent):
    ms = sorted(f["members"], key=lambda m: (m["ayah"], m["span"]))
    forms = {}
    if f["kind"] == "NEAR":
        order = sorted(f["groups"].items(), key=lambda kv: (kv[0] != f["majority"], -kv[1], str(kv[0])))
        forms = {sig: g for g, (sig, _) in enumerate(order)}
    lines = ["F\t%d\t%s\t%d\t%d\t%d\t%s\t%s" % (fid, KIND_LETTER[f["kind"]], int(round(f["confusability"])), len(ms), 1 if proto.display_ok(f) else 0,
                                              parent if parent else "-", " ".join(C.rev[w] for w in f["cons"]))]
    cons = list(f["cons"])
    for m in ms:
        m["z"] = [r for r in spacing_regions(m, cons, C.ids[m["ayah"]], C)]
        ops = encode_ops(C, f, m, forms.get(m["sig"]) if forms else None)
        lines.append("M\t%d\t%s\t%d\t%d\t%s" % (fid, C.keys[m["ayah"]], m["span"][0], m["span"][1], ops))
    return lines


# -- The build --------------------------------------------------------------------------------------------------------------

def detect():
    """run the detector: (corpus, all families, variant rules, seconds)"""
    C, cand, pairs, fams, seconds = proto.run(verbose=False)
    return C, fams, rules_mod.build_rules(C), seconds


def refrain_groups(C, stored):
    """whole ayahs with the same words in >= REFRAIN_MIN places that no stored IDENTICAL family has already, as lists of ayah indices"""
    by_words = collections.defaultdict(list)
    for ai, w in enumerate(C.words):
        if len(w) >= REFRAIN_MIN_WORDS:
            by_words[tuple(w)].append(ai)
    have = {frozenset(m["ayah"] for m in f["members"]) for f in stored if f["kind"] == "IDENTICAL"}
    out = [g for g in by_words.values() if len(g) >= REFRAIN_MIN and frozenset(g) not in have]
    out.sort(key=lambda g: g[0])
    return out


def build_file(C, fams, rls):
    """the text of the file and the stored families (with their new ids)"""
    stored = [f for f in fams if STORE_HIDDEN or proto.display_ok(f)]
    new_id = {f["id"]: k + 1 for k, f in enumerate(stored)}
    lines = ["# Similar passages v2 (phrase families), computed by scripts/build_mutashabihat.py from quran-uthmani.tsv (Tanzil text). Do not edit by hand.",
             "# Format: see the header of the script and SimilarIndex.kt.", "V\t%d" % VERSION]
    for f in stored:
        parents = [p for p in f.get("extends", []) if p in new_id]
        parent = new_id[max(parents, key=lambda p: len(fams[p - 1]["members"]))] if parents else None
        lines += family_lines(C, f, new_id[f["id"]], parent)
    groups = refrain_groups(C, stored)
    fid = len(stored)
    for g in groups:
        fid += 1
        n = len(C.words[g[0]])
        lines.append("F\t%d\tR\t%d\t%d\t1\t-\t%s" % (fid, REFRAIN_CONF, len(g), " ".join(C.words[g[0]])))
        for ai in g:
            lines.append("M\t%d\t%s\t0\t%d\t=" % (fid, C.keys[ai], n))
    for r in rls:
        lines.append("G\t%d\t%s" % (r["id"], r["core_text"]))
        for k, v in enumerate(r["variants"]):
            lines.append("V\t%d\t%d\t%s\t%s" % (r["id"], 1 if k == 0 else 0, v["text"], ",".join(C.keys[a] for a in sorted(v["ayahs"]))))
    return "\n".join(lines) + "\n", stored, len(groups)


# -- Verification: decode what was written, the way Kotlin does ----------------------------------------------------------------

def parse_ranges(text):
    a, _, b = text.partition("-")
    return int(a), int(b or a)


def decode_member(ops, frm, to, n):
    """-> (matched {consensus x: member j}, own highlighted words, consensus positions touched by an op) as SimilarMember does"""
    cx, my, moved = set(), set(), []
    x0, x1 = 0, n - 1
    own = set()
    for tok in ([] if ops == "=" else ops.split(",")):
        if tok.startswith("#") or tok.startswith(("FA", "FB", "fa", "fb")):
            continue
        if tok[0] == "P":
            x0, x1 = parse_ranges(tok[1:])
            continue
        body, _, ref = tok[1:].partition("=")
        kind = tok[0]
        if kind == "O":
            cx.update(range(parse_ranges(ref)[0], parse_ranges(ref)[1] + 1))
            continue
        a, b = parse_ranges(body)
        my.update(range(a, b + 1))
        if kind in "LSMZ" and ref:
            ra, rb = parse_ranges(ref)
            cx.update(range(ra, rb + 1))
            if kind == "M":
                moved.append(((a, b), (ra, rb)))
        if kind in "LSAM":
            own.update(range(a, b + 1))
    xs = [x for x in range(x0, x1 + 1) if x not in cx]
    ys = [j for j in range(frm, to) if j not in my]
    matched = dict(zip(xs, ys)) if len(xs) == len(ys) else None
    for (a, b), (ra, rb) in moved:
        if matched is not None:
            for t in range(b - a + 1):
                matched[ra + t] = a + t
    return matched, own, cx


def verify(C, text):
    """every place decodes to a pairing of its words with the consensus in which the paired words are the same word; returns the problems"""
    problems = []
    fam = {}
    for line in text.splitlines():
        if not line or line[0] == "#":
            continue
        f = line.split("\t")
        if f[0] == "F":
            fam[int(f[1])] = f[7].split(" ")
        elif f[0] == "M":
            cons = fam[int(f[1])]
            ai = C.index_of[f[2]]
            frm, to = int(f[3]), int(f[4])
            if not (0 <= frm < to <= len(C.words[ai])):
                problems.append(("range", line))
                continue
            matched, own, cx = decode_member(f[5], frm, to, len(cons))
            if matched is None:
                problems.append(("count", line))
                continue
            for x, j in matched.items():
                if not (0 <= x < len(cons) and frm <= j < to) or cons[x] != C.words[ai][j]:
                    problems.append(("word", line))
                    break
    return problems


# -- Summary ----------------------------------------------------------------------------------------------------------------

def summary(C, fams, stored, refrains, rls, text, seconds):
    import eval as ev   # the reference sets live with the evaluation
    kinds = collections.Counter(f["kind"] for f in fams)
    shown = collections.Counter(f["kind"] for f in stored)
    ayahs = {m["ayah"] for f in stored for m in f["members"]}
    lines = [
        "families found: %d (NEAR %d, FORK %d, IDENTICAL %d), runtime of the detector %.1f s" % (len(fams), kinds["NEAR"], kinds["FORK"], kinds["IDENTICAL"], seconds),
        "display filter: <= %d members; NEAR any confusability; FORK >= %d; IDENTICAL >= %d" % (proto.DISPLAY_MAX, proto.DISPLAY_FORK_CONF, proto.DISPLAY_CONF),
        "families written: %d (NEAR %d, FORK %d, IDENTICAL %d) + %d refrains; ayahs in them: %d of %d" % (
            len(stored), shown["NEAR"], shown["FORK"], shown["IDENTICAL"], refrains, len(ayahs), len(C.words)),
        "members written: %d" % sum(1 for line in text.splitlines() if line.startswith("M\t")),
        "variant rules: %d (variants %d)" % (len(rls), sum(len(r["variants"]) for r in rls)),
        "reference sets found: %d of %d (all families, before the display filter); %d of %d in the written families" % (
            ev.ref_count(C, fams), len(ev.REFS), ev.ref_count(C, stored), len(ev.REFS)),
        "file size: %d bytes (%d lines)" % (len(text.encode("utf-8")), text.count("\n")),
    ]
    return "\n".join(lines)


def main():
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("--check", action="store_true", help="print the summary and compare with the committed file, write nothing (exit 1 if they differ)")
    parser.add_argument("--stdout", action="store_true", help="build and print the summary, write nothing")
    args = parser.parse_args()

    C, fams, rls, seconds = detect()
    text, stored, refrains = build_file(C, fams, rls)
    problems = verify(C, text)
    print(summary(C, fams, stored, refrains, rls, text, seconds))
    print("decoding check: %d places do not decode (%s)" % (len(problems), "ok" if not problems else problems[:3]))
    if problems:
        sys.exit("the written places do not decode back to the consensus")
    if args.check:
        current = open(OUTPUT, encoding="utf-8").read() if os.path.exists(OUTPUT) else None
        same = current == text
        print("committed file %s a fresh build" % ("equals" if same else "DIFFERS FROM"))
        sys.exit(0 if same else 1)
    if args.stdout:
        return
    with open(OUTPUT, "w", encoding="utf-8", newline="\n") as handle:
        handle.write(text)
    print("wrote", os.path.relpath(OUTPUT, ROOT))


if __name__ == "__main__":
    main()
