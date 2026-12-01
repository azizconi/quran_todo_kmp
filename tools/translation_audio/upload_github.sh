#!/usr/bin/env bash
# Publish packed audio as GitHub Release assets. NOT run automatically.
#
# Usage: ./upload_github.sh <owner/repo> <tag> [--dist DIR] --yes
#   e.g. ./upload_github.sh myorg/quran-hifz-audio ru-v1 --dist out/dist --yes
#
# Run `generate.py pack` first. Needs the GitHub CLI (`gh auth login`).
# Release assets are limited to 2 GB each (zips here are a few MB) and there is
# no limit on the number of assets per release (practical: under ~1000).
# LICENSING: do not publish before QuranEnc has given written permission.
set -euo pipefail

REPO="${1:-}"; TAG="${2:-}"
[[ -n "$REPO" && "$REPO" != --* && -n "$TAG" && "$TAG" != --* ]] || {
  echo "usage: $0 <owner/repo> <tag> [--dist DIR] --yes" >&2; exit 2; }
shift 2
DIST="out/dist"; YES=0
while [[ $# -gt 0 ]]; do
  case "$1" in
    --yes) YES=1 ;;
    --dist) DIST="${2:?--dist needs a value}"; shift ;;
    *) echo "unknown argument: $1" >&2; exit 2 ;;
  esac
  shift
done
[[ $YES -eq 1 ]] || { echo "refusing to publish without --yes (this makes audio public)" >&2; exit 2; }
shopt -s nullglob
files=("$DIST"/*.zip "$DIST"/index-*.json)
[[ ${#files[@]} -gt 0 ]] || { echo "nothing to upload in $DIST (run: generate.py pack)" >&2; exit 1; }
gh release create "$TAG" "${files[@]}" --repo "$REPO" --title "$TAG" \
  --notes "Pre-generated translation audio. Index files list every zip with size and sha256."
