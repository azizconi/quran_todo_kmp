#!/usr/bin/env python3
"""Step 2 of docs/redesign/VOICE_ACCURACY_PLAN.md: the recitation check by forced alignment (prototype, the reference for the Kotlin
port `common/voice/ForcedAligner.kt`).

The old check asks the model to write down what it heard (the best sign of every frame) and compares letters with the expected text.
This one keeps the model's probabilities and asks: "is the expected word here?". A Viterbi path is found through the expected words
(CTC: label, blank, label ...; a label may come again after a blank, that is how the model writes a long sound), where a word may be
skipped (a fixed price plus a price per sign) and foreign sound may stand between two words (a "filler" that pays a price per
frame in which it hears a sign). Then every word gets a loss: what the path gave up in its frames against the best class of every frame,
per sign of the word. A small loss is a word that was read; a big one is a word that was not.

    verdicts:  ok, unsure (shown as ok), replaced, missed; extras: (gap, frames of foreign sound) as in PhoneticCheck.

numpy only. Log-probabilities in: `lp[T, 43]`, class 0 the blank, class i the sign PHONEMES[i - 1].
"""
import numpy as np

OK, UNSURE, MISSED, REPLACED = "ok", "unsure", "missed", "replaced"
NEG = -1e9


class Params:
    def __init__(self, skip_base=8.0, skip_per_sign=4.0, filler=5.0, ok_loss=2.0, bad_loss=5.0, extra_frames=3,
                 replace_frames=2, passage_ok_share=0.3, passage_loss=5.0):
        self.skip_base = skip_base          # nats to skip a word ...
        self.skip_per_sign = skip_per_sign  # ... plus this per sign of the word
        self.filler = filler                # nats for every frame in which foreign sound (a sign, not the blank) is heard
        self.ok_loss = ok_loss              # loss per sign at or below this: the word was read
        self.bad_loss = bad_loss            # at or above this: it was not (between the two: unsure, shown as read)
        self.extra_frames = extra_frames    # foreign signs heard between two words that make an extra word
        self.replace_frames = replace_frames  # foreign signs next to a skipped word that make it "replaced" instead of "missed"
        # Another passage read: fewer words than this share are ok and the mean loss of the heard words is above passage_loss ->
        # the unsure words are not given the benefit of the doubt (they become replaced). Whole passages only, not the live prefix.
        self.passage_ok_share = passage_ok_share
        self.passage_loss = passage_loss


DEFAULT = Params()


class Graph:
    """The states of the expected words. Order: boundary 0 (blank B, filler F), word 0 (L1 b1 L2 b2 ... Lk bk), boundary 1, ..."""

    def __init__(self, labels_per_word):
        self.n = len(labels_per_word)
        label, kind, word = [], [], []
        self.bnd = []    # state of B_j
        self.fil = []    # state of F_j
        self.first = []  # state of L1 of word i
        self.last = []   # (Lk, bk) of word i
        self.signs = [len(x) for x in labels_per_word]

        def add(k, lab, w):
            kind.append(k)
            label.append(lab)
            word.append(w)
            return len(kind) - 1

        for j in range(self.n + 1):
            self.bnd.append(add("B", 0, j))
            self.fil.append(add("F", 0, j))
            if j == self.n:
                break
            labels = labels_per_word[j]
            states = []
            for lab in labels:
                states.append(add("L", lab, j))
                states.append(add("b", 0, j))
            self.first.append(states[0] if states else None)
            self.last.append((states[-2], states[-1]) if states else None)
        self.size = len(kind)
        self.label = np.array(label)
        self.kind = kind
        self.word = np.array(word)
        self.is_filler = np.array([k == "F" for k in kind])
        # Predecessors (at most 6), -1 = none (points at a NEG slot).
        preds = [[s] for s in range(self.size)]
        for j in range(self.n + 1):
            if j > 0 and self.last[j - 1] is not None:
                lk, bk = self.last[j - 1]
                preds[self.bnd[j]] += [lk, bk]
                preds[self.fil[j]] += [lk, bk]
            preds[self.fil[j]].append(self.bnd[j])
            if j == self.n or self.first[j] is None:
                continue
            l1 = self.first[j]
            preds[l1] += [self.bnd[j], self.fil[j], l1 + 1]  # l1 + 1: its own blank (the sign again)
            if j > 0 and self.last[j - 1] is not None:
                lk, bk = self.last[j - 1]
                preds[l1].append(bk)
                if self.label[lk] != self.label[l1]:
                    preds[l1].append(lk)
            k = self.signs[j]
            for m in range(k):
                lm, bm = l1 + 2 * m, l1 + 2 * m + 1
                preds[bm].append(lm)
                if m > 0:
                    preds[lm] += [lm - 1, bm]  # previous blank, own blank (repeat)
                    if self.label[lm - 2] != self.label[lm]:
                        preds[lm].append(lm - 2)
        width = max(len(p) for p in preds)
        self.preds = np.full((self.size, width), self.size, dtype=np.int64)
        for s, p in enumerate(preds):
            self.preds[s, : len(p)] = p


class Result:
    def __init__(self, verdicts, extras, losses, skipped, frames, filler_signs, score):
        self.verdicts = verdicts
        self.extras = extras
        self.losses = losses              # loss per sign of every word (None when skipped)
        self.skipped = skipped
        self.frames = frames              # (first frame, last frame) of every word, None when skipped
        self.filler_signs = filler_signs  # foreign signs heard at every boundary
        self.score = score


def align(lp, labels_per_word, params=DEFAULT, prefix=False):
    """The best path. With prefix=True the path may end inside the text (live: the reciter has not finished)."""
    lp = np.asarray(lp, dtype=np.float64)
    T = lp.shape[0]
    n = len(labels_per_word)
    words_idx = [i for i in range(n) if labels_per_word[i]]
    g = Graph([labels_per_word[i] for i in words_idx])
    best_class = lp.max(axis=1)
    sign_best = lp[:, 1:].max(axis=1)
    filler_em = np.maximum(lp[:, 0], sign_best - params.filler)
    skip_pen = np.array([params.skip_base + params.skip_per_sign * k for k in g.signs])

    ptr = np.zeros((T, g.size), dtype=np.int32)
    eps = np.full((T, g.n + 1), -1, dtype=np.int32)
    prev = np.full(g.size + 1, NEG)
    for t in range(T):
        em = lp[t, g.label]
        em[g.is_filler] = filler_em[t]
        if t == 0:
            cur = np.full(g.size, NEG)
            starts = [g.bnd[0], g.fil[0]] + ([g.first[0]] if g.n else [])
            cur[starts] = em[starts]
            ptr[0, :] = -1
        else:
            vals = prev[g.preds]
            arg = vals.argmax(axis=1)
            cur = vals[np.arange(g.size), arg] + em
            ptr[t] = g.preds[np.arange(g.size), arg]
        for j in range(1, g.n + 1):  # skipping word j-1 takes no frame
            a, b = g.bnd[j - 1], g.fil[j - 1]
            src = a if cur[a] >= cur[b] else b
            cand = cur[src] - skip_pen[j - 1]
            if cand > cur[g.bnd[j]]:
                cur[g.bnd[j]] = cand
                eps[t, j] = src
        prev[: g.size] = cur

    final = prev[: g.size]
    if prefix:
        end = int(final.argmax())
    else:
        ends = [g.bnd[g.n], g.fil[g.n]] + (list(g.last[g.n - 1]) if g.n else [])
        end = max(ends, key=lambda s: final[s])
    score = float(final[end])

    # Back through the frames.
    path = np.zeros(T, dtype=np.int64)
    skipped = [False] * g.n
    s = end
    for t in range(T - 1, -1, -1):
        while g.kind[s] == "B" and eps[t, g.word[s]] >= 0:
            j = g.word[s]
            skipped[j - 1] = True
            s = int(eps[t, j])
        path[t] = s
        s = int(ptr[t, s])

    # Losses, frames, filler.
    losses = [None] * g.n
    frames = [None] * g.n
    loss_sum = np.zeros(g.n)
    seen = np.zeros(g.n, dtype=bool)
    filler_signs = [0] * (g.n + 1)
    reached = -1
    for t in range(T):
        s = path[t]
        k = g.kind[s]
        if k in ("L", "b"):
            w = g.word[s]
            loss_sum[w] += best_class[t] - lp[t, g.label[s]]
            frames[w] = (frames[w][0], t) if frames[w] else (t, t)
            seen[w] = True
            if k == "b" and g.last[w][1] == s:
                reached = max(reached, w)
            elif k == "L" and g.last[w][0] == s:
                reached = max(reached, w - 1)
            else:
                reached = max(reached, w - 1)
        elif k == "F":
            if sign_best[t] - params.filler > lp[t, 0]:
                filler_signs[g.word[s]] += 1
            reached = max(reached, g.word[s] - 1)
        else:
            reached = max(reached, g.word[s] - 1)
    for w in range(g.n):
        if seen[w]:
            losses[w] = loss_sum[w] / max(1, g.signs[w])
            skipped[w] = False
    path_result = Result(None, None, losses, skipped, frames, filler_signs, score)
    path_result.words_idx = words_idx
    path_result.n = n
    path_result.reached = reached
    path_result.prefix = prefix
    return decide(path_result, params)


def decide(r, params=DEFAULT):
    """The verdicts of a path ([align] calls it; the thresholds can be changed without finding the path again)."""
    losses, skipped, filler_signs = r.losses, r.skipped, r.filler_signs
    words_idx, n, reached, prefix = r.words_idx, r.n, r.reached, r.prefix
    count = len(words_idx)
    verdicts = []
    used = set()
    for w in range(count):
        if skipped[w]:
            around = filler_signs[w] + filler_signs[w + 1]
            if around >= params.replace_frames:
                verdicts.append(REPLACED)
                used.update((w, w + 1))
            else:
                verdicts.append(MISSED)
        elif losses[w] is None:
            verdicts.append(MISSED)
        elif losses[w] <= params.ok_loss:
            verdicts.append(OK)
        elif losses[w] >= params.bad_loss:
            verdicts.append(REPLACED)
        else:
            verdicts.append(UNSURE)
    extras = [(j, filler_signs[j]) for j in range(count + 1) if filler_signs[j] >= params.extra_frames and j not in used]
    heard = [x for x in losses if x is not None]
    if (not prefix and count > 0 and heard and sum(v == OK for v in verdicts) < params.passage_ok_share * count
            and sum(heard) / len(heard) > params.passage_loss):
        verdicts = [REPLACED if v == UNSURE else v for v in verdicts]

    # Back to the caller's word numbering.
    full = [OK] * n
    full_losses = [0.0] * n
    full_frames = [None] * n
    for gi, wi in enumerate(words_idx):
        full[wi] = verdicts[gi]
        full_losses[wi] = losses[gi]
        full_frames[wi] = r.frames[gi]
    gap_of = {gi: wi for gi, wi in enumerate(words_idx)}
    gap_of[count] = n
    full_extras = [(gap_of[j], c) for j, c in extras]
    if prefix:
        shown = 0 if reached < 0 else words_idx[reached] + 1 if reached < len(words_idx) else n
        full = full[:shown]
    out = Result(full, full_extras, full_losses, skipped, full_frames, filler_signs, r.score)
    out.path = r
    return out


def _golden(work, out_path, count=3):
    """Cases for ForcedAlignerTest: real log-probabilities of a few short correct recitations (Ikhlas), the expected text as it is
    and damaged (a word changed, a word put in, a word taken out, another ayah), judged whole and as a prefix (the first 60 % of the frames)."""
    import json
    import os
    import random
    import sys
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import voice_eval_real as ve
    phonetics = ve.load_phonetics()
    clips = [c for c in json.load(open(os.path.join(work, "clips.json"), encoding="utf-8"))
             if c["set"] == "ikhlas" and c["label"] == "correct"]
    rng = random.Random(7)
    rng.shuffle(clips)
    lines = ["# Made by scripts/voice_align_ref.py golden; do not edit. clip <id> <steps>, lp <steps x 43>, then its cases:",
             "# case <name> <frames> <prefix>, words, marks, extras, losses, end."]
    made = 0
    for clip in clips:
        words, _ = ve.passage_words(phonetics, clip)
        lp = np.load(os.path.join(work, "logprobs", clip["id"] + ".npy")).astype(np.float32)
        if len(words) < 3 or len(lp) > 220:
            continue
        lp = np.round(lp.astype(np.float64), 2).astype(np.float32)
        lines.append("clip\t%s\t%d" % (clip["id"], len(lp)))
        lines.append("lp\t" + " ".join("%.2f" % x for x in lp.reshape(-1)))
        other = phonetics[(113, 2)]
        variants = [("as read", words),
                    ("changed", words[:1] + [other[1]] + words[2:]),
                    ("put in", words[:2] + [other[3]] + words[2:]),
                    ("taken out", words[:1] + words[2:]),
                    ("another ayah", phonetics[(112, 3)])]
        for name, text in variants:
            for prefix, frames in ((False, len(lp)), (True, int(len(lp) * 0.6))):
                part = lp[:frames]
                r = align(part, [[ve.PHONEME_CLASS[c] for c in w if c in ve.PHONEME_CLASS] for w in text], DEFAULT, prefix)
                lines.append("case\t%s%s\t%d\t%d" % (name, " prefix" if prefix else "", frames, int(prefix)))
                lines.append("words\t" + " ".join(text))
                lines.append("marks\t" + " ".join(r.verdicts))
                lines.append("extras\t" + " ".join("%d:%d" % e for e in (r.extras if not prefix else [])))
                lines.append("losses\t" + " ".join("nan" if x is None else "%.6f" % x for x in r.losses))
                lines.append("end")
        made += 1
        if made >= count:
            break
    with open(out_path, "w", encoding="utf-8") as handle:
        handle.write("\n".join(lines) + "\n")
    print("%d clips, %d cases -> %s" % (made, made * 10, out_path))


if __name__ == "__main__":
    import sys
    if len(sys.argv) == 4 and sys.argv[1] == "golden":
        _golden(sys.argv[2], sys.argv[3])
    else:
        sys.exit("usage: voice_align_ref.py golden <work dir of voice_eval_real.py> <out file>")
