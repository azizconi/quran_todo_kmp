#!/usr/bin/env python3
"""Builds calendar.json: the first civil day of every Hijri month, per country group, for the current and the next Hijri year.

Source: the Aladhan API `hToGCalendar` (https://aladhan.com/islamic-calendar-api) with the calendar method of the group:
  HJCoSA   Saudi Arabia and the Gulf (group SA: SA, AE, KW, QA, BH, OM)
  DIYANET  Turkey (group TR)
  UAQ      Umm al-Qura, the default and the reference of the checks
plus the manual month starts of scripts/hijri_overrides.json (one group per country listed there).

The months of the current Hijri year are required; the next year may stop early (see fetch_group). The file is only
written when every check passes; otherwise the script exits with a non-zero status and writes nothing, so the
app keeps the last published file. Standard library only. Tests: scripts/test_hijri_calendar.py (fixtures, no network).

  python3 scripts/hijri_calendar.py --out calendar.json
  python3 scripts/hijri_calendar.py --fixtures scripts/fixtures/aladhan --today 2026-11-26 --out /tmp/calendar.json
"""
import argparse
import datetime as dt
import json
import os
import sys
import time
import urllib.error
import urllib.request

API = "https://api.aladhan.com/v1/hToGCalendar/{month}/{year}?calendarMethod={method}"

# group -> Aladhan calendar method. UAQ is the reference and is always fetched.
GROUP_METHODS = {"SA": "HJCoSA", "TR": "DIYANET", "UAQ": "UAQ"}

# group -> ISO region codes of the devices that use it. A region in no group keeps plain Umm al-Qura on the phone.
GROUP_COUNTRIES = {
    "SA": ["SA", "AE", "KW", "QA", "BH", "OM"],
    "TR": ["TR"],
}

MAX_DIFF_FROM_REFERENCE_DAYS = 2
FILE_VERSION = 1
HERE = os.path.dirname(os.path.abspath(__file__))
DEFAULT_OVERRIDES = os.path.join(HERE, "hijri_overrides.json")


class CalendarError(Exception):
    """The calendar cannot be built or does not pass validation."""


# ---------- pure arithmetic ----------

def tabular_hijri(date):
    """(year, month, day) of the arithmetical (tabular, civil epoch) Hijri calendar; within about two days of Umm al-Qura."""
    jd = date.toordinal() + 1721424.5 + 0.5  # Julian day number at noon
    jd = int(jd)
    l = jd - 1948440 + 10632
    n = (l - 1) // 10631
    l = l - 10631 * n + 354
    j = ((10985 - l) // 5316) * ((50 * l) // 17719) + (l // 5670) * ((43 * l) // 15238)
    l = l - ((30 - j) // 15) * ((17719 * j) // 50) - (j // 16) * ((15238 * j) // 43) + 29
    month = (24 * l) // 709
    day = l - (709 * month) // 24
    year = 30 * n + j - 30
    return year, month, day


def tabular_month_start(year, month):
    """First civil day of a Hijri month by the tabular calendar."""
    # Find by search around an estimate: days since 1 Muharram 1 AH are ~354.367 * (year - 1) + 29.53 * (month - 1).
    estimate = dt.date.fromordinal(int(227015 + 354.3671 * (year - 1) + 29.5306 * (month - 1)))
    for delta in range(-5, 6):
        d = estimate + dt.timedelta(days=delta)
        if tabular_hijri(d) == (year, month, 1):
            return d
    raise CalendarError("tabular month start not found for %d-%02d" % (year, month))


# ---------- fetching ----------

def fetch_month(method, year, month, fixtures_dir=None, retries=3, pause=0.3):
    """The Gregorian date of the first day of the Hijri (year, month) by the Aladhan [method]."""
    if fixtures_dir:
        path = os.path.join(fixtures_dir, "%s_%d_%02d.json" % (method, year, month))
        try:
            with open(path, "r", encoding="utf-8") as f:
                payload = json.load(f)
        except (OSError, ValueError) as e:
            raise CalendarError("fixture %s unreadable: %s" % (path, e))
        return parse_month(payload, year, month)
    url = API.format(month=month, year=year, method=method)
    last = None
    for attempt in range(retries):
        try:
            request = urllib.request.Request(url, headers={"User-Agent": "quran-hifz-calendar-bot"})
            with urllib.request.urlopen(request, timeout=30) as response:
                payload = json.load(response)
            time.sleep(pause)
            return parse_month(payload, year, month)
        except (urllib.error.URLError, OSError, ValueError, CalendarError) as e:
            last = e
            time.sleep(2 ** attempt)
    raise CalendarError("Aladhan %s %d-%02d failed: %s" % (method, year, month, last))


def parse_month(payload, year, month):
    """The first civil day from an Aladhan month response; raises CalendarError for anything unexpected."""
    if not isinstance(payload, dict) or payload.get("code") != 200:
        raise CalendarError("bad response for %d-%02d: %r" % (year, month, str(payload)[:120]))
    data = payload.get("data")
    if not isinstance(data, list) or not data:
        raise CalendarError("empty data for %d-%02d" % (year, month))
    first = data[0]
    try:
        h_day, h_month, h_year = (int(x) for x in first["hijri"]["date"].split("-"))
        g_day, g_month, g_year = (int(x) for x in first["gregorian"]["date"].split("-"))
        civil = dt.date(g_year, g_month, g_day)
    except (KeyError, ValueError, TypeError, AttributeError):
        raise CalendarError("unreadable first day for %d-%02d" % (year, month))
    if (h_year, h_month, h_day) != (year, month, 1):
        raise CalendarError("first day of %d-%02d is %r" % (year, month, first["hijri"].get("date")))
    return civil


def hijri_years(today):
    """The Hijri year of [today] and the next one."""
    year = tabular_hijri(today)[0]
    return [year, year + 1]


def month_key(year, month):
    return "%04d-%02d" % (year, month)


def fetch_group(method, years, fixtures_dir):
    """Every month of the first (current) year, which must all be there; of the later years, the months up to the first one the
    source cannot give. Some methods are published only some months ahead (DIYANET on Aladhan ends about half a year into the
    next Hijri year), and the app falls back to its own Umm al-Qura calculation after the last month in the file."""
    starts = {}
    for index, year in enumerate(years):
        for month in range(1, 13):
            try:
                starts[(year, month)] = fetch_month(method, year, month, fixtures_dir)
            except CalendarError as e:
                if index == 0:
                    raise
                print("note: %s stops before %s (%s)" % (method, month_key(year, month), e), file=sys.stderr)
                return starts
    return starts


# ---------- overrides ----------

def load_overrides(path):
    """{country: {"YYYY-MM": "YYYY-MM-DD"}} from the manual file; an absent or empty file means none."""
    if not path or not os.path.exists(path):
        return {}
    with open(path, "r", encoding="utf-8") as f:
        raw = json.load(f)
    countries = raw.get("countries", {}) if isinstance(raw, dict) else {}
    result = {}
    for code, months in countries.items():
        if not isinstance(months, dict) or len(code) != 2 or not code.isalpha():
            raise CalendarError("bad override entry for %r" % code)
        parsed = {}
        for key, value in months.items():
            y, m = key.split("-")
            parsed[(int(y), int(m))] = dt.date.fromisoformat(value)
        result[code.upper()] = parsed
    return result


# ---------- validation ----------

def validate_group(name, starts, reference):
    """Month lengths 29/30 and within two days of the UAQ reference (and the reference within two days of the tabular calendar)."""
    if not starts:
        raise CalendarError("group %s is empty" % name)
    order = sorted(starts)
    for prev, cur in zip(order, order[1:]):
        consecutive = (cur[0] * 12 + cur[1]) == (prev[0] * 12 + prev[1]) + 1
        length = (starts[cur] - starts[prev]).days
        if consecutive and length not in (29, 30):
            raise CalendarError("group %s: month %s has %d days" % (name, month_key(*prev), length))
        if not consecutive and length <= 0:
            raise CalendarError("group %s: months out of order at %s" % (name, month_key(*cur)))
    for key, civil in starts.items():
        ref = reference.get(key)
        if ref is None:
            continue
        if abs((civil - ref).days) > MAX_DIFF_FROM_REFERENCE_DAYS:
            raise CalendarError("group %s: %s starts %s, UAQ says %s" % (name, month_key(*key), civil, ref))


def validate_reference(reference):
    for key, civil in reference.items():
        try:
            tab = tabular_month_start(*key)
        except CalendarError:
            continue
        if abs((civil - tab).days) > MAX_DIFF_FROM_REFERENCE_DAYS:
            raise CalendarError("UAQ %s starts %s, the tabular calendar says %s" % (month_key(*key), civil, tab))


# ---------- build ----------

def build(today, now, fixtures_dir=None, overrides_path=DEFAULT_OVERRIDES):
    years = hijri_years(today)
    groups = {}
    for name, method in GROUP_METHODS.items():
        groups[name] = fetch_group(method, years, fixtures_dir)
    reference = groups["UAQ"]
    validate_reference(reference)

    countries = {}
    for name, codes in GROUP_COUNTRIES.items():
        for code in codes:
            countries[code] = name

    for code, months in load_overrides(overrides_path).items():
        merged = dict(reference)
        merged.update(months)
        groups[code] = merged
        countries[code] = code

    for name, starts in groups.items():
        validate_group(name, starts, reference)

    return {
        "version": FILE_VERSION,
        "generatedAt": now.strftime("%Y-%m-%dT%H:%M:%SZ"),
        "groups": {
            name: {month_key(*k): starts[k].isoformat() for k in sorted(starts)}
            for name, starts in sorted(groups.items())
        },
        "countries": dict(sorted(countries.items())),
    }


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--out", default="calendar.json")
    parser.add_argument("--overrides", default=DEFAULT_OVERRIDES)
    parser.add_argument("--fixtures", help="read saved Aladhan responses from this folder instead of the network")
    parser.add_argument("--today", help="YYYY-MM-DD, for tests")
    parser.add_argument("--now", help="ISO UTC time for generatedAt, for tests")
    args = parser.parse_args(argv)

    utc_now = dt.datetime.now(dt.timezone.utc)
    now = dt.datetime.fromisoformat(args.now.replace("Z", "+00:00")) if args.now else utc_now
    today = dt.date.fromisoformat(args.today) if args.today else utc_now.date()
    try:
        result = build(today, now, args.fixtures, args.overrides)
    except (CalendarError, OSError, ValueError) as e:
        print("calendar not updated: %s" % e, file=sys.stderr)
        return 1
    tmp = args.out + ".tmp"
    with open(tmp, "w", encoding="utf-8") as f:
        json.dump(result, f, ensure_ascii=False, indent=1, sort_keys=False)
        f.write("\n")
    os.replace(tmp, args.out)
    print("wrote %s: %d groups, %d countries" % (args.out, len(result["groups"]), len(result["countries"])))
    return 0


if __name__ == "__main__":
    sys.exit(main())
