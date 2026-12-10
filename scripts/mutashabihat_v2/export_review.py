#!/usr/bin/env python3
"""Export the output of the similar-verse detector (families + variant rules) as one data.json for the review page.
  python3 export_review.py [out_dir]       default out_dir: the review_page folder in the session scratchpad
Sections: juz1, juz30, surah2 (every family of the scope in "inside" mode, with shown = display filter), sample (families the model labelled
in precision_labels.json, whole-Quran members), rules (variant rules that touch juz 1, juz 30 or surah 2, plus the model-labelled sample rules).
Every member carries the FULL ayah as Uthmani tokens with a mark per token: same / diff / moved / fork / "" (outside the shared span), plus gaps
(words the member lacks against the consensus) and a short list of op texts (Russian) for a tooltip. stdlib only."""
import collections, difflib, json, os, sys, unicodedata
import proto, rules
import eval as ev

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = "/private/tmp/claude-501/s/595498838090/scratchpad/review_page"
QURAN = proto.QURAN


# ---- tokens: Uthmani tokens <-> normalized word indices ---------------------------------------------------------------
def is_letter(ch):
    c = ord(ch)
    return 0x0621 <= c <= 0x063A or 0x0641 <= c <= 0x064A

def load_tokens():
    """per ayah (corpus order): (tokens, wordmap) - tokens = displayed Uthmani tokens (Bismillah dropped as the normalizer does),
    wordmap[j] = token index of normalized word j. Verified independently of the normalizer: the tokens with a letter must be exactly the words."""
    surahs = {}; ays = []
    with open(QURAN, encoding="utf-8") as h:
        for line in h:
            f = line.rstrip("\n").split("\t")
            if f[0] == "S":
                name = f[2]
                if name.startswith("سُورَةُ "): name = name[len("سُورَةُ "):]
                surahs[int(f[1])] = dict(ar=name, tr=f[3], en=f[4])
            elif f[0] == "A":
                ays.append((int(f[2]), int(f[3]), f[-1]))
    return surahs, ays

def build_maps(C, ays):
    toks, maps, problems = [], [], []
    nolet = 0
    for ai, (s, a, text) in enumerate(ays):
        t = text.split()
        if a == 1 and 2 <= s <= 114 and s != 9 and len(t) > 4 and proto.normalize_word(t[0]) == "بسم": t = t[4:]
        letter_idx = [i for i, x in enumerate(t) if any(is_letter(c) for c in x)]
        nolet += len(t) - len(letter_idx)
        words = C.words[ai]
        if len(letter_idx) != len(words) or any(proto.normalize_word(t[i]) != words[k] for k, i in enumerate(letter_idx)):
            problems.append((C.keys[ai], len(letter_idx), len(words)))
        toks.append(t); maps.append(letter_idx)
    return toks, maps, problems, nolet


# ---- helpers ----------------------------------------------------------------------------------------------------------
def main():
    out_dir = sys.argv[1] if len(sys.argv) > 1 else OUT
    os.makedirs(out_dir, exist_ok=True)
    C, cand, pairs, fams, rt = proto.run(verbose=False)
    surahs, ays = load_tokens()
    assert len(ays) == len(C.ayahs) == 6236
    toks, maps, problems, nolet = build_maps(C, ays)
    print("map check: %d ayahs, %d mismatches, %d tokens without letters (kept as unmarked tokens)" % (len(ays), len(problems), nolet))
    assert not problems, problems[:10]

    uth = collections.defaultdict(collections.Counter)      # word id -> Uthmani spellings
    for ai, ids in enumerate(C.ids):
        for k, w in enumerate(ids): uth[w][toks[ai][maps[ai][k]]] += 1
    uth_of = lambda w: uth[w].most_common(1)[0][0]
    uw = lambda ws: " ".join(uth_of(w) for w in ws)

    def member_tokens(ai, marks_by_word, gaps_by_word):
        """tokens [{t,m}] over the full ayah; marks_by_word: word index -> mark; gaps_by_word: [(word index, words)]"""
        mp = maps[ai]; marks = [""] * len(toks[ai])
        for j, mk in marks_by_word.items():
            if 0 <= j < len(mp): marks[mp[j]] = mk
        tl = [{"t": t, "m": m} if m else {"t": t} for t, m in zip(toks[ai], marks)]
        gaps = []
        for j, words in gaps_by_word:
            at = mp[j] if j < len(mp) else len(toks[ai])
            gaps.append({"at": at, "words": words})
        return tl, gaps

    def name_of(ai):
        s = C.ayahs[ai][0]
        return surahs[s]

    def omit_pos(m, xlo):
        last = None
        for i, j, k in m["cols"]:
            if i == xlo and k == "X": return (last + 1) if last is not None else m["span"][0]
            if j >= 0: last = j
        return m["span"][1]

    def member_record(f, m):
        ai = m["ayah"]; ids = C.ids[ai]; y0, y1 = m["span"]; cons = f["cons"]
        marks = {j: "same" for j in range(y0, y1)}
        ops_txt = []; gaps = []
        moved = {q + t for p, q, n in m["orders"] for t in range(n)}
        for kind, xlo, xhi, ylo, yhi in m["ops"]:
            mw = uw(ids[ylo:yhi]) if ylo >= 0 else ""
            xw = uw(cons[xlo:xhi]) if xlo >= 0 else ""
            if kind == "ORDER":
                ops_txt.append("перестановка: %s" % (uw(ids[ylo:yhi]) if ylo >= 0 else xw)); continue
            if kind == "OMIT":
                gaps.append((omit_pos(m, xlo), xw)); ops_txt.append("пропущено: %s" % xw); continue
            for j in range(ylo, yhi):
                if j not in moved: marks[j] = "diff"
            if kind == "ADD": ops_txt.append("добавлено: %s" % mw)
            elif kind == "LETTER": ops_txt.append("буква: %s вместо %s" % (mw, xw))
            else: ops_txt.append("замена: %s вместо %s" % (mw, xw))
        for j in moved: marks[j] = "moved"
        forks = []
        for fk in m.get("forks", ()):
            if fk["major"]: continue
            aft = fk["op"] == "FORK_AFTER"
            own = m["after"] if aft else m["before"]
            rng = range(y1, y1 + len(own)) if aft else range(y0 - len(own), y0)
            for j in rng: marks[j] = "fork"
            ref = fk["ref"] if aft else tuple(reversed(fk["ref"]))
            own_t = uw(own) if own else "конец аята" if aft else "начало аята"
            if not own and fk["ctx"] is not None: own_t += " (дальше: %s)" % uw([fk["ctx"]])
            ref_t = uw(ref) if ref else "конец аята" if aft else "начало аята"
            ops_txt.append("%s: %s, у других: %s" % ("после фразы" if aft else "перед фразой", own_t, ref_t))
            forks.append(fk["op"])
        tl, gp = member_tokens(ai, marks, gaps)
        s, a = C.ayahs[ai][0], C.ayahs[ai][1]
        n = len(cons)
        rec = dict(key="%d:%d" % (s, a), surah=name_of(ai)["ar"], tr=name_of(ai)["tr"], tokens=tl, gaps=gp, ops=ops_txt,
                   major=(m["sig"] == f["majority"]))
        if m["ref_span"] != (0, n): rec["part"] = [m["ref_span"][0], m["ref_span"][1], n]
        return rec

    def cons_text(f):
        return uw(f["cons"])

    def family_record(f, members, label=None):
        ms = sorted(members, key=lambda m: (m["ayah"], m["span"]))
        rec = dict(id=f["id"], kind=f["kind"], conf=f["confusability"], size=len(f["members"]), inside=len(ms),
                   extends=f.get("extends", []), extended_by=f.get("extended_by", []), shown=ev.display_ok(f),
                   cons=cons_text(f), cons_n=len(f["cons"]), major_n=f["majority_n"],
                   members=[member_record(f, m) for m in ms])
        if f["kind"] == "NEAR":
            rec["major_text"] = "обычная форма у %d из %d мест" % (f["majority_n"], len(f["members"]))
        if label: rec["model"] = label
        return rec

    sections = {}
    scopes = [("juz1", proto.juz_ayahs(C, 1), "Джуз 1"), ("juz30", proto.juz_ayahs(C, 30), "Джуз 30"), ("surah2", proto.surah_ayahs(C, 2), "Сура 2, аль-Бакара")]
    for name, ay, title in scopes:
        res = proto.families_in(fams, ay, "inside")
        res.sort(key=lambda t: (-t[0]["confusability"], t[0]["id"]))
        sections[name] = dict(title=title, items=[family_record(f, ms) for f, ms in res])
        print(name, "families:", len(res), "shown:", sum(1 for r in sections[name]["items"] if r["shown"]))

    labels = json.load(open(os.path.join(HERE, "precision_labels.json"), encoding="utf-8"))
    smp = []
    for f in fams:
        lab = labels.get(ev.fam_key(C, f))
        if lab: smp.append((f, lab))
    smp.sort(key=lambda t: (-t[0]["confusability"], t[0]["id"]))
    sections["sample"] = dict(title="Случайная выборка модели", items=[family_record(f, f["members"], lab) for f, lab in smp])
    print("sample families:", len(smp), "of", sum(1 for k in labels if not k.startswith("RULE|")), "non-rule labels")

    # ---- rules ----
    scope_sets = {n: set(a) for n, a, _ in scopes}
    rls = rules.build_rules(C)
    rkey = lambda r: "RULE|%s|%d" % (r["core_text"], r["n"])
    rrecs = []
    for r in rls:
        touch = [n for n, s in scope_sets.items() if r["ayahs"] & s]
        lab = labels.get(rkey(r))
        if not touch and not lab: continue
        vtext = {}
        for v in r["variants"]:
            for ai in v["ayahs"]: vtext[ai] = v
        v0 = r["variants"][0]; a0 = v0["ayahs"][0]
        maj = [C.rev[w] for w in C.ids[a0][r["places"][a0][0]:r["places"][a0][1]]]       # words of the majority form
        places = []
        for ai, (s, e) in sorted(r["places"].items()):
            if touch and not (ai in scope_sets["juz1"] or ai in scope_sets["juz30"] or ai in scope_sets["surah2"]): continue
            v = vtext[ai]; ids = C.ids[ai]
            marks = {j: "same" for j in range(s, e)}; gaps = []
            if r["axis"] == "form":
                own = [C.rev[w] for w in ids[s:e]]
                if v is not v0:
                    sm = difflib.SequenceMatcher(None, maj, own, autojunk=False)
                    for tag, i1, i2, j1, j2 in sm.get_opcodes():
                        if tag != "equal":
                            for j in range(j1, j2): marks[s + j] = "diff"
                            if j2 == j1 and tag == "delete": gaps.append((s + j1, uw_str(maj[i1:i2], C, uth_of)))
            else:
                has = "[no " not in v["text"]
                k = (e if r["axis"] == "after" else s - 1)
                if v is v0: pass        # the usual form carries no highlight; only exceptions do
                elif has and 0 <= k < len(ids): marks[k] = "diff"
                elif not has: gaps.append((e if r["axis"] == "after" else s, uw_str([r["word"]], C, uth_of)))
            tl, gp = member_tokens(ai, marks, gaps)
            s0, a0 = C.ayahs[ai][0], C.ayahs[ai][1]
            places.append(dict(key="%d:%d" % (s0, a0), surah=name_of(ai)["ar"], tr=name_of(ai)["tr"], tokens=tl, gaps=gp,
                               variant=r["variants"].index(v)))
        rrecs.append(dict(id=r["id"], kind="RULE", n=r["n"], axis=r["axis"], word=r["word"], core=uw_str(r["core_text"].split(), C, uth_of), core_norm=r["core_text"],
                          majority=r["variants"][0]["count"], exceptions=r["minority"], touch=touch,
                          variants=[dict(form=v["text"], count=v["count"], ayahs=[C.keys[a] for a in v["ayahs"]]) for v in r["variants"]],
                          places=places, **({"model": lab} if lab else {})))
    rrecs.sort(key=lambda r: (not r["touch"], -r["n"], r["id"]))
    sections["rules"] = dict(title="Правила", items=rrecs)
    print("rules:", len(rrecs), "touching:", sum(1 for r in rrecs if r["touch"]), "model-labelled:", sum(1 for r in rrecs if "model" in r))

    data = dict(generated=__import__("time").strftime("%Y-%m-%d"), sections=sections,
                map_check=dict(ayahs=len(ays), mismatches=len(problems), tokens_without_letters=nolet))
    path = os.path.join(out_dir, "data.json")
    with open(path, "w", encoding="utf-8") as h: json.dump(data, h, ensure_ascii=False, separators=(",", ":"))
    print("wrote", path, "%.2f MB" % (os.path.getsize(path) / 1e6))

def uw_str(norm_words, C, uth_of):
    """Uthmani spelling of normalized words (looked up through the vocabulary); unknown words stay normalized"""
    return " ".join(uth_of(C.vocab[w]) if w in C.vocab else w for w in norm_words)

if __name__ == "__main__": main()
