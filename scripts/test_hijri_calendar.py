#!/usr/bin/env python3
"""Tests of scripts/hijri_calendar.py against saved Aladhan responses (scripts/fixtures/aladhan). No network.

  python3 scripts/test_hijri_calendar.py
"""
import datetime as dt
import json
import os
import shutil
import sys
import tempfile
import unittest

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import hijri_calendar as hc  # noqa: E402

FIXTURES = os.path.join(HERE, "fixtures", "aladhan")
TODAY = dt.date(2026, 11, 26)
NOW = dt.datetime(2026, 11, 26, 3, 0, 0, tzinfo=dt.timezone.utc)
NO_OVERRIDES = os.path.join(tempfile.gettempdir(), "no-such-hijri-overrides.json")


class BuildTest(unittest.TestCase):
    def build(self, fixtures=FIXTURES, overrides=NO_OVERRIDES):
        return hc.build(TODAY, NOW, fixtures, overrides)

    def test_file_has_groups_countries_and_two_years(self):
        result = self.build()
        self.assertEqual(result["version"], 1)
        self.assertEqual(result["generatedAt"], "2026-11-26T03:00:00Z")
        self.assertEqual(set(result["groups"]), {"SA", "TR", "UAQ"})
        for name, months in result["groups"].items():
            self.assertEqual(len(months), 24, name)
            self.assertIn("1448-09", months)
            self.assertIn("1449-12", months)
        for code in ("SA", "AE", "KW", "QA", "BH", "OM"):
            self.assertEqual(result["countries"][code], "SA")
        self.assertEqual(result["countries"]["TR"], "TR")
        self.assertNotIn("TJ", result["countries"])

    def test_methods_differ_where_the_fixtures_say_so(self):
        groups = self.build()["groups"]
        self.assertEqual(groups["UAQ"]["1448-09"], "2027-02-08")  # 1 Ramadan 1448
        self.assertEqual(groups["SA"]["1448-09"], "2027-02-09")
        self.assertEqual(groups["TR"]["1448-10"], "2027-03-09")
        self.assertEqual(groups["UAQ"]["1448-10"], "2027-03-10")

    def test_every_month_is_29_or_30_days(self):
        for name, months in self.build()["groups"].items():
            keys = sorted(months)
            for a, b in zip(keys, keys[1:]):
                days = (dt.date.fromisoformat(months[b]) - dt.date.fromisoformat(months[a])).days
                self.assertIn(days, (29, 30), "%s %s" % (name, a))

    def test_manual_overrides_are_merged_as_a_country_group(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = os.path.join(tmp, "overrides.json")
            with open(path, "w") as f:
                json.dump({"countries": {"tj": {"1448-09": "2027-02-09", "1448-10": "2027-03-10"}}}, f)
            result = self.build(overrides=path)
        self.assertEqual(result["countries"]["TJ"], "TJ")
        self.assertEqual(result["groups"]["TJ"]["1448-09"], "2027-02-09")
        self.assertEqual(result["groups"]["TJ"]["1448-08"], result["groups"]["UAQ"]["1448-08"])

    def test_override_that_breaks_a_month_length_is_refused(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = os.path.join(tmp, "overrides.json")
            with open(path, "w") as f:
                json.dump({"countries": {"TJ": {"1448-09": "2027-02-10"}}}, f)  # 1448-08 would have 31 days
            with self.assertRaises(hc.CalendarError):
                self.build(overrides=path)

    def test_empty_overrides_file_of_the_repo_is_valid(self):
        result = self.build(overrides=hc.DEFAULT_OVERRIDES)
        self.assertEqual(set(result["groups"]), {"SA", "TR", "UAQ"})


class ValidationTest(unittest.TestCase):
    def copy_fixtures(self):
        tmp = tempfile.mkdtemp()
        self.addCleanup(shutil.rmtree, tmp, True)
        target = os.path.join(tmp, "aladhan")
        shutil.copytree(FIXTURES, target)
        return target

    def edit(self, folder, name, change):
        path = os.path.join(folder, name)
        with open(path) as f:
            payload = json.load(f)
        change(payload)
        with open(path, "w") as f:
            json.dump(payload, f)

    def build(self, folder):
        return hc.build(TODAY, NOW, folder, NO_OVERRIDES)

    def test_empty_response_fails(self):
        folder = self.copy_fixtures()
        self.edit(folder, "HJCoSA_1448_05.json", lambda p: p.update(data=[]))
        with self.assertRaises(hc.CalendarError):
            self.build(folder)

    def test_error_code_fails(self):
        folder = self.copy_fixtures()
        self.edit(folder, "UAQ_1448_05.json", lambda p: p.update(code=500, status="ERROR"))
        with self.assertRaises(hc.CalendarError):
            self.build(folder)

    def test_missing_month_of_the_current_year_fails(self):
        folder = self.copy_fixtures()
        os.remove(os.path.join(folder, "DIYANET_1448_03.json"))
        with self.assertRaises(hc.CalendarError):
            self.build(folder)

    def test_next_year_may_stop_early(self):
        # Aladhan answers 500 for DIYANET from 1449-08 on (the published Turkish tables end there).
        folder = self.copy_fixtures()
        for month in range(8, 13):
            self.edit(folder, "DIYANET_1449_%02d.json" % month, lambda p: p.update(code=500, status="SERVER_ERROR", data="x"))
        turkey = self.build(folder)["groups"]["TR"]
        self.assertIn("1449-07", turkey)
        self.assertNotIn("1449-08", turkey)
        self.assertNotIn("1449-12", turkey)
        self.assertIn("1448-12", turkey)

    def test_next_year_keeps_only_the_months_before_a_gap(self):
        folder = self.copy_fixtures()
        os.remove(os.path.join(folder, "HJCoSA_1449_03.json"))
        gulf = self.build(folder)["groups"]["SA"]
        self.assertIn("1449-02", gulf)
        self.assertNotIn("1449-04", gulf)

    def test_month_of_the_wrong_length_fails(self):
        folder = self.copy_fixtures()

        def move_a_month(payload):
            for entry in payload["data"]:
                civil = dt.datetime.strptime(entry["gregorian"]["date"], "%d-%m-%Y") + dt.timedelta(days=1)
                entry["gregorian"]["date"] = civil.strftime("%d-%m-%Y")

        # The Turkish 1448-04 moves a day later, so 1448-03 becomes 31 days long.
        self.edit(folder, "DIYANET_1448_04.json", move_a_month)
        with self.assertRaises(hc.CalendarError):
            self.build(folder)

    def test_more_than_two_days_from_umm_al_qura_fails(self):
        folder = self.copy_fixtures()

        def move_all(payload):
            for entry in payload["data"]:
                civil = dt.datetime.strptime(entry["gregorian"]["date"], "%d-%m-%Y") + dt.timedelta(days=3)
                entry["gregorian"]["date"] = civil.strftime("%d-%m-%Y")

        # A whole group shifted by 3 days keeps every month length valid but is far from the reference.
        for year in (1448, 1449):
            for month in range(1, 13):
                self.edit(folder, "HJCoSA_%d_%02d.json" % (year, month), move_all)
        with self.assertRaises(hc.CalendarError) as caught:
            self.build(folder)
        self.assertIn("UAQ says", str(caught.exception))

    def test_wrong_hijri_month_in_response_fails(self):
        folder = self.copy_fixtures()

        def wrong(payload):
            payload["data"][0]["hijri"]["date"] = "01-10-1448"

        self.edit(folder, "UAQ_1448_09.json", wrong)
        with self.assertRaises(hc.CalendarError):
            self.build(folder)

    def test_failed_run_writes_no_file_and_exits_non_zero(self):
        folder = self.copy_fixtures()
        os.remove(os.path.join(folder, "UAQ_1448_01.json"))
        with tempfile.TemporaryDirectory() as tmp:
            out = os.path.join(tmp, "calendar.json")
            code = hc.main(["--fixtures", folder, "--today", "2026-11-26", "--out", out, "--overrides", NO_OVERRIDES])
            self.assertEqual(code, 1)
            self.assertFalse(os.path.exists(out))

    def test_good_run_writes_the_file_and_exits_zero(self):
        with tempfile.TemporaryDirectory() as tmp:
            out = os.path.join(tmp, "calendar.json")
            code = hc.main(["--fixtures", FIXTURES, "--today", "2026-11-26", "--now", "2026-11-26T03:00:00Z", "--out", out,
                            "--overrides", NO_OVERRIDES])
            self.assertEqual(code, 0)
            with open(out) as f:
                self.assertEqual(json.load(f)["generatedAt"], "2026-11-26T03:00:00Z")


class ArithmeticTest(unittest.TestCase):
    def test_tabular_calendar_knows_ramadan_1448(self):
        self.assertEqual(hc.tabular_hijri(dt.date(2027, 2, 8)), (1448, 9, 1))
        self.assertEqual(hc.tabular_month_start(1448, 9), dt.date(2027, 2, 8))

    def test_hijri_years_of_today(self):
        self.assertEqual(hc.hijri_years(TODAY), [1448, 1449])


if __name__ == "__main__":
    unittest.main()
