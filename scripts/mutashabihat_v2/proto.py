#!/usr/bin/env python3
"""Prototype: phrase-level families of verbally similar Quran passages (mutashabihat lafziyya). stdlib only."""
import collections, itertools, os, pickle, sys, time

REPO = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
QURAN = REPO + "/composeApp/src/commonMain/composeResources/files/quran/quran-uthmani.tsv"
CACHE = os.path.join(os.path.dirname(os.path.abspath(__file__)), "families.pkl")

# ---- parameters ------------------------------------------------------------------------------------------------
P = dict(
    SEED_DF=40,            # anchors with df > this do not seed
    BI_MIN_LETTERS=7, BI_MAX_DF=6,
    MATCH=3, SOFT=1, MISM=-2, GAP=-2,
    KEEP_EXACT=4, KEEP_EXACT_LOW=3, KEEP_IDENT_LOW=0.6, KEEP_COVER_LOW=0.0,
    FORMULA_DF={2: 6, 3: 6, 4: 10, 5: 12},   # phrase df limit by run length; >= 6 words: FORMULA_DF_LONG
    FORMULA_DF_LONG=40,
    MERGE_MIN_RATIO=0.35, MERGE_MIN_WORDS=7,
    COVER_FRAC=0.3, MAX_CANDS=20, MIN_LETTERS=10, MIN_LETTERS_LOW=10, MIN_LETTERS_NEAR=10, NEAR_IDENT=0.75, FIT_MIN=0.6,
    FORMULA_MIN_EXACT=5, FORMULA_MAX_OPS=2, FORMULA_MIN_IDENT=0.8,
    OVERLAP=0.5, BIG=25, SPLIT_MIN_IDENT=0.7, SPLIT_LEVELS=((0.8, 5), (0.85, 7), (0.9, 9), (0.95, 12), (1.0, 16), (1.0, 24)),
    MEMBER_MIN_EXACT=3,     # a place must share at least this many exact words with the consensus (or all of it when it is shorter)
    DIFF_RATE=(0.25, 0.42, 0.58),   # ops per consensus word at which the difference factor drops to 0.85 / 0.6 / 0.4
    ORDER_SLACK=3, SOFT_PREP=True, TWO_MAX_DF=3, TWO_MIN_LETTERS=8, CONTENT_DF=200, CONTENT_FULL=24, EXT_RATIO=0.6, DOM_COVER=0.8,
)

# ---- normalization (copied from scripts/build_mutashabihat.py) ---------------------------------------------------
ALEF_LIKE = {"آ", "أ", "إ", "ٱ"}
YEH_LIKE = {"ى", "ٮ"}
HAMZA_CARRIERS = {"ؤ", "ئ"}
DAGGER = "\u0670"
SMALL_WAW_YEH = {"\u06E5", "\u06E6"}

def normalize_word(word):
    """Comparison form of an Uthmani word: marks dropped, hamza/alef/ya/ta marbuta folded. A small waw/yeh inside a word becomes و/ي (see below). A dagger alef (U+0670) is the Uthmani way to write a
    long alef without the letter, so it becomes a real alef (6:135 عامل == 39:39 عَٰمِل, ابراهيم), EXCEPT the dagger on a final alef maqsura
    (عَلَىٰ == عَلَى, ٱلْهُدَىٰ == ٱلْهُدَى), which is not a letter. Keeping the alef also separates عامل/عمل, ملك/مالك, خلق/خالق."""
    out = []
    n = len(word)
    for idx, c in enumerate(word):
        if c in ALEF_LIKE: c = "ا"
        elif c in YEH_LIKE: c = "ي"
        elif c == "ة": c = "ه"
        elif c in HAMZA_CARRIERS: c = "ء"
        elif c == DAGGER:
            tail_letters = any(0x0621 <= ord(d) <= 0x064A and ord(d) != 0x0640 for d in word[idx + 1:])
            if out and out[-1] == "ي" and not tail_letters: continue
            c = "ا"
        elif c in SMALL_WAW_YEH:
            # small waw / small yeh INSIDE a word stand for a letter that other places spell in full (ابراهيم / إِبْرَٰهِۦمَ, النبيين / ٱلنَّبِيِّۦنَ);
            # at the end of a word (لَهُۥ, بِهِۦ) they only mark a long vowel and are dropped
            if any(0x0621 <= ord(d) <= 0x064A and ord(d) != 0x0640 for d in word[idx + 1:]): c = "و" if c == "\u06E5" else "ي"
        code = ord(c)
        if 0x0621 <= code <= 0x063A or 0x0641 <= code <= 0x064A:
            out.append(c)
    return "".join(out)

def split_words(surah, ayah, text):
    tokens = text.split()
    if ayah == 1 and 2 <= surah <= 114 and surah != 9 and len(tokens) > 4 and normalize_word(tokens[0]) == "بسم":
        tokens = tokens[4:]
    words = [normalize_word(t) for t in tokens]
    return [w for w in words if w]

def load_quran():
    ayahs = []
    with open(QURAN, encoding="utf-8") as h:
        for line in h:
            if not line.startswith("A\t"): continue
            f = line.rstrip("\n").split("\t")
            s, a, text = int(f[2]), int(f[3]), f[-1]
            ayahs.append((s, a, split_words(s, a, text), text))
    assert len(ayahs) == 6236
    return ayahs

JUZ_STARTS = [(1,1),(2,142),(2,253),(3,93),(4,24),(4,148),(5,82),(6,111),(7,88),(8,41),(9,93),(11,6),(12,53),(15,1),(17,1),(18,75),(21,1),(23,1),(25,21),(27,56),(29,46),(33,31),(36,28),(39,32),(41,47),(46,1),(51,31),(58,1),(67,1),(78,1)]

def soft_key(w):
    """Soft key: the word without a leading conjunction (و/ف), preposition (ب/ل, if P["SOFT_PREP"]) and article ال. No internal letter is touched."""
    if len(w) >= 3 and w[0] in "وف": w = w[1:]
    if P["SOFT_PREP"] and len(w) >= 4 and w[0] in "بل": w = w[1:]
    if len(w) >= 4 and w.startswith("ال"): w = w[2:]
    return w

# ---- corpus ----------------------------------------------------------------------------------------------------
class Corpus:
    def __init__(self):
        self.ayahs = load_quran()
        self.keys = ["%d:%d" % (s, a) for s, a, _, _ in self.ayahs]
        self.index_of = {k: i for i, k in enumerate(self.keys)}
        self.vocab, self.soft_vocab = {}, {}
        self.words, self.ids, self.soft = [], [], []
        self.rev = {}
        for s, a, w, _ in self.ayahs:
            self.words.append(w)
            ids = []
            for x in w:
                if x not in self.vocab:
                    self.vocab[x] = len(self.vocab); self.rev[self.vocab[x]] = x
                ids.append(self.vocab[x])
            self.ids.append(ids)
            sf = []
            for x in w:
                k = soft_key(x)
                if k not in self.soft_vocab: self.soft_vocab[k] = len(self.soft_vocab)
                sf.append(self.soft_vocab[k])
            self.soft.append(sf)
        self.letters = {i: len(x) for x, i in self.vocab.items()}
        _REV.clear(); _REV.update(self.rev)
        self.idx2 = collections.defaultdict(list)
        self.idx3 = collections.defaultdict(list)
        for ai, ids in enumerate(self.ids):
            s2, s3 = set(), set()
            for k in range(len(ids) - 1): s2.add((ids[k], ids[k + 1]))
            for k in range(len(ids) - 2): s3.add((ids[k], ids[k + 1], ids[k + 2]))
            for g in s2: self.idx2[g].append(ai)
            for g in s3: self.idx3[g].append(ai)
        self._df = {}
        wdf = collections.Counter()
        for ids in self.ids:
            for w in set(ids): wdf[w] += 1
        self.wdf = wdf

    def rev_soft(self, sid):
        if not hasattr(self, "_srev"): self._srev = {i: w for w, i in self.soft_vocab.items()}
        return self._srev[sid]

    def phrase_df(self, run):
        run = tuple(run)
        if run in self._df: return self._df[run]
        n = len(run)
        if n == 1:
            r = 99999
        else:
            cands = min((self.idx2[run[k:k + 2]] for k in range(n - 1)), key=len)
            r = 0
            for ai in cands:
                ids = self.ids[ai]
                for k in range(len(ids) - n + 1):
                    if tuple(ids[k:k + n]) == run: r += 1; break
        self._df[run] = r
        return r

# ---- alignment ---------------------------------------------------------------------------------------------------
def sw(a, asf, b, bsf):
    n, m = len(a), len(b)
    MATCH, SOFT, MISM, GAP = P["MATCH"], P["SOFT"], P["MISM"], P["GAP"]
    H = [[0] * (m + 1) for _ in range(n + 1)]
    T = [[0] * (m + 1) for _ in range(n + 1)]
    best = 0; bi = bj = 0
    for i in range(1, n + 1):
        wa = a[i - 1]; sa = asf[i - 1]; Hi = H[i]; Hp = H[i - 1]; Ti = T[i]
        for j in range(1, m + 1):
            if wa == b[j - 1]: d = Hp[j - 1] + MATCH
            elif sa == bsf[j - 1]: d = Hp[j - 1] + SOFT
            else: d = Hp[j - 1] + MISM
            u = Hp[j] + GAP; l = Hi[j - 1] + GAP
            if d >= u and d >= l: v = d; t = 1
            elif u >= l: v = u; t = 2
            else: v = l; t = 3
            if v <= 0: v = 0; t = 0
            Hi[j] = v; Ti[j] = t
            if v > best: best = v; bi = i; bj = j
    if best == 0: return None
    cols = []  # (i or -1, j or -1)
    i, j = bi, bj
    while i > 0 and j > 0 and T[i][j]:
        t = T[i][j]
        if t == 1: cols.append((i - 1, j - 1)); i -= 1; j -= 1
        elif t == 2: cols.append((i - 1, -1)); i -= 1
        else: cols.append((-1, j - 1)); j -= 1
    cols.reverse()
    return best, cols

class Aln:
    """Alignment of word lists X (reference) and Y (member). cols: (i|-1, j|-1, kind) kind in M,L,S,X(only in X = OMIT),Y(only in Y = ADD)."""
    __slots__ = ("cols", "x0", "x1", "y0", "y1", "exact", "orders", "ops", "swaps", "swap_pairs", "spacing")

def align(xi, xs, yi, ys, rev=None):
    r = sw(xi, xs, yi, ys)
    if r is None: return None
    _, raw = r
    A = Aln(); cols = []
    for i, j in raw:
        if i >= 0 and j >= 0:
            kind = "M" if xi[i] == yi[j] else ("L" if xs[i] == ys[j] else "S")
        elif i >= 0: kind = "X"
        else: kind = "Y"
        cols.append((i, j, kind))
    # trim leading/trailing non-exact columns (a local alignment ends on a match, but be safe)
    while cols and cols[0][2] != "M": cols.pop(0)
    while cols and cols[-1][2] != "M": cols.pop()
    if not cols: return None
    A.cols = cols
    xs_ = [c[0] for c in cols if c[0] >= 0]; ys_ = [c[1] for c in cols if c[1] >= 0]
    A.x0, A.x1, A.y0, A.y1 = xs_[0], xs_[-1] + 1, ys_[0], ys_[-1] + 1
    A.exact = sum(1 for c in cols if c[2] == "M")
    A.orders = []; A.swaps = 0; A.swap_pairs = []; A.spacing = 0
    find_swaps(A, xi, yi)
    find_order(A, xi, yi, rev)
    if A.orders:
        ox = {p + t for p, q, n in A.orders for t in range(n)}; oy = {q + t for p, q, n in A.orders for t in range(n)}
        nc = []
        for i, j, k in A.cols:
            i2 = -1 if i in ox else i; j2 = -1 if j in oy else j
            if i2 < 0 and j2 < 0: continue
            kind = k if (i2 == i and j2 == j) else ("X" if i2 >= 0 else "Y")
            nc.append((i2, j2, kind))
        A.cols = nc
    A.ops = make_ops(A, xi, yi)
    return A

def find_order(A, xi, yi, rev):
    """Blocks of 1-3 words that are unaligned in both ayahs but identical (a word-order swap), near the aligned window."""
    slack = P["ORDER_SLACK"]
    usedx = {c[0] for c in A.cols if c[0] >= 0 and c[2] in "ML"}
    usedy = {c[1] for c in A.cols if c[1] >= 0 and c[2] in "ML"}
    lo_x, hi_x = A.x0 - slack, A.x1 + slack
    lo_y, hi_y = A.y0 - slack, A.y1 + slack
    letters = lambda blk: sum(len(rev[w]) for w in blk) if rev else 99
    for n in (3, 2, 1):
        changed = True
        while changed:
            changed = False
            for p in range(max(lo_x, 0), min(hi_x, len(xi)) - n + 1):
                if any((p + t) in usedx for t in range(n)): continue
                blk = xi[p:p + n]
                if n == 1 and (letters(blk) < 5 or not (A.x0 <= p < A.x1)): continue
                if n > 1 and letters(blk) < 6: continue
                for q in range(max(lo_y, 0), min(hi_y, len(yi)) - n + 1):
                    if yi[q:q + n] == blk and not any((q + t) in usedy for t in range(n)):
                        if n == 1 and not (A.y0 <= q < A.y1): continue
                        A.orders.append((p, q, n))
                        usedx.update(range(p, p + n)); usedy.update(range(q, q + n))
                        changed = True
                        break
                if changed: break
    if A.orders:
        A.exact += sum(n for _, _, n in A.orders)
        for p, q, n in A.orders:
            A.x0 = min(A.x0, p); A.x1 = max(A.x1, p + n); A.y0 = min(A.y0, q); A.y1 = max(A.y1, q + n)

def find_swaps(A, xi, yi):
    """Two crossing substitutions (A..B in one ayah, B..A in the other, e.g. 2:48 شفاعة..عدل / 2:123 عدل..شفاعة) are one word-order change.
    Candidates: identical words that are unaligned on both sides (substituted / omitted / added) and not yet part of an ORDER block;
    two candidates whose positions cross (i1 < i2 but j1 > j2) are both accepted, even if the words are short."""
    used_x = {p + t for p, q, n in A.orders for t in range(n)}; used_y = {q + t for p, q, n in A.orders for t in range(n)}
    ux = [i for i, j, k in A.cols if i >= 0 and k in "SX" and i not in used_x]
    uy = [j for i, j, k in A.cols if j >= 0 and k in "SY" and j not in used_y]
    cand = [(i, j) for i in ux for j in uy if xi[i] == yi[j]]
    done_i, done_j = set(), set()
    for a in range(len(cand)):
        for b in range(a + 1, len(cand)):
            (i1, j1), (i2, j2) = cand[a], cand[b]
            if i1 in done_i or i2 in done_i or j1 in done_j or j2 in done_j or xi[i1] == xi[i2] or i1 == i2 or j1 == j2: continue
            if (i1 - i2) * (j1 - j2) < 0:
                A.orders.append((i1, j1, 1)); A.orders.append((i2, j2, 1)); A.swap_pairs.append(((i1, j1), (i2, j2))); done_i.update((i1, i2)); done_j.update((j1, j2)); A.swaps += 1
                A.exact += 2
    # a word that is only omitted on one side and only added on the other (28:20 / 36:20: رجل) is a moved word, not an omission plus an addition
    used_x = {p + t for p, q, n in A.orders for t in range(n)}; used_y = {q + t for p, q, n in A.orders for t in range(n)}
    onlyx = [i for i, j, k in A.cols if k == "X" and i not in used_x]; onlyy = [j for i, j, k in A.cols if k == "Y" and j not in used_y]
    for i in onlyx:
        for j in onlyy:
            if xi[i] == yi[j] and j not in used_y and len(_REV[xi[i]]) >= 3:
                A.orders.append((i, j, 1)); used_y.add(j); A.exact += 1; break

def same_letters(xi, yi, xs, ys):
    """the words xi[xs] and yi[ys] spell the same letters (only the division into words differs)"""
    return "".join(_REV[xi[i]] for i in xs) == "".join(_REV[yi[j]] for j in ys)

_REV = {}

def make_ops(A, xi, yi):
    """Diff regions: (kind, x_lo, x_hi, y_lo, y_hi). kind LETTER/SUBST/ADD (member has extra)/OMIT (member lacks)/ORDER."""
    ops = []; cur = []
    def flush():
        if not cur: return
        kinds = {c[2] for c in cur}
        xs_ = [c[0] for c in cur if c[0] >= 0]; ys_ = [c[1] for c in cur if c[1] >= 0]
        if xs_ and ys_ and same_letters(xi, yi, xs_, ys_):
            A.spacing += 1; cur.clear(); return      # لكيلا / لكي لا, فيما / في ما: one word written as two: not a difference
        if kinds == {"L"}: k = "LETTER"
        elif kinds == {"Y"}: k = "ADD"
        elif kinds == {"X"}: k = "OMIT"
        else: k = "SUBST"
        ops.append((k, xs_[0] if xs_ else -1, xs_[-1] + 1 if xs_ else -1, ys_[0] if ys_ else -1, ys_[-1] + 1 if ys_ else -1))
        cur.clear()
    for c in A.cols:
        if c[2] == "M": flush()
        else: cur.append(c)
    flush()
    sw_blocks = {(a_[0], a_[1], 1) for pr in A.swap_pairs for a_ in pr}
    for p, q, n in A.orders:
        if (p, q, n) not in sw_blocks: ops.append(("ORDER", p, p + n, q, q + n))
    for (i1, j1), (i2, j2) in A.swap_pairs:
        ops.append(("ORDER", min(i1, i2), max(i1, i2) + 1, min(j1, j2), max(j1, j2) + 1))   # one op for a swap of two words
    return ops

# ---- pairs -------------------------------------------------------------------------------------------------------
def candidate_pairs(C):
    pairs = set()
    for g, lst in C.idx3.items():
        if 2 <= len(lst) <= P["SEED_DF"]:
            for x, y in itertools.combinations(lst, 2): pairs.add((x, y))
    for (w1, w2), lst in C.idx2.items():
        if 2 <= len(lst) <= P["BI_MAX_DF"] and C.letters[w1] + C.letters[w2] >= P["BI_MIN_LETTERS"]:
            for x, y in itertools.combinations(lst, 2): pairs.add((x, y))
    return pairs

def exact_runs(A, xi):
    runs = []; cur = []; last = None
    for i, j, k in A.cols:
        if k == "M":
            if cur and last == (i - 1, j - 1): cur.append(i)
            else:
                if cur: runs.append(cur)
                cur = [i]
            last = (i, j)
        else:
            if cur: runs.append(cur); cur = []
            last = None
    if cur: runs.append(cur)
    return [tuple(xi[i] for i in r) for r in runs]

def df_limit(n):
    return P["FORMULA_DF"].get(n, P["FORMULA_DF_LONG"]) if n < 6 else P["FORMULA_DF_LONG"]

def pair_span(C, a, b, why=None):
    """Best local alignment of two ayahs, kept if it is a real shared phrase. why (a list) receives the reason when it is not kept."""
    def no(reason, info=None):
        if why is not None: why.append((reason, info))
        return None
    A = align(C.ids[a], C.soft[a], C.ids[b], C.soft[b], C.rev)
    if A is None: return no("no_alignment")
    la, lb = len(C.ids[a]), len(C.ids[b])
    lenA, lenB = A.x1 - A.x0, A.y1 - A.y0
    ident = A.exact / max(1, min(lenA, lenB))
    shorter_is_a = la <= lb
    cover = (lenA / la) if shorter_is_a else (lenB / lb)
    ok = A.exact >= P["KEEP_EXACT"] or (A.exact >= P["KEEP_EXACT_LOW"] and ident >= P["KEEP_IDENT_LOW"] and cover >= P["KEEP_COVER_LOW"])
    two = False
    if not ok and P["TWO_MAX_DF"] and A.exact == 2:
        # two words only: kept when the pair is rare in the whole Quran (a specific bigram, not a stock one)
        for run in exact_runs(A, C.ids[a]):
            if len(run) == 2 and sum(C.letters[w] for w in run) >= P["TWO_MIN_LETTERS"] and C.phrase_df(run) <= P["TWO_MAX_DF"]: ok = True; two = True
    if not ok: return no("too_short", (A.exact, round(ident, 2), round(cover, 2)))
    exact_letters = sum(C.letters[C.ids[a][i]] for i, j, k in A.cols if k == "M") + sum(C.letters[w] for p, q, n in A.orders for w in C.ids[a][p:p + n])
    near = 1 <= len(A.ops) <= 2 and ident >= P["NEAR_IDENT"]   # a short phrase WITH a small variation is what a hafiz needs; plain short repeats are weaker
    need = P["MIN_LETTERS_NEAR"] if near else (P["MIN_LETTERS"] if A.exact >= P["KEEP_EXACT"] else P["MIN_LETTERS_LOW"])
    if two: need = P["TWO_MIN_LETTERS"]
    if exact_letters < need: return no("letters", (exact_letters, need, A.exact))
    # formula check
    nonformula = False
    for run in exact_runs(A, C.ids[a]):
        if len(run) >= 3 or (len(run) == 2 and sum(C.letters[w] for w in run) >= 7):
            if C.phrase_df(run) <= df_limit(len(run)): nonformula = True; break
    if A.orders and not nonformula:
        # moved blocks count as a phrase too
        for p, q, n in A.orders:
            blk = tuple(C.ids[a][p:p + n])
            if n >= 2 and C.phrase_df(blk) <= df_limit(n): nonformula = True
    if not nonformula:
        if not (A.ops and A.exact >= P["FORMULA_MIN_EXACT"] and len(A.ops) <= P["FORMULA_MAX_OPS"] and ident >= P["FORMULA_MIN_IDENT"]):
            return no("formula", max((C.phrase_df(r) for r in exact_runs(A, C.ids[a]) if len(r) >= 2), default=0))
    return dict(a=a, b=b, sa=(A.x0, A.x1), sb=(A.y0, A.y1), exact=A.exact, ident=ident, ops=A.ops, nonformula=nonformula, swaps=A.swaps)

# ---- families --------------------------------------------------------------------------------------------------
class DSU:
    def __init__(self, n): self.p = list(range(n))
    def find(self, x):
        while self.p[x] != x: self.p[x] = self.p[self.p[x]]; x = self.p[x]
        return x
    def union(self, a, b):
        a, b = self.find(a), self.find(b)
        if a != b: self.p[b] = a

def overlap_ok(s, t):
    o = min(s[1], t[1]) - max(s[0], t[0])
    small = min(s[1] - s[0], t[1] - t[0]); large = max(s[1] - s[0], t[1] - t[0])
    return o > 0 and o >= P["OVERLAP"] * small and (small >= P["MERGE_MIN_RATIO"] * large or small >= P["MERGE_MIN_WORDS"])

def build_families(C, pairs):
    # span records
    recs = []  # (ayah, (s,e))
    edges = []  # (rec_a, rec_b, ident)
    for pr in pairs:
        ra = len(recs); recs.append((pr["a"], pr["sa"])); rb = len(recs); recs.append((pr["b"], pr["sb"]))
        edges.append((ra, rb, pr["ident"], pr["exact"]))
    dsu = DSU(len(recs)); by_ayah = collections.defaultdict(list)
    for r, (ai, sp) in enumerate(recs): by_ayah[ai].append(r)
    for ai, lst in by_ayah.items():
        lst.sort(key=lambda r: recs[r][1])
        for x in range(len(lst)):
            for y in range(x + 1, len(lst)):
                if recs[lst[y]][1][0] >= recs[lst[x]][1][1]: break
                if overlap_ok(recs[lst[x]][1], recs[lst[y]][1]): dsu.union(lst[x], lst[y])
    node_span = {}; node_ayah = {}
    for r, (ai, sp) in enumerate(recs):
        n = dsu.find(r)
        node_ayah[n] = ai
        s = node_span.get(n); node_span[n] = sp if s is None else (min(s[0], sp[0]), max(s[1], sp[1]))
    nedges = [(dsu.find(ra), dsu.find(rb), idn, ex) for ra, rb, idn, ex in edges]
    # components
    def components(nodes, es):
        d = DSU(max(nodes) + 1 if nodes else 1)
        for a, b, _, _ in es: d.union(a, b)
        comp = collections.defaultdict(set)
        for n in nodes: comp[d.find(n)].add(n)
        return [c for c in comp.values()]
    allnodes = set(node_span)
    in_edge = {n for a, b, _, _ in nedges for n in (a, b)}
    comps = [c for c in components(in_edge, nedges) if len(c) >= 2]
    final = []
    def split(c, es, ti):
        """Big component: greedy capped clustering, strongest edges (long and close) first, a union is refused above BIG members."""
        if len(c) <= P["BIG"]:
            final.append((c, False)); return
        order = sorted(es, key=lambda e: (-(e[2] * min(e[3], 30)), e[0], e[1]))
        par = {n: n for n in c}; size = {n: 1 for n in c}
        def f(x):
            while par[x] != x: par[x] = par[par[x]]; x = par[x]
            return x
        for a_, b_, idn, ex in order:
            if idn < P["SPLIT_MIN_IDENT"]: continue
            ra, rb = f(a_), f(b_)
            if ra == rb or size[ra] + size[rb] > P["BIG"]: continue
            par[rb] = ra; size[ra] += size[rb]
        cl = collections.defaultdict(set)
        for n in c: cl[f(n)].add(n)
        for cc in cl.values():
            if len(cc) >= 2: final.append((cc, True))
    cedges = collections.defaultdict(list)
    cid = {}
    for k, c in enumerate(comps):
        for n in c: cid[n] = k
    for e in nedges: cedges[cid[e[0]]].append(e)
    for k, c in enumerate(comps): split(c, cedges[k], 0)
    fams = []
    for c, giant in final:
        members = sorted(((node_ayah[n], node_span[n]) for n in c))
        for fam in finalize_family(C, members):
            fam["capped"] = giant; fams.append(fam)
    return fams

def finalize_family(C, members, depth=0):
    """members: list of (ayah, span). Returns a list of families: consensus chosen by support, trimmed to the part most members share,
    members that do not fit are re-grouped recursively."""
    sf = lambda t: [soft_of(C, w) for w in t]
    texts = [tuple(C.ids[ai][s:e]) for ai, (s, e) in members]
    cnt = collections.Counter(texts)
    cands = [t for t, _ in sorted(cnt.items(), key=lambda kv: (-kv[1], -len(kv[0])))[:P["MAX_CANDS"]]]
    def need_for(cons): return min(len(cons), max(P["MEMBER_MIN_EXACT"], -(-len(cons) // 2)))
    def align_all(cons, need=None):
        cl = list(cons); cs = sf(cons); out = []
        need = need if need is not None else need_for(cons)
        for ai, _ in members:
            A = align(cl, cs, C.ids[ai], C.soft[ai], C.rev)
            if A is None or A.exact < need: continue
            out.append((ai, A))
        return out
    best = None
    for t in cands:
        al = align_all(t)
        key = (len(al), sum(A.exact for _, A in al))
        if best is None or key > best[0]: best = (key, t, al)
    cons, al = best[1], best[2]
    for _ in range(2):
        if len(al) < 2: break
        need = max(2, -(-int(len(al) * P["COVER_FRAC"] * 100) // 100))
        cover = [0] * len(cons)
        for _, A in al:
            for i in range(A.x0, A.x1): cover[i] += 1
        bst = (0, 0, 0); i = 0
        while i < len(cons):
            if cover[i] >= need:
                j = i
                while j < len(cons) and cover[j] >= need: j += 1
                if j - i > bst[0]: bst = (j - i, i, j)
                i = j
            else: i += 1
        if bst[0] < min(len(cons), P["MEMBER_MIN_EXACT"]): al = []; break
        if bst[0] == len(cons): break
        cons = cons[bst[1]:bst[2]]
        al = align_all(cons, min(len(cons), P["MEMBER_MIN_EXACT"]))
    fams = []
    used = {}
    if len(al) >= 2:
        cons = extend_common(C, al, cons)
        out = []
        for ai, A in al:
            extend_ends(C, A, list(cons), sf(cons), ai)
            span = (A.y0, A.y1)
            ops = A.ops
            sig = tuple((o[0], tuple(cons[o[1]:o[2]]) if o[1] >= 0 else (), tuple(C.ids[ai][o[3]:o[4]]) if o[3] >= 0 else ()) for o in ops)
            out.append(dict(ayah=ai, span=span, text=tuple(C.ids[ai][span[0]:span[1]]), ops=ops, cols=A.cols, exact=A.exact,
                            orders=A.orders, ref_span=(A.x0, A.x1), sig=sig, spacing=A.spacing))
        out.sort(key=lambda m: (m["ayah"], m["span"]))
        out2 = []
        for m in out:
            if any(o["ayah"] == m["ayah"] and overlap_ok(o["span"], m["span"]) for o in out2): continue
            out2.append(m)
        out = out2
        if len(out) >= 2:
            groups = collections.Counter(m["sig"] for m in out)
            maj, majn = max(groups.items(), key=lambda kv: (kv[1], kv[0] == (), -len(kv[0])))
            kind = "IDENTICAL" if len(groups) == 1 and maj == () else "NEAR"
            fam = dict(members=out, cons=tuple(cons), majority=maj, majority_n=majn, groups=groups, kind=kind)
            add_forks(C, fam)
            if fam["kind"] == "IDENTICAL" and fam["fork_n"]: fam["kind"] = "FORK"
            fam["confusability"] = confusability(C, fam)
            fam["first"] = min(m["ayah"] for m in out)
            fams.append(fam)
            used = {m["ayah"]: m["span"] for m in out}
    # leftover: nodes that the family does not cover (not in it, or only a small part of their span is in it)
    def covered(m):
        sp = used.get(m[0])
        if sp is None: return False
        o = min(sp[1], m[1][1]) - max(sp[0], m[1][0])
        return o >= P["FIT_MIN"] * (m[1][1] - m[1][0])
    rest = [m for m in members if not covered(m)]
    if fams and len(rest) >= 2 and depth < 4 and len(rest) < len(members):
        fams += finalize_family(C, rest, depth + 1)
    elif not fams and len(members) > 2 and depth < 4:
        # no consensus at all: drop the most isolated candidate member and retry
        pass
    return fams

# ---- display filter (ONE place; eval.py, export_review.py and scripts/build_mutashabihat.py read it from here) -----------------------
DISPLAY_MAX = 15          # families with more members are not shown as "similar"
DISPLAY_CONF = 30         # IDENTICAL repeats are shown from this confusability
DISPLAY_FORK_CONF = 60    # FORK families are shown from this confusability; NEAR families at any confusability

def display_ok(f):
    """the display filter: at most DISPLAY_MAX members; NEAR families at any confusability, FORK from DISPLAY_FORK_CONF, IDENTICAL from DISPLAY_CONF"""
    return len(f["members"]) <= DISPLAY_MAX and (f["kind"] == "NEAR" or f["confusability"] >= (DISPLAY_FORK_CONF if f["kind"] == "FORK" else DISPLAY_CONF))

STANDALONE_CONJ = {"ثم"}
FORK_BEFORE_N, FORK_AFTER_N = 2, 3

def extend_ends(C, A, cons, cons_soft, ai):
    """A member that was aligned to the consensus can stop one word early because the next word differs only in a conjunction / preposition / article
    (فاما / واما, وما / ما): that word is a LETTER column INSIDE the span (the alignment trims non-exact edges). A standalone ثم right before such a column
    joins the same change region (82:17 وما ادريك / 82:18 ثم ما ادريك)."""
    ids, sf = C.ids[ai], C.soft[ai]
    changed = False
    for _ in range(2):
        x, y = A.x0, A.y0
        if x > 0 and y > 0 and ids[y - 1] != cons[x - 1] and sf[y - 1] == cons_soft[x - 1]:
            A.cols.insert(0, (x - 1, y - 1, "L")); A.x0, A.y0 = x - 1, y - 1; changed = True
            if y - 1 > 0 and C.rev[ids[y - 2]] in STANDALONE_CONJ:
                A.cols.insert(0, (-1, y - 2, "Y")); A.y0 = y - 2
        else: break
    for _ in range(2):
        x, y = A.x1, A.y1
        if x < len(cons) and y < len(ids) and ids[y] != cons[x] and sf[y] == cons_soft[x]:
            A.cols.append((x, y, "L")); A.x1, A.y1 = x + 1, y + 1; changed = True
        else: break
    if changed: A.ops = make_ops(A, cons, ids)

def extend_common(C, al, cons):
    """The phrase starts (or ends) where EVERY member has one more word that only differs in a conjunction / preposition / article (99:7 فمن يعمل / 99:8 ومن يعمل:
    the phrase began at the second word, so the fa / wa of the first was no difference). When all members reach the consensus edge, have the neighbouring word
    inside their own ayah and these words agree by the soft key but not all exactly, the phrase takes that word (the most frequent form is the consensus word)
    and the members that write it differently get a LETTER op. al: list of (ayah index, Aln), changed in place; returns the new consensus."""
    cons = tuple(cons)
    for left in (True, False):
        for _ in range(2):
            if len(al) < 2: break
            words = []
            for ai, A in al:
                ids = C.ids[ai]
                if left:
                    if A.x0 != 0 or A.y0 < 1: words = None; break
                    words.append(ids[A.y0 - 1])
                else:
                    if A.x1 != len(cons) or A.y1 >= len(ids): words = None; break
                    words.append(ids[A.y1])
            if not words or len({soft_of(C, w) for w in words}) != 1 or len(set(words)) == 1: break
            cnt = collections.Counter(words)
            w0 = max(cnt, key=lambda w: (cnt[w], -words.index(w)))
            n_old = len(cons)
            cons = (w0,) + cons if left else cons + (w0,)
            for ai, A in al:
                ids = C.ids[ai]
                if left:
                    y = A.y0 - 1
                    A.cols = [(0, y, "M" if ids[y] == w0 else "L")] + [(i + 1 if i >= 0 else i, j, k) for i, j, k in A.cols]
                    A.orders = [(p + 1, q, n) for p, q, n in A.orders]
                    A.swap_pairs = [((a[0] + 1, a[1]), (b[0] + 1, b[1])) for a, b in A.swap_pairs]
                    A.x1 += 1; A.y0 = y
                else:
                    y = A.y1
                    A.cols = A.cols + [(n_old, y, "M" if ids[y] == w0 else "L")]
                    A.x1 += 1; A.y1 = y + 1
                if ids[y] == w0: A.exact += 1
                A.ops = make_ops(A, list(cons), ids)
    return cons

def add_forks(C, fam):
    """Fork points: the words right before / after the shared phrase inside the member's own ayah (up to FORK_BEFORE_N before, FORK_AFTER_N after).
    A member that stops short of the consensus forks against the consensus words; members that reach the consensus end are compared with each other
    (majority group = reference). m['forks'] = list of dict(op FORK_BEFORE/FORK_AFTER, own words, ref words, major flag, ctx word of the neighbouring
    ayah when the span touches the ayah edge: display only, never matched). fam['fork_n'] = members with a real divergence."""
    cons = list(fam["cons"]); n = len(cons); ms = fam["members"]
    for m in ms:
        ai = m["ayah"]; ids = C.ids[ai]; y0, y1 = m["span"]; s = C.ayahs[ai][0]
        m["after"] = tuple(ids[y1:y1 + FORK_AFTER_N]); m["before"] = tuple(ids[max(0, y0 - FORK_BEFORE_N):y0])
        m["ctx_after"] = C.ids[ai + 1][0] if y1 == len(ids) and ai + 1 < len(C.ids) and C.ayahs[ai + 1][0] == s else None
        m["ctx_before"] = C.ids[ai - 1][-1] if y0 == 0 and ai > 0 and C.ayahs[ai - 1][0] == s else None
        m["forks"] = []
    fork_n = set()
    sk = lambda ws: soft_of(C, ws[0]) if ws else None       # first word, compared without conjunction / preposition / article: a pure letter difference is not a fork
    for side in ("FORK_AFTER", "FORK_BEFORE"):
        aft = side == "FORK_AFTER"
        own = (lambda m: m["after"]) if aft else (lambda m: tuple(reversed(m["before"])))     # nearest word first
        full = [m for m in ms if (m["ref_span"][1] == n if aft else m["ref_span"][0] == 0)]
        part = [m for m in ms if m not in full]
        recs = []
        for m in part:
            x = m["ref_span"][1] if aft else m["ref_span"][0]
            ref = tuple(cons[x:x + FORK_AFTER_N]) if aft else tuple(reversed(cons[max(0, x - FORK_BEFORE_N):x]))
            o = own(m)
            recs.append((m, o, ref, sk(o) != sk(ref)))
        groups = collections.defaultdict(list)
        for m in full: groups[sk(own(m))].append(m)
        if groups:
            refkey = max(groups, key=lambda k: (len(groups[k]), k is not None, -min(x["ayah"] for x in groups[k])))
            refm = min(groups[refkey], key=lambda x: x["ayah"]); refw = own(refm)
            for k, g in groups.items():
                for m in g: recs.append((m, own(m), refw, k != refkey))
        if not any(r[3] for r in recs): continue
        for m, o, ref, diff in recs:
            ctx = (m["ctx_after"] if aft else m["ctx_before"]) if not o else None
            m["forks"].append(dict(op=side, own=o, ref=ref, major=not diff, ctx=ctx))
            if diff: fork_n.add(m["ayah"])
    fam["fork_n"] = len(fork_n)

_soft_cache = {}
def soft_of(C, w):
    # soft id of a word id
    r = _soft_cache.get(w)
    if r is None:
        r = C.soft_vocab[soft_key(C.rev[w])]; _soft_cache[w] = r
    return r

def confusability(C, fam):
    """0-100: higher for 2-8 members, a long shared phrase, 1-2 small differences, members in the same surah / few surahs."""
    ms = fam["members"]; n = len(ms)
    if n <= 4: size = 1.0
    elif n <= 6: size = 0.9
    elif n <= 8: size = 0.75
    elif n <= 15: size = 0.75 - 0.45 * (n - 8) / 7
    else: size = max(0.05, 0.3 * 15 / n)
    content = sum(C.letters[w] for w in fam["cons"] if C.wdf[w] <= P["CONTENT_DF"])   # letters of words that are not stock words (الله, من, في, ان ...)
    length = min(1.0, content / float(P["CONTENT_FULL"]))
    if fam["kind"] == "IDENTICAL":
        diff = 0.45
    elif fam["kind"] == "FORK":
        diff = 0.95       # same words, different continuation / lead-in: the classic mutashabih
    else:
        exc = [len(m["ops"]) for m in ms if m["sig"] != fam["majority"]]
        avg = sum(exc) / max(1, len(exc))
        rate = avg / max(1, len(fam["cons"]))     # differences relative to the length of the shared phrase, not their absolute count
        r1, r2, r3 = P["DIFF_RATE"]
        diff = 1.0 if rate <= r1 else 0.85 if rate <= r2 else 0.6 if rate <= r3 else 0.4
    surahs = [C.ayahs[m["ayah"]][0] for m in ms]
    bonus = 0.0
    if len(set(surahs)) < len(surahs): bonus += 0.15
    if len(set(surahs)) <= 2: bonus += 0.1
    return round(100 * min(1.0, size * (0.1 + 0.9 * length) * diff * (1 + bonus)), 1)

def covered_pairs(fams):
    """(a, b) -> list of (span_a, span_b) for every pair of members of one family (a < b by index)."""
    cov = collections.defaultdict(list)
    for f in fams:
        ms = f["members"]
        for x in range(len(ms)):
            for y in range(x + 1, len(ms)):
                a, b = ms[x], ms[y]
                if a["ayah"] == b["ayah"]: continue
                if a["ayah"] < b["ayah"]: cov[(a["ayah"], b["ayah"])].append((a["span"], b["span"]))
                else: cov[(b["ayah"], a["ayah"])].append((b["span"], a["span"]))
    return cov

def _ov(s, t):
    return min(s[1], t[1]) - max(s[0], t[0])

def uncovered(pairs, fams):
    """Kept pair-spans that no family covers. A family covers a pair when its members overlap the pair's spans AND are not much shorter
    (a family whose member spans are < 60% of a long pair-span does not cover it: the longer shared phrase becomes a sub-family, see link_extensions)."""
    cov = covered_pairs(fams); out = []
    def side(s, x):
        ls, lx = s[1] - s[0], x[1] - x[0]
        return _ov(s, x) >= 0.5 * min(ls, lx) and (ls < 6 or lx >= P["EXT_RATIO"] * ls)
    for pr in pairs:
        a, b, sa, sb = pr["a"], pr["b"], pr["sa"], pr["sb"]
        if a > b: a, b, sa, sb = b, a, sb, sa
        if not any(side(sa, x) and side(sb, y) for x, y in cov.get((a, b), ())): out.append(pr)
    return out

def rescue_pairs(C, pairs, fams):
    """A kept pair-span can be lost when its ayah is swallowed by a big formula component. Every kept pair must be inside some family:
    the uncovered pairs go through the family builder again (their own, smaller components); what is still uncovered becomes a 2-member family."""
    new = []
    for rnd in range(2):
        left = uncovered(pairs, fams + new)
        if not left: return new
        nf = build_families(C, left)
        for f in nf: f["rescued"] = rnd + 1
        new += nf
    for pr in uncovered(pairs, fams + new):
        for f in finalize_family(C, [(pr["a"], pr["sa"]), (pr["b"], pr["sb"])]):
            f["rescued"] = 3; new.append(f)
    return new

def prune_dominated(fams):
    """Drop a family when another family has all its ayahs (and at least as many members) and its member spans lie inside the other's spans with
    the other consensus at least as long: the same phrase listed twice, once as a fragment. (A longer phrase shared by FEWER ayahs is kept: nesting.)"""
    by_ayah = collections.defaultdict(list)
    for k, f in enumerate(fams):
        for m in f["members"]: by_ayah[m["ayah"]].append(k)
    dead = set()
    order = sorted(range(len(fams)), key=lambda k: (len(fams[k]["cons"]), len(fams[k]["members"])))
    for k in order:
        f = fams[k]
        fm = {}
        for m in f["members"]: fm.setdefault(m["ayah"], []).append(m["span"])
        first = min(fm)
        for j in by_ayah[first]:
            if j == k or j in dead: continue
            g = fams[j]
            if len(g["members"]) < len(f["members"]) or len(g["cons"]) < len(f["cons"]): continue
            if len(g["members"]) == len(f["members"]) and len(g["cons"]) == len(f["cons"]) and j > k: continue
            gm = {}
            for m in g["members"]: gm.setdefault(m["ayah"], []).append(m["span"])
            if all(a in gm and any(_ov(s, t) >= P["DOM_COVER"] * (s[1] - s[0]) for s in spans for t in gm[a]) for a, spans in fm.items()):
                if all(any(_ov(s, t) >= P["DOM_COVER"] * (s[1] - s[0]) for t in gm[a]) for a, spans in fm.items() for s in spans):
                    dead.add(k); break
    return [f for k, f in enumerate(fams) if k not in dead]

def link_extensions(fams):
    """Nesting: family G extends family F when all G's ayahs are members of F, G's member spans are longer than F's in those ayahs
    (F's span lies inside G's) and G's consensus is at least 2 words longer. F gets f["extended_by"] = [G ids], G gets f["extends"] = [F ids]."""
    by_ayah = collections.defaultdict(list)
    for f in fams:
        f["extends"] = []; f["extended_by"] = []
        for m in f["members"]: by_ayah[m["ayah"]].append(f)
    for g in fams:
        gm = {m["ayah"]: m["span"] for m in g["members"]}
        first = min(gm)
        for f in by_ayah[first]:
            if f is g or len(f["members"]) <= len(g["members"]) or len(g["cons"]) < len(f["cons"]) + 2: continue
            fm = {m["ayah"]: m["span"] for m in f["members"]}
            if not all(a in fm for a in gm): continue
            if all(_ov(fm[a], gm[a]) >= 0.8 * (fm[a][1] - fm[a][0]) and (gm[a][1] - gm[a][0]) >= (fm[a][1] - fm[a][0]) + 2 for a in gm):
                g["extends"].append(f["id"]); f["extended_by"].append(g["id"])

# ---- scopes ------------------------------------------------------------------------------------------------------
def families_in(fams, scope_ayahs, mode):
    scope = set(scope_ayahs); res = []
    for f in fams:
        inside = [m for m in f["members"] if m["ayah"] in scope]
        if mode == "inside" and len(inside) >= 2: res.append((f, inside))
        elif mode == "with_quran" and len(inside) >= 1: res.append((f, f["members"]))
    return res

def surah_ayahs(C, s): return [i for i, a in enumerate(C.ayahs) if a[0] == s]
def juz_ayahs(C, j):
    lo = JUZ_STARTS[j - 1]; hi = JUZ_STARTS[j] if j < 30 else (115, 1)
    return [i for i, a in enumerate(C.ayahs) if lo <= (a[0], a[1]) < hi]

# ---- pipeline --------------------------------------------------------------------------------------------------
def run(verbose=True):
    t0 = time.time()
    C = Corpus()
    cand = candidate_pairs(C)
    if verbose: print("candidates:", len(cand), "t=%.1f" % (time.time() - t0), file=sys.stderr)
    pairs = []
    for a, b in sorted(cand):
        r = pair_span(C, a, b)
        if r: pairs.append(r)
    if verbose: print("kept pair-spans:", len(pairs), "t=%.1f" % (time.time() - t0), file=sys.stderr)
    fams = build_families(C, [p for p in pairs if p["nonformula"]]) + build_families(C, [p for p in pairs if not p["nonformula"]])
    fams += rescue_pairs(C, pairs, fams)
    fams = prune_dominated(fams)
    fams.sort(key=lambda f: f["first"])
    for k, f in enumerate(fams): f["id"] = k + 1
    link_extensions(fams)
    return C, cand, pairs, fams, time.time() - t0

# ---- rendering ---------------------------------------------------------------------------------------------------
def render_member(C, m, ref=None):
    """Member span text. Moved words in {braces}; every change region in one bracket:
    [member words <- reference words] (substitution / letter), [+member words] (added), [-reference words] (omitted)."""
    ids = C.ids[m["ayah"]]; ref = ref if ref is not None else m.get("_ref")
    rw = (lambda i: C.rev[ref[i]] if ref else "?")
    order = {j for p, q, n in m["orders"] for j in range(q, q + n)}
    items = []; pnt = m["span"][0]
    for i, j, k in m["cols"]:
        if j >= 0:
            while pnt < j:
                if pnt in order: items.append(("O", pnt, -1))
                pnt += 1
            pnt = j + 1
        items.append((k, j, i))
    while pnt < m["span"][1]:
        if pnt in order: items.append(("O", pnt, -1))
        pnt += 1
    out = []; reg = []
    def flush():
        if not reg: return
        mw = [C.rev[ids[j]] for k, j, i in reg if j >= 0]; xw = [rw(i) for k, j, i in reg if i >= 0]
        if mw and xw and "".join(mw) == "".join(xw): out.extend(mw)     # same letters, different word division: shown as plain words
        elif mw and xw: out.append("[" + " ".join(mw) + " <- " + " ".join(xw) + "]")
        elif mw: out.append("[+" + " ".join(mw) + "]")
        else: out.append("[-" + " ".join(xw) + "]")
        reg.clear()
    for k, j, i in items:
        if k in "LSXY": reg.append((k, j, i)); continue
        flush()
        out.append("{" + C.rev[ids[j]] + "}" if k == "O" else C.rev[ids[j]])
    flush()
    return " ".join(out)

def member_tag(m):
    tags = {o[0] for o in m["ops"]} | {f["op"] for f in m.get("forks", ()) if not f["major"]}
    return ",".join(sorted(tags)) or "="

def fork_text(C, f):
    w = lambda ws: " ".join(C.rev[x] for x in ws) if ws else "\u220e"       # end / start of the ayah
    s = w(f["own"] if f["op"] == "FORK_AFTER" else tuple(reversed(f["own"])))
    if not f["own"] and f["ctx"] is not None: s += " (ctx: %s)" % C.rev[f["ctx"]]
    if f["major"]: return "\u27e8%s\u27e9" % s
    r = w(f["ref"] if f["op"] == "FORK_AFTER" else tuple(reversed(f["ref"])))
    return "\u27e8%s | %s\u27e9" % (s, r)

def render_full(C, m, n=None):
    """member text with its fork points: [before-fork] text [after-fork] and the part marker when it is a part of the consensus"""
    parts = []
    for f in m.get("forks", ()):
        if f["op"] == "FORK_BEFORE": parts.append(fork_text(C, f))
    parts.append(render_member(C, m))
    for f in m.get("forks", ()):
        if f["op"] == "FORK_AFTER": parts.append(fork_text(C, f))
    s = " ".join(parts)
    if n is not None and m["ref_span"] != (0, n): s += "  (part %d-%d of %d)" % (m["ref_span"][0], m["ref_span"][1], n)
    return s

def describe_family(C, f, members=None, maxm=12):
    for m in f["members"]: m["_ref"] = list(f["cons"])
    n = len(f["cons"])
    ms = members if members is not None else f["members"]
    lines = ["#%d %s n=%d conf=%.0f  consensus: %s" % (f["id"], f["kind"], len(f["members"]), f["confusability"], " ".join(C.rev[w] for w in f["cons"]))]
    if f["kind"] == "NEAR":
        lines.append("   majority form x%d of %d" % (f["majority_n"], len(f["members"])))
    if f.get("extends"): lines.append("   extends family #%s (a longer phrase shared by %d of its members)" % (",#".join(str(x) for x in f["extends"]), len(f["members"])))
    if f.get("extended_by"): lines.append("   continued by sub-families #%s" % ",#".join(str(x) for x in f["extended_by"]))
    for m in ms[:maxm]:
        lines.append("   %-7s %-22s %s" % (C.keys[m["ayah"]], member_tag(m), render_full(C, m, n)))
    if len(ms) > maxm: lines.append("   ... +%d more" % (len(ms) - maxm))
    return "\n".join(lines)

if __name__ == "__main__":
    C, cand, pairs, fams, rt = run()
    with open(CACHE, "wb") as h: pickle.dump((pairs, fams, rt), h)
    print("families:", len(fams), "runtime %.1fs" % rt)
