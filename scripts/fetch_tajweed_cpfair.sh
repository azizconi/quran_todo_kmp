#!/usr/bin/env bash
# Builds composeApp/src/commonMain/composeResources/files/tajweed/cpfair-v1.tsv, the tajweed data that the iOS app bundles
# (task G of wave 2; owner decision 26.11.2026: tajweed on iOS comes from cpfair/quran-tajweed, CC BY 4.0, never from alquran.cloud).
#
# Downloads ONLY from the official repository https://github.com/cpfair/quran-tajweed (pinned commit; no mirrors):
#   1. output/tajweed.hafs.uthmani-pause-sajdah.json                 (the data, CC BY 4.0)
#   2. the file quran-uthmani.txt attached to the README of the repository (Tanzil text of April 2017: the offsets of the data refer to it)
# checks the SHA-256 of both, then runs the Kotlin test CpfairTajweedBuild, which converts them, writes the bundled file, and checks that
# the rules reach the bundled Tanzil text (it fails below 99.5 %). Nothing downloaded is executed.
#
# Usage: scripts/fetch_tajweed_cpfair.sh        (set QH_CPFAIR_CACHE to keep the downloads elsewhere)
set -euo pipefail

COMMIT="496f71cd191da00fa2a37ded79dbbddb033bb0ad"   # master of cpfair/quran-tajweed, 2021-10-12 (the project is not maintained)
JSON_URL="https://raw.githubusercontent.com/cpfair/quran-tajweed/${COMMIT}/output/tajweed.hafs.uthmani-pause-sajdah.json"
JSON_SHA256="151d616ad37a4cc21a80f20d5e1104c5b408375107ddd4d71247dea4c05ebf67"
TEXT_URL="https://github.com/cpfair/quran-tajweed/files/7281388/quran-uthmani.txt"
TEXT_SHA256="abe6447a5d29bb126383ba9120628060cf96dc9ef5b402a506fc251f6ed0b9a2"

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
CACHE="${QH_CPFAIR_CACHE:-$HOME/Library/Caches/quran-hifz/cpfair-tajweed/${COMMIT}}"
OUT="$ROOT/composeApp/src/commonMain/composeResources/files/tajweed/cpfair-v1.tsv"

sha256() { shasum -a 256 "$1" | awk '{print $1}'; }

fetch() { # url, file, expected sha256
  local url="$1" file="$2" expected="$3"
  if [ ! -f "$file" ]; then
    echo "Downloading $url"
    curl -fsSL --retry 3 -o "$file.part" "$url"
    mv "$file.part" "$file"
  fi
  local actual
  actual="$(sha256 "$file")"
  if [ "$actual" != "$expected" ]; then
    echo "SHA-256 mismatch for $file (got $actual) - refusing to use it." >&2
    rm -f "$file"
    exit 1
  fi
  echo "SHA-256 OK: $(basename "$file")"
}

mkdir -p "$CACHE"
fetch "$JSON_URL" "$CACHE/tajweed.json" "$JSON_SHA256"
fetch "$TEXT_URL" "$CACHE/quran-uthmani.txt" "$TEXT_SHA256"

CPFAIR_JSON="$CACHE/tajweed.json" CPFAIR_TEXT="$CACHE/quran-uthmani.txt" CPFAIR_OUT="$OUT" \
  "$ROOT/gradlew" -p "$ROOT" :composeApp:testAndroidHostTest --tests 'tj.app.quran_todo.ui.tajweed.CpfairTajweedBuild' -i --rerun-tasks \
  | grep -E 'CPFAIR|FAILED|BUILD' || true

test -s "$OUT" || { echo "The bundled file was not written." >&2; exit 1; }
echo "Wrote $OUT ($(wc -c < "$OUT") bytes, $(wc -l < "$OUT") ayahs)"
echo "Credit: cpfair/quran-tajweed, CC BY 4.0 - keep it in the app's Sources screen."
