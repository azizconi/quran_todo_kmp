import json
import re
import sys
import tempfile
import unittest
import zipfile
from pathlib import Path
from types import SimpleNamespace
from unittest import mock

sys.path.insert(0, str(Path(__file__).resolve().parent))
import generate as g  # noqa: E402


class TextTests(unittest.TestCase):
    def test_footnote_and_brackets(self):
        self.assertEqual(g.clean_text("Милующего[1]."), "Милующего.")
        self.assertEqual(g.clean_text("гнев [2] , и"), "гнев, и")
        self.assertEqual(g.clean_text("пал [Твой] гнев"), "пал Твой гнев")
        self.assertEqual(g.clean_text("Или [их притча] подобна[3] дождю[4]."), "Или их притча подобна дождю.")
        self.assertEqual(g.clean_text("  a   b "), "a b")

    def test_lexicon(self):
        rules = g.load_lexicon(Path(__file__).parent / "lexicon_ru.json")
        out = g.apply_lexicon("Аллах и Аллаху, аят, сура.", rules)
        self.assertIn("Алла́х", out)
        self.assertIn("Алла́ху", out)
        self.assertIn("ая́т", out)
        self.assertIn("су́ра", out)
        self.assertEqual(g.apply_lexicon("x", []), "x")
        self.assertEqual(g.tts_text("Аллах[1]", rules), "Алла́х")

    def test_lexicon_order_and_comments(self):
        with tempfile.TemporaryDirectory() as d:
            p = Path(d) / "l.json"
            p.write_text(json.dumps(["comment", ["a", "b"], ["b", "c"]]))
            self.assertEqual(g.apply_lexicon("a", g.load_lexicon(p)), "c")
        self.assertEqual(g.load_lexicon(Path("/nonexistent.json")), [])


class ArgTests(unittest.TestCase):
    def test_surahs(self):
        self.assertEqual(g.parse_surahs("1,112-114"), [1, 112, 113, 114])
        self.assertEqual(g.parse_surahs("3,1,3"), [1, 3])
        self.assertEqual(len(g.parse_surahs(None)), 114)
        for bad in ("0", "115", "5-2", "x", "1-"):
            with self.assertRaises(ValueError):
                g.parse_surahs(bad)

    def test_naming(self):
        self.assertEqual(g.ayah_filename(1, 1), "001001.mp3")
        self.assertEqual(g.ayah_filename(114, 6), "114006.mp3")
        self.assertEqual(g.voice_slug({"voice_id": "gJEfHTTiifXEDmO687lC"}), "gjefhtti")
        self.assertEqual(g.voice_slug({"voice_id": "x", "voice_slug": "Anna"}), "anna")

    def test_ayah_counts(self):
        self.assertEqual(len(g.AYAH_COUNTS), 114)
        self.assertEqual(sum(g.AYAH_COUNTS), 6236)

    def test_counts_match_bundled_data(self):
        cfg = g.load_config()
        try:
            _c, texts, _r = g.load_edition(cfg, "ru")
        except FileNotFoundError:
            self.skipTest("translations not found")
        self.assertEqual(len(texts), 6236)
        for s in (1, 2, 114):
            self.assertIn((s, g.AYAH_COUNTS[s - 1]), texts)


class FakeTexts:
    TEXTS = {(1, 1): "Один[1].", (1, 2): "Два [Твой].", (1, 3): "Три."}


def make_cfg(model="eleven_multilingual_v2"):
    return {"file": "x.tsvgz", "voice_id": "VOICEID123", "model_id": model, "language_code": "ru",
            "voice_settings": {"stability": 0.6}}


class GenerateTests(unittest.TestCase):
    def run_generate(self, out, budget=None, model="eleven_multilingual_v2", post=None):
        cfg = {"output_format": "mp3_44100_64", "editions": {"ru": make_cfg(model)}}
        args = SimpleNamespace(config=None, translations_dir=None, lang="ru", surahs="1", out=out,
                               budget_chars=budget, dry_run=False, output_format=None)
        calls = []

        def fake_post(url, headers, payload, timeout=120):
            calls.append(payload)
            return 200, b"MP3DATA"

        with mock.patch.object(g, "load_config", return_value=cfg), \
             mock.patch.object(g, "load_edition", return_value=(cfg["editions"]["ru"], FakeTexts.TEXTS, [])), \
             mock.patch.object(g, "http_post", post or fake_post), \
             mock.patch.dict("os.environ", {"ELEVENLABS_API_KEY": "secret-key"}):
            rc = g.cmd_generate(args)
        return rc, calls

    def test_generate_and_resume(self):
        with tempfile.TemporaryDirectory() as d:
            rc, calls = self.run_generate(d)
            self.assertEqual(rc, 0)
            self.assertEqual(len(calls), 3)
            self.assertTrue((Path(d) / "ru" / "voiceid1" / "001002.mp3").exists())
            self.assertEqual(calls[1]["text"], "Два Твой.")
            self.assertEqual(calls[1]["previous_text"], "Один.")
            self.assertEqual(calls[1]["next_text"], "Три.")
            self.assertNotIn("previous_text", calls[0])
            rc, calls = self.run_generate(d)  # resumable: nothing new
            self.assertEqual(calls, [])

    def test_budget_guard(self):
        with tempfile.TemporaryDirectory() as d:
            # "Один." = 5 chars, "Два Твой." = 9; budget 10 allows only the first
            rc, calls = self.run_generate(d, budget=10)
            self.assertEqual(len(calls), 1)
            self.assertTrue((Path(d) / "ru" / "voiceid1" / "001001.mp3").exists())
            self.assertFalse((Path(d) / "ru" / "voiceid1" / "001002.mp3").exists())

    def test_v3_has_no_context(self):
        with tempfile.TemporaryDirectory() as d:
            _rc, calls = self.run_generate(d, model="eleven_v3")
            self.assertTrue(all("previous_text" not in c for c in calls))

    def test_context_rejected_retries_without(self):
        seen = []

        def post(url, headers, payload, timeout=120):
            seen.append(dict(payload))
            if "previous_text" in payload or "next_text" in payload:
                raise g.ApiError(400, "unsupported")
            return 200, b"X"

        with tempfile.TemporaryDirectory() as d:
            rc, _ = self.run_generate(d, post=post)
            self.assertEqual(rc, 0)
            # first ayah has next_text -> rejected once, then context is off for the rest
            self.assertEqual(sum(1 for p in seen if "next_text" in p or "previous_text" in p), 1)

    def test_retry_429(self):
        n = {"i": 0}

        def post(url, headers, payload, timeout=120):
            n["i"] += 1
            if n["i"] < 3:
                raise g.ApiError(429, "slow down")
            return 200, b"OK"

        state = {"context": False}
        out = g.synthesize(make_cfg(), "mp3_44100_64", "k", "t", None, None, state, post=post, sleep=lambda s: None)
        self.assertEqual(out, b"OK")
        self.assertEqual(n["i"], 3)

    def test_no_retry_on_401(self):
        def post(url, headers, payload, timeout=120):
            raise g.ApiError(401, "bad key")
        with self.assertRaises(g.ApiError):
            g.synthesize(make_cfg(), "f", "k", "t", None, None, {"context": False}, post=post, sleep=lambda s: None)

    def test_dry_run_needs_no_key(self):
        cfg = {"editions": {"ru": make_cfg()}}
        args = SimpleNamespace(config=None, translations_dir=None, lang="ru", surahs="1", out="/nonexistent-out",
                               budget_chars=None, dry_run=True, output_format=None)
        with mock.patch.object(g, "load_config", return_value=cfg), \
             mock.patch.object(g, "load_edition", return_value=(cfg["editions"]["ru"], FakeTexts.TEXTS, [])), \
             mock.patch.dict("os.environ", {}, clear=True), \
             mock.patch.object(g, "http_post", side_effect=AssertionError("network")):
            self.assertEqual(g.cmd_generate(args), 0)
        self.assertFalse(Path("/nonexistent-out").exists())


class PackManifestTests(unittest.TestCase):
    def test_manifest_pack_check(self):
        cfg = {"output_format": "mp3_44100_64", "editions": {"ru": make_cfg()}}
        with tempfile.TemporaryDirectory() as d, \
             mock.patch.object(g, "load_config", return_value=cfg), \
             mock.patch.object(g, "load_edition", return_value=(cfg["editions"]["ru"], FakeTexts.TEXTS, [])), \
             mock.patch.object(g, "probe_duration", return_value=None):
            base = Path(d) / "ru" / "voiceid1"
            base.mkdir(parents=True)
            (base / "001001.mp3").write_bytes(b"a" * 10)
            (base / "001002.mp3").write_bytes(b"b" * 30)
            ns = SimpleNamespace(config=None, translations_dir=None, lang="ru", dir=d, surahs="1", min_chars=1)
            self.assertEqual(g.cmd_manifest(ns), 0)
            m = json.loads((base / "manifest.json").read_text())
            self.assertEqual(m["totals"]["ayahs"], 2)
            self.assertEqual(m["totals"]["bytes"], 40)
            self.assertEqual(m["surahs"]["001"]["ayahs"], 2)
            self.assertIsNone(m["ayahs"]["1:1"]["duration"])
            self.assertEqual(len(m["ayahs"]["1:1"]["sha256"]), 64)
            self.assertEqual(g.cmd_pack(ns), 0)
            z = Path(d) / "dist" / "ru-voiceid1-001.zip"
            with zipfile.ZipFile(z) as zf:
                self.assertEqual(sorted(zf.namelist()), ["001.json", "001001.mp3", "001002.mp3"])
                self.assertTrue(all(i.compress_type == zipfile.ZIP_STORED for i in zf.infolist()))
            idx = json.loads((Path(d) / "dist" / "index-ru-voiceid1.json").read_text())
            self.assertEqual(idx["zips"][0]["bytes"], z.stat().st_size)
            # check: ayah 3 is missing -> exit code 2
            self.assertEqual(g.cmd_check(ns), 2)
            rep = json.loads((base / "qa_report.json").read_text())
            self.assertEqual(rep["missing"], ["1:3"])


if __name__ == "__main__":
    unittest.main()
