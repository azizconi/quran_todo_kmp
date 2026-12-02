#!/usr/bin/env python3
"""Step 1 of docs/redesign/VOICE_ACCURACY_PLAN.md: how the voice check does on recordings of real people (not studio reciters).

  voice_eval_real.py fetch --work W              downloads the open sets into W/raw, writes 16 kHz wavs and W/clips.json
  voice_eval_real.py hear  --work W [--model M]  runs the app's chain on every clip -> W/heard.json (+ W/logprobs/*.npy)
  voice_eval_real.py score --work W              prints the numbers, overall and by group

Sets (downloaded by URL, nothing is committed; all three are on Hugging Face):
  retasy   RetaSy/quranic_audio_dataset: about 6800 ayahs read by non-Arabs, labels correct / in_correct / not_match_aya /
           in_complete / ... (expert labels where golden). License not stated on the card. tajweed-v2 was trained on it, so its
           numbers are flattered: they are shown apart.
  ikhlas   MuazAhmad7/Surah_Ikhlas-Labeled_Dataset (CC BY 4.0): Surah 112 verse by verse, the file name says correct (T) or with a
           tajweed error (F).
  sobolev  sobolev210/quran-recitation-errors-test (MIT): ayahs of Juz Amma with word-level error labels (Letters, Wording,
           Tashkeel, Tajweed); only the Hafs clips are used (the model is set to Hafs).

The chain is the app's: SilenceSplitter -> pieces of at most 28 s -> 0.4 s of zeros at both ends -> log-mel (faster-whisper's
extractor, which LogMel.kt matches) -> tajweed-v2 -> greedy CTC -> collapse -> PhoneticCheck.judge with Options.Tuned. The Kotlin
rules are ported below (judge_tuned); with the Reference options the port must agree with voice_phonetic_ref.py (checked on every
clip in `score`). Live mode and finding the place are not covered here: every clip is judged against its known ayah.

Needs: python3 -m venv V && V/bin/pip install numpy onnxruntime pyarrow faster-whisper soundfile; ffmpeg for odd wav formats.
"""
import argparse
import collections
import difflib
import hashlib
import io
import json
import os
import subprocess
import sys
import urllib.request
from concurrent.futures import ThreadPoolExecutor

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(ROOT, "scripts"))
import voice_phonetic_ref as ref  # noqa: E402

PHONETICS = os.path.join(ROOT, "composeApp", "src", "androidMain", "assets", "voice", "quran-phonetics.tsv")
QURAN = os.path.join(ROOT, "composeApp", "src", "commonMain", "composeResources", "files", "quran", "quran-uthmani.tsv")
MODEL_URL = "https://huggingface.co/Hisnlabs/tajweed-v2/resolve/main/onnx/model-int8.onnx"
CONFIG_URL = "https://huggingface.co/Hisnlabs/tajweed-v2/resolve/main/config.json"
HF = "https://huggingface.co/datasets/%s/resolve/main/%s"
SR = 16000

# The model's 42 signs, as CtcDecoder.PHONEMES (class i is PHONEMES[i - 1], class 0 is the blank).
PHONEMES = [chr(c) for c in (
    0x0621, 0x0628, 0x062A, 0x062B, 0x062C, 0x062D, 0x062E, 0x062F, 0x0630, 0x0631, 0x0632, 0x0633, 0x0634, 0x0635,
    0x0636, 0x0637, 0x0638, 0x0639, 0x063A, 0x0641, 0x0642, 0x0643, 0x0644, 0x0645, 0x0646, 0x0647, 0x0648, 0x064A,
    0x0627, 0x06E6, 0x06E5, 0x064E, 0x064F, 0x0650, 0x06EA, 0x0640, 0x0672, 0x0687, 0x06BA, 0x06FE, 0x06DC, 0x0619)]


# ---------------------------------------------------------------------------------------------------------------- the Quran texts

def load_phonetics():
    table = {}
    with open(PHONETICS, encoding="utf-8") as handle:
        for line in handle:
            fields = line.rstrip("\n").split("\t")
            if len(fields) < 3:
                continue
            table[(int(fields[0]), int(fields[1]))] = None if fields[2] == "!" else [ref.collapse(w) for w in fields[2].split()]
    return table


def load_quran():
    out = {}
    with open(QURAN, encoding="utf-8") as handle:
        for line in handle:
            fields = line.rstrip("\n").split("\t")
            if fields[0] == "A":
                out[(int(fields[2]), int(fields[3]))] = fields[-1]
    # The edition puts the bismillah in front of the first ayah of every surah (but 1 and 9): it is not part of the ayah.
    basmala = skeleton(out[(1, 1)])
    for surah in range(2, 115):
        words = out[(surah, 1)].split()
        if surah != 9 and len(words) > 4 and skeleton(" ".join(words[:4])) == basmala:
            out[(surah, 1)] = " ".join(words[4:])
    return out


def skeleton(text):
    """Letters only, without the long vowels and hamza seats: the Uthmani and the plain spellings meet here."""
    drop = set("اأإآٱىويؤئءةۥۦـ")
    out = []
    for c in text:
        c = {"ی": "ي", "ک": "ك", "ہ": "ه"}.get(c, c)
        if "ء" <= c <= "ي" and c not in drop:
            out.append("ه" if c == "ة" else c)
    return "".join(out)


class AyahFinder:
    """Plain or Uthmani ayah text -> (surah, ayah)."""

    def __init__(self):
        self.quran = load_quran()
        self.by_skeleton = collections.defaultdict(list)
        for key, text in self.quran.items():
            self.by_skeleton[skeleton(text)].append(key)
        self.skeletons = list(self.by_skeleton)

    def find(self, text, surahs=None):
        sk = skeleton(text)
        if not sk:
            return None
        hits = self.by_skeleton.get(sk)
        if hits:
            if surahs:
                inside = [h for h in hits if h[0] in surahs]
                if inside:
                    return inside[0]
            return hits[0]
        best, best_ratio = None, 0.0
        for cand in self.skeletons:
            if abs(len(cand) - len(sk)) > max(3, len(sk) // 6):
                continue
            keys = self.by_skeleton[cand]
            if surahs and not any(k[0] in surahs for k in keys):
                continue
            ratio = difflib.SequenceMatcher(None, sk, cand, autojunk=False).ratio()
            if ratio > best_ratio:
                best, best_ratio = keys[0], ratio
        return best if best_ratio >= 0.9 else None


# ---------------------------------------------------------------------------------------------------------------------- fetch

def download(url, path):
    if os.path.exists(path) and os.path.getsize(path) > 0:
        return path
    os.makedirs(os.path.dirname(path), exist_ok=True)
    request = urllib.request.Request(url, headers={"User-Agent": "voice-eval"})
    with urllib.request.urlopen(request, timeout=120) as response, open(path + ".part", "wb") as out:
        while True:
            block = response.read(1 << 20)
            if not block:
                break
            out.write(block)
    os.replace(path + ".part", path)
    return path


def to_wav16(data, out_path):
    """Any audio bytes -> 16 kHz mono 16-bit wav at out_path (kept as is when it already is one)."""
    import soundfile as sf
    try:
        info = sf.info(io.BytesIO(data))
        plain = info.samplerate == SR and info.channels == 1 and info.subtype == "PCM_16"
    except Exception:
        plain = False
    if plain:
        with open(out_path, "wb") as handle:
            handle.write(data)
        return True
    result = subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", "pipe:0", "-ac", "1", "-ar", str(SR), "-sample_fmt", "s16",
                             out_path], input=data, capture_output=True)
    return result.returncode == 0


def fetch_retasy(work, finder):
    import pyarrow.parquet as pq
    raw = os.path.join(work, "raw", "retasy")
    wavs = os.path.join(work, "wav", "retasy")
    os.makedirs(wavs, exist_ok=True)
    clips = []
    names = collections.defaultdict(collections.Counter)
    rows = []
    for k in range(3):
        name = "data/train-%05d-of-00003.parquet" % k
        path = download(HF % ("RetaSy/quranic_audio_dataset", name), os.path.join(raw, os.path.basename(name)))
        table = pq.read_table(path)
        rows.extend(table.to_pylist())
        print("retasy", name, table.num_rows, flush=True)
    # First pass: exact skeleton matches teach which surah number each surah name is.
    for row in rows:
        hit = finder.find(row["Aya"])
        if hit:
            names[row["Surah"]][hit[0]] += 1
    surah_of = {name: {s for s, n in counter.items() if n >= max(2, counter.most_common(1)[0][1] // 10)} for name, counter in names.items()}
    unmatched = 0
    for row in rows:
        hit = finder.find(row["Aya"], surah_of.get(row["Surah"]))
        if not hit:
            unmatched += 1
            continue
        audio = row["audio"]
        clip_id = "retasy_" + os.path.splitext(os.path.basename(audio.get("path") or hashlib.sha1(audio["bytes"]).hexdigest()))[0]
        wav = os.path.join(wavs, clip_id + ".wav")
        if not os.path.exists(wav) and not to_wav16(audio["bytes"], wav):
            continue
        clips.append({
            "id": clip_id, "set": "retasy", "wav": os.path.relpath(wav, work), "surah": hit[0], "ayah": hit[1],
            "label": row["final_label"], "expert": bool(row["golden"]), "gender": row["reciter_gender"] or "unknown",
            "speaker": row["reciter_id"], "wrong_words": None,
        })
    print("retasy: %d clips, %d rows whose text is not an ayah (isti'adha and the like)" % (len(clips), unmatched), flush=True)
    return clips


def hf_files(dataset):
    with urllib.request.urlopen("https://huggingface.co/api/datasets/" + dataset, timeout=60) as response:
        return [s["rfilename"] for s in json.load(response)["siblings"]]


def fetch_many(pairs):
    with ThreadPoolExecutor(8) as pool:
        list(pool.map(lambda p: download(*p), pairs))


def fetch_ikhlas(work):
    dataset = "MuazAhmad7/Surah_Ikhlas-Labeled_Dataset"
    raw = os.path.join(work, "raw", "ikhlas")
    names = [f for f in hf_files(dataset) if f.endswith(".wav")]
    fetch_many([(HF % (dataset, f), os.path.join(raw, os.path.basename(f))) for f in names])
    wavs = os.path.join(work, "wav", "ikhlas")
    os.makedirs(wavs, exist_ok=True)
    clips = []
    for f in names:
        base = os.path.splitext(os.path.basename(f))[0]  # ID12V3T
        try:
            speaker, rest = base[2:].split("V")
            verse, mark = int(rest[:-1]), rest[-1]
        except ValueError:
            continue
        wav = os.path.join(wavs, base + ".wav")
        if not os.path.exists(wav):
            with open(os.path.join(raw, os.path.basename(f)), "rb") as handle:
                if not to_wav16(handle.read(), wav):
                    continue
        clips.append({
            "id": "ikhlas_" + base, "set": "ikhlas", "wav": os.path.relpath(wav, work), "surah": 112, "ayah": verse,
            "label": "correct" if mark == "T" else "tajweed", "expert": True, "gender": "unknown", "speaker": speaker,
            "wrong_words": None,
        })
    print("ikhlas: %d clips" % len(clips), flush=True)
    return clips


def fetch_sobolev(work, finder, phonetics):
    """The set comes as chunks whose ayah label often does not match the audio (a chunk holds half an ayah or three), so the chunks
    of a recording are joined back in order and the recording is judged against its ayahs from the first to the last label. Only
    recordings whose chunks were all reviewed count as labelled; the rest are "unreviewed"."""
    import re
    import numpy as np
    import soundfile as sf
    dataset = "sobolev210/quran-recitation-errors-test"
    raw = os.path.join(work, "raw", "sobolev")
    meta = download(HF % (dataset, "metadata.jsonl"), os.path.join(raw, "metadata.jsonl"))
    rows = [json.loads(line) for line in open(meta, encoding="utf-8") if line.strip()]
    rows = [r for r in rows if r.get("riwayah") == "Hafs"]
    fetch_many([(HF % (dataset, r["file_name"]), os.path.join(raw, r["file_name"])) for r in rows])
    wavs = os.path.join(work, "wav", "sobolev")
    os.makedirs(wavs, exist_ok=True)
    recordings = collections.defaultdict(list)
    for r in rows:
        recordings[r["recording_id"]].append(r)
    clips = []
    for rec_id, chunks in recordings.items():
        chunks.sort(key=lambda r: int(re.search(r"chunk(\d+)", r["file_name"]).group(1)))
        surahs = {int(r["surah"]) for r in chunks}
        if len(surahs) != 1:
            continue
        surah = surahs.pop()
        ayahs = [int(r["ayah"]) for r in chunks]
        first, last = min(ayahs), max(ayahs)
        if any(not phonetics.get((surah, a)) for a in range(first, last + 1)):
            continue
        wav = os.path.join(wavs, rec_id + ".wav")
        if not os.path.exists(wav):
            parts = []
            for r in chunks:
                path = os.path.join(raw, r["file_name"])
                tmp = path + ".16k.wav"
                with open(path, "rb") as handle:
                    if not to_wav16(handle.read(), tmp):
                        break
                parts.append(sf.read(tmp, dtype="int16")[0])
            else:
                sf.write(wav, np.concatenate(parts), SR, subtype="PCM_16")
            if not os.path.exists(wav):
                continue
        # Labelled words: (ayah, index among its Uthmani words, Uthmani word count). Only real word errors, not tajweed.
        wrong, tajweed_only = [], 0
        for r in chunks:
            ayah = int(r["ayah"])
            quran_words = finder.quran[(surah, ayah)].split()
            for word, kinds in (r.get("errors") or {}).items():
                if not set(kinds) - {"Tajweed"}:
                    tajweed_only += 1
                    continue
                sk = skeleton(word)
                ratios = [difflib.SequenceMatcher(None, sk, skeleton(w)).ratio() for w in quran_words]
                if ratios:
                    kind = "word" if "Wording" in kinds else "letter"
                    wrong.append((ayah, max(range(len(ratios)), key=ratios.__getitem__), len(quran_words), kind))
        reviewed = all(r.get("reviewer_id") != "not reviewed" for r in chunks)
        label = "unreviewed" if not reviewed else "word_error" if wrong else "tajweed" if tajweed_only else "correct"
        clips.append({
            "id": "sobolev_" + rec_id, "set": "sobolev", "wav": os.path.relpath(wav, work), "surah": surah, "ayah": first,
            "ayah_to": last, "label": label, "expert": reviewed, "gender": "unknown", "speaker": rec_id,
            "wrong_words": sorted(set(wrong)),
        })
    print("sobolev: %d recordings" % len(clips), flush=True)
    return clips


def passage_words(phonetics, clip):
    """The phonetic words of the clip's ayahs and, per ayah, where its words start: ([words], {ayah: offset})."""
    words, offsets = [], {}
    for ayah in range(clip["ayah"], clip.get("ayah_to", clip["ayah"]) + 1):
        script = phonetics.get((clip["surah"], ayah))
        if not script:
            return None
        offsets[ayah] = len(words)
        words += script
    return words, offsets


def cmd_fetch(args):
    finder = AyahFinder()
    phonetics = load_phonetics()
    sets = args.sets.split(",")
    clips = []
    if "ikhlas" in sets:
        clips += fetch_ikhlas(args.work)
    if "sobolev" in sets:
        clips += fetch_sobolev(args.work, finder, phonetics)
    if "retasy" in sets:
        clips += fetch_retasy(args.work, finder)
    clips = [c for c in clips if passage_words(phonetics, c)]
    with open(os.path.join(args.work, "clips.json"), "w", encoding="utf-8") as handle:
        json.dump(clips, handle, ensure_ascii=False, indent=0)
    print("clips.json: %d clips" % len(clips), collections.Counter(c["set"] for c in clips))


# ----------------------------------------------------------------------------------------------------------------------- hear

def silence_split(x):
    """SilenceSplitter.kt."""
    import numpy as np
    frame = 320
    frames = len(x) // frame
    if frames == 0:
        return [(0, len(x))]
    rms = np.sqrt((x[: frames * frame].astype(np.float64).reshape(frames, frame) ** 2).mean(axis=1))
    loud = np.sort(rms)[int(frames * 0.9)]
    quiet = rms < 0.03 * loud
    cuts = [0]
    i = 0
    while i < frames:
        if not quiet[i]:
            i += 1
            continue
        j = i
        while j < frames and quiet[j]:
            j += 1
        if j - i >= 12 and i > 0 and j < frames:
            cuts.append(i + int((j - i) * 0.7))
        i = j
    cuts.append(frames)
    pieces = []
    start = cuts[0]
    for k in range(1, len(cuts)):
        if (cuts[k] - start) * frame / SR >= 2.0 or k == len(cuts) - 1:
            pieces.append([start, cuts[k]])
            start = cuts[k]
    if len(pieces) > 1 and (pieces[-1][1] - pieces[-1][0]) * frame / SR < 2.0:
        last = pieces.pop()
        pieces[-1][1] = last[1]
    return [(a * frame, b * frame) for a, b in pieces]


def cmd_hear(args):
    import numpy as np
    import onnxruntime as ort
    import soundfile as sf
    from faster_whisper.feature_extractor import FeatureExtractor

    model = args.model or download(MODEL_URL, os.path.join(args.work, "model", "model-int8.onnx"))
    config = json.load(open(download(CONFIG_URL, os.path.join(args.work, "model", "config.json")), encoding="utf-8"))
    if "phonemes" in config and "".join(config["phonemes"]) != "".join(PHONEMES):
        sys.exit("the model's phonemes differ from CtcDecoder.PHONEMES")
    options = ort.SessionOptions()
    options.intra_op_num_threads = args.threads
    session = ort.InferenceSession(model, options, providers=["CPUExecutionProvider"])
    extractor = FeatureExtractor(feature_size=80)
    pad = np.zeros(6400, np.float32)
    clips = json.load(open(os.path.join(args.work, "clips.json"), encoding="utf-8"))
    out_path = os.path.join(args.work, args.out)
    heard = json.load(open(out_path, encoding="utf-8")) if os.path.exists(out_path) else {}
    probs_dir = os.path.join(args.work, "logprobs")
    os.makedirs(probs_dir, exist_ok=True)

    def hear_piece(x):
        mel = extractor(np.concatenate([pad, x, pad]), padding=0)
        mel = mel[:, : min(3000, mel.shape[1] // 2 * 2)]
        if mel.shape[1] == 0:
            return "", None
        lp = session.run(None, {"mel": mel[None].astype(np.float32), "riwaya": np.array([0], np.int64)})[0][0]
        out, prev = [], 0
        for i in lp.argmax(-1):
            if i != prev and i != 0:
                out.append(PHONEMES[i - 1])
            prev = i
        return "".join(out), lp

    done = 0
    for clip in clips:
        if clip["id"] in heard:
            continue
        x, sr = sf.read(os.path.join(args.work, clip["wav"]), dtype="float32")
        if x.ndim > 1:
            x = x.mean(axis=1)
        script, probs = "", []
        for a, b in silence_split(x):
            for k in range(a, b, 28 * SR):
                text, lp = hear_piece(x[k: min(b, k + 28 * SR)])
                script = ref.collapse(script + text)
                if lp is not None:
                    probs.append(lp.astype(np.float16))
        frames = np.sqrt(np.mean(x[: len(x) // 320 * 320].reshape(-1, 320).astype(np.float64) ** 2, axis=1)) if len(x) >= 320 else np.array([0.0])
        noise, voice = np.percentile(frames, 10), np.percentile(frames, 90)
        heard[clip["id"]] = {
            "heard": script, "seconds": round(len(x) / SR, 2),
            "snr_db": round(float(20 * np.log10((voice + 1e-9) / (noise + 1e-9))), 1),
            "peak": round(float(np.abs(x).max()) if len(x) else 0.0, 3),
        }
        if probs:
            np.save(os.path.join(probs_dir, clip["id"] + ".npy"), np.concatenate(probs))
        done += 1
        if done % 200 == 0:
            print(done, "heard", flush=True)
            json.dump(heard, open(out_path, "w", encoding="utf-8"), ensure_ascii=False)
    json.dump(heard, open(out_path, "w", encoding="utf-8"), ensure_ascii=False)
    print("heard: %d clips" % len(heard))


# ------------------------------------------------------------------------------------------------------------- judge (Kotlin port)

TUNED_THRESHOLD = 0.44
REPEAT_MAX = 4


def judge_tuned(words, heard, threshold=TUNED_THRESHOLD, tolerate_repeats=True):
    """PhoneticCheck.judge(words, heard, Options.Tuned) -> (verdicts, extras)."""
    expected, spans = ref.join(words)
    cost = ref.cost_table(expected, heard)
    end = len(expected)
    bad, ins, signs = [0] * end, [0] * (end + 1), [[] for _ in range(end + 1)]
    i, j = end, len(heard)
    while i > 0 or j > 0:
        if i > 0 and j > 0 and cost[i][j] == cost[i - 1][j - 1] + (expected[i - 1] != heard[j - 1]):
            bad[i - 1] = 1 if expected[i - 1] != heard[j - 1] else 0
            i -= 1
            j -= 1
        elif i > 0 and cost[i][j] == cost[i - 1][j] + 1:
            bad[i - 1] = 2
            i -= 1
        else:
            ins[i] += 1
            signs[i].append(heard[j - 1])
            j -= 1
    if tolerate_repeats:
        kept = list(ins)
        for k in range(len(kept)):
            count = kept[k]
            if count == 0 or count > REPEAT_MAX:
                continue
            run = "".join(reversed(signs[k]))
            before = k >= count and expected[k - count:k] == run
            after = k + count <= len(expected) and expected[k:k + count] == run
            if before or after:
                kept[k] = 0
        ins = kept
    return ref.verdicts_of(spans, bad, ins, end, threshold, ref.EXTRA_MIN)


# ---------------------------------------------------------------------------------------------------------------------- score

def pct(a, b):
    return "%5.1f %%" % (100.0 * a / b) if b else "   —   "


PHONEME_CLASS = {c: i + 1 for i, c in enumerate(PHONEMES)}


def labels_of(words):
    return [[PHONEME_CLASS[c] for c in w if c in PHONEME_CLASS] if w != "-" else [] for w in words]


def make_judge(args):
    """(clip, heard entry, words) -> (verdicts, extras) by the chosen method."""
    if args.method == "greedy":
        return lambda clip, h, words: judge_tuned(words, h["heard"])
    import numpy as np
    import voice_align_ref as align_ref
    params = align_ref.Params(**{k: float(v) for k, v in (kv.split("=") for kv in args.params.split(",") if kv)})
    cache = {}

    def judge(clip, h, words):
        if clip["id"] not in cache:
            path = os.path.join(args.work, "logprobs", clip["id"] + ".npy")
            cache[clip["id"]] = np.load(path).astype(np.float32) if os.path.exists(path) else np.zeros((0, 43), np.float32)
        lp = cache[clip["id"]]
        if len(lp) == 0:
            return [ref.MISSED] * len(words), []
        result = align_ref.align(lp, labels_of(words), params)
        return result.verdicts, result.extras
    return judge


def damage_test(args, rows, judge, phonetics):
    """Correct recitations against a damaged text: a word put in that was not read (-> missed), a word changed to another one
    (-> replaced), a word taken out (-> extra). The audio is real; only the expected text is changed, so the truth is known."""
    import random
    pool = [w for ws in phonetics.values() if ws for w in ws if w != "-" and len(w) >= 2]

    def donor(rng, near, low=0.0, high=0.5):
        for _ in range(2000):
            w = rng.choice(pool)
            if w != near and abs(len(w) - len(near)) <= 2 and low <= difflib.SequenceMatcher(None, w, near).ratio() < high:
                return w
        return None

    found = collections.Counter()
    total = collections.Counter()
    false_other = collections.Counter()
    words_other = collections.Counter()
    for clip, h, words, _, _ in rows:
        if clip["label"] != "correct" or len(words) < 2:
            continue
        rng = random.Random(clip["id"])
        group = clip["set"]
        cases = []
        i = rng.randrange(len(words))
        cases.append(("replaced", words[:i] + [donor(rng, words[i]) or "-"] + words[i + 1:], i))
        i = rng.randrange(len(words))
        similar = donor(rng, words[i], 0.5, 0.8) if len(words[i]) >= 3 else None
        if similar:
            # A near word (half to four fifths of the signs alike): the mistakes a learner really makes.
            cases.append(("replaced by a near word", words[:i] + [similar] + words[i + 1:], i))
        i = rng.randrange(len(words) + 1)
        cases.append(("missed", words[:i] + [donor(rng, words[min(i, len(words) - 1)]) or "-"] + words[i:], i))
        if len(words) >= 3:
            i = rng.randrange(1, len(words) - 1)
            cases.append(("extra", words[:i] + words[i + 1:], i))
        for kind, damaged, at in cases:
            verdicts, extras = judge(clip, h, damaged)
            verdicts = [ref.OK if v == "unsure" else v for v in verdicts]
            if kind == "extra":
                hit = any(gap in (at, at) for gap, _ in extras) or any(
                    verdicts[k] != ref.OK for k in (at - 1, at) if 0 <= k < len(verdicts))
                near = {at - 1, at}
            else:
                hit = verdicts[at] != ref.OK
                near = {at}
            for key in (kind, kind + " / " + group):
                total[key] += 1
                found[key] += hit
            other = [k for k in range(len(verdicts)) if k not in near]
            false_other[kind] += sum(verdicts[k] != ref.OK for k in other)
            words_other[kind] += len(other)
    print("\nDAMAGED TEXT ON CORRECT RECITATIONS (found: the damaged place is flagged; other: false errors on the rest, per 100 words)\n")
    for key in sorted(total):
        extra = ""
        if key in false_other:
            extra = "   other: %.1f" % (100.0 * false_other[key] / max(1, words_other[key]))
        print("%-26s %6d  %s%s" % (key, total[key], pct(found[key], total[key]), extra))


def cmd_score(args):
    phonetics = load_phonetics()
    clips = json.load(open(os.path.join(args.work, "clips.json"), encoding="utf-8"))
    heard = json.load(open(os.path.join(args.work, args.heard), encoding="utf-8"))
    judge = make_judge(args)
    rows = []
    mismatches = 0
    unsure = 0
    if args.sets:
        clips = [c for c in clips if c["set"] in args.sets.split(",")]
    for clip in clips:
        h = heard.get(clip["id"])
        if h is None:
            continue
        words, offsets = passage_words(phonetics, clip)
        verdicts, extras = judge(clip, h, words)
        unsure += verdicts.count("unsure")
        verdicts = [ref.OK if v == "unsure" else v for v in verdicts]
        if args.method == "greedy":
            ref_verdicts, ref_extras = judge_tuned(words, h["heard"], ref.THRESHOLD, tolerate_repeats=False)
            if (ref_verdicts, ref_extras) != ref.judge(words, h["heard"]):
                mismatches += 1
        clip["offsets"] = offsets
        rows.append((clip, h, words, verdicts, extras))
    if mismatches:
        print("WARNING: the port disagrees with voice_phonetic_ref.py on %d clips" % mismatches)
    print("method: %s; %d words were 'unsure' (shown as read)" % (args.method, unsure))
    if args.damage:
        damage_test(args, rows, judge, phonetics)
        return

    def group_of(clip, h):
        groups = ["all", "set:" + clip["set"]]
        if clip["set"] != "retasy":
            groups.append("all without retasy (model never saw these)")
        if clip["gender"] in ("male", "female"):
            groups.append("gender:" + clip["gender"])
        if clip["expert"]:
            groups.append("expert labels")
        groups.append("snr:" + ("< 20 dB" if h["snr_db"] < 20 else "20–35 dB" if h["snr_db"] < 35 else "≥ 35 dB"))
        groups.append("quiet (peak < 0.1)" if h["peak"] < 0.1 else "normal level")
        groups.append("words:" + ("1–3" if len(words) <= 3 else "4–8" if len(words) <= 8 else "9+"))
        return groups

    # 1. Correct recitations: how many words are accepted, how many false errors.
    stats = collections.defaultdict(lambda: collections.Counter())
    for clip, h, words, verdicts, extras in rows:
        if clip["label"] == "unreviewed":
            groups = ["sobolev: unreviewed (no labels, mostly correct)"]
        elif clip["label"] != "correct":
            continue
        else:
            groups = group_of(clip, h)
        for g in groups:
            s = stats[g]
            s["clips"] += 1
            s["words"] += len(verdicts)
            s["ok"] += sum(v == ref.OK for v in verdicts)
            s["missed"] += sum(v == ref.MISSED for v in verdicts)
            s["replaced"] += sum(v == ref.REPLACED for v in verdicts)
            # Foreign sounds before the first word are mostly the isti'adha or the bismillah (the app puts those aside when it
            # finds the place): counted apart, not as false errors.
            lead = sum(1 for gap, _ in extras if gap == 0)
            s["lead"] += lead
            s["extras"] += len(extras) - lead
            s["false"] += sum(v != ref.OK for v in verdicts) + len(extras) - lead
            s["clean"] += all(v == ref.OK for v in verdicts) and len(extras) == lead
            s["empty"] += not h["heard"]
    print("\n1. CORRECT RECITATIONS (target: words accepted ≥ 97 %, false errors < 0.1 per clip)\n")
    print("%-46s %6s %7s %9s %10s %9s %9s %8s" % ("group", "clips", "words", "accepted", "false/clip", "per 100 w", "clean", "nothing"))
    order = sorted(stats, key=lambda g: (g != "all", not g.startswith("all"), g))
    for g in order:
        s = stats[g]
        if s["clips"] < 5:
            continue
        print("%-46s %6d %7d %9s %10.2f %9.1f %9s %8s" % (g, s["clips"], s["words"], pct(s["ok"], s["words"]), s["false"] / s["clips"],
                                                           100.0 * s["false"] / max(1, s["words"]), pct(s["clean"], s["clips"]),
                                                           pct(s["empty"], s["clips"])))
    s = stats["all"]
    print("\n   of the false errors: missed %d, replaced %d, extra %d; apart: %d clips with sounds before the first word" % (
        s["missed"], s["replaced"], s["extras"], s["lead"]))

    # 2. Recitations with mistakes.
    print("\n2. RECITATIONS WITH MISTAKES (target: found ≥ 90 %)\n")
    found = collections.Counter()
    total = collections.Counter()
    for clip, h, words, verdicts, extras in rows:
        label = clip["label"]
        flagged = sum(v != ref.OK for v in verdicts) + sum(1 for gap, _ in extras if gap > 0)
        if label == "word_error" and clip.get("wrong_words"):
            # Our words are the phonetic ones; the labelled index is of the Uthmani words: allow one word either side.
            for ayah, index, count, kind in clip["wrong_words"]:
                own = len(phonetics[(clip["surah"], ayah)])
                at = clip["offsets"][ayah] + int(round(index * own / max(1, count)))
                key = ("sobolev: wrong word (Wording), flagged ±1 word" if kind == "word" else
                       "sobolev: one wrong letter or vowel (not our aim yet)")
                total[key] += 1
                found[key] += any(
                    verdicts[k] != ref.OK for k in range(max(0, at - 1), min(len(verdicts), at + 2)))
        elif label == "not_match_aya":
            total["retasy: another ayah read (half the words flagged)"] += 1
            found["retasy: another ayah read (half the words flagged)"] += flagged >= len(verdicts) / 2
        elif label == "in_complete":
            total["retasy: ayah not finished (a word missed)"] += 1
            found["retasy: ayah not finished (a word missed)"] += any(v == ref.MISSED for v in verdicts)
        elif label == "in_correct":
            total["retasy: wrong vowels (any word flagged; not our aim)"] += 1
            found["retasy: wrong vowels (any word flagged; not our aim)"] += flagged > 0
        elif label == "tajweed":
            key = "%s: tajweed only (any word flagged = false alarm)" % clip["set"]
            total[key] += 1
            found[key] += flagged > 0
    for key in sorted(total):
        print("%-58s %6d  %s" % (key, total[key], pct(found[key], total[key])))

    # 3. The worst words: where the false errors are.
    if args.worst:
        print("\n3. WORDS MOST OFTEN FLAGGED IN CORRECT RECITATIONS\n")
        counter = collections.Counter()
        seen = collections.Counter()
        for clip, h, words, verdicts, extras in rows:
            if clip["label"] != "correct":
                continue
            starts = sorted(clip["offsets"].items(), key=lambda item: item[1])
            for k, v in enumerate(verdicts):
                ayah, offset = [item for item in starts if item[1] <= k][-1]
                key = (clip["surah"], ayah, k - offset)
                seen[key] += 1
                if v != ref.OK:
                    counter[key] += 1
        for key, n in counter.most_common(args.worst):
            s, a, k = key
            print("%3d:%-3d word %-2d %-14s flagged %3d of %3d" % (s, a, k + 1, phonetics[(s, a)][k], n, seen[key]))

    print("\nclips scored: %d (labels: %s)" % (len(rows), dict(collections.Counter(c["label"] for c, *_ in rows))))


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    sub = parser.add_subparsers(dest="cmd", required=True)
    p = sub.add_parser("fetch")
    p.add_argument("--work", required=True)
    p.add_argument("--sets", default="ikhlas,sobolev,retasy")
    p = sub.add_parser("hear")
    p.add_argument("--work", required=True)
    p.add_argument("--model", help="an onnx file (default: tajweed-v2 int8, downloaded)")
    p.add_argument("--out", default="heard.json")
    p.add_argument("--threads", type=int, default=4)
    p = sub.add_parser("score")
    p.add_argument("--work", required=True)
    p.add_argument("--heard", default="heard.json")
    p.add_argument("--worst", type=int, default=15)
    p.add_argument("--method", choices=["greedy", "align"], default="greedy")
    p.add_argument("--params", default="", help="align: Params overrides, e.g. ok_loss=1.0,filler=4")
    p.add_argument("--damage", action="store_true", help="the damaged-text test instead of the tables")
    p.add_argument("--sets", default="", help="score only these sets (comma separated)")
    args = parser.parse_args()
    {"fetch": cmd_fetch, "hear": cmd_hear, "score": cmd_score}[args.cmd](args)


if __name__ == "__main__":
    main()
