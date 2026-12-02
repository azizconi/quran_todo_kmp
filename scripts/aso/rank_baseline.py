#!/usr/bin/env python3
"""App Store search positions of Quran Hifz (ASO_PLAN.md §7).

Uses Apple's public iTunes Search API (no account, no personal data). Its order is close to, but not exactly,
what the App Store app shows, so compare runs of this script with each other, not with a phone.

Usage: python3 scripts/aso/rank_baseline.py [out.md]
Writes a Markdown table (default docs/redesign/aso/ranks_<date>.md). "—" means not in the top 200.
"""
import datetime
import json
import sys
import time
import urllib.parse
import urllib.request
from pathlib import Path

BUNDLE = "tj.app.quran-todo"
COMMON = ["quran", "koran", "quran hifz", "memorize quran", "quran memorization", "hifz", "hafiz", "tajweed",
          "juz amma", "mushaf"]
LOCAL = {
    "us": [],
    "gb": [],
    "ru": ["коран", "коран наизусть", "хифз", "таджвид", "куран"],
    "tr": ["kuran", "kuran ezberleme", "hafızlık", "kuranı kerim"],
    "uz": ["qur'on", "коран"],
    "tj": ["коран", "куръон"],
    "kz": ["коран", "коран наизусть"],
    "de": ["koran lernen"],
    "fr": ["coran"],
    "sa": ["القرآن", "حفظ القرآن", "تحفيظ"],
    "id": ["al quran", "hafalan quran"],
    "my": ["al quran", "hafazan"],
}


def search(term, country):
    url = "https://itunes.apple.com/search?" + urllib.parse.urlencode(
        {"term": term, "country": country, "entity": "software", "limit": 200})
    req = urllib.request.Request(url, headers={"User-Agent": "aso-rank-check/1.0"})
    for attempt in range(3):
        try:
            with urllib.request.urlopen(req, timeout=30) as r:
                return json.load(r)["results"]
        except Exception as e:  # rate limit (403/429) or network: wait and retry
            if attempt == 2:
                raise
            time.sleep(20)


def main():
    out = Path(sys.argv[1]) if len(sys.argv) > 1 else Path(
        f"docs/redesign/aso/ranks_{datetime.date.today().isoformat()}.md")
    rows = []
    for country, local in LOCAL.items():
        for term in COMMON + local:
            results = search(term, country)
            pos = next((i + 1 for i, a in enumerate(results) if a.get("bundleId") == BUNDLE), None)
            rows.append((country, term, pos, len(results)))
            print(f"{country} {term!r}: {pos or '—'} / {len(results)}", flush=True)
            time.sleep(3.2)  # the API allows about 20 calls a minute
    out.parent.mkdir(parents=True, exist_ok=True)
    found = sum(1 for r in rows if r[2])
    lines = [f"# App Store: позиции Quran Hifz, {datetime.date.today().isoformat()}", "",
             "Источник: iTunes Search API (`scripts/aso/rank_baseline.py`), топ-200. «—» — нет в топ-200.",
             f"Найдено в {found} из {len(rows)} запросов.", "",
             "| Страна | Запрос | Позиция |", "|---|---|---|"]
    lines += [f"| {c} | {t} | {p or '—'} |" for c, t, p, _ in rows]
    out.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print("written", out)


if __name__ == "__main__":
    main()
