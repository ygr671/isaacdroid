#!/bin/bash
# IsaacDroid, based on TboiDroid Duo by espi0207, https://github.com/espi0207/tboidroid-duo
# SPDX-License-Identifier: GPL-3.0-only
# fetch_official.sh [<dir>]
#
# R-03: the native libraries of IsaacDroid 1.0.x are those of the official TboiDroid Duo 0.3.0 APK, not rebuilt.
# Downloads that APK and the release's SHA256SUMS.txt once into <dir>/official (android/build-jit by default, kept out of
# git), checks the APK against both the sum written below and the one in SHA256SUMS.txt, then puts libisaac.so and
# libopenal.so in <dir>. Any difference stops everything: nothing is extracted from an APK that does not match.
set -euo pipefail
A=$(cd "$(dirname "$0")" && pwd)
DIR=$(realpath -m "${1:-$A/build-jit}")
TAG=v0.3.0
APK=TboiDroidDuo-0.3.0.apk
SUM=93308419e17a58dad9ee1da3002adeb34f64b5fbbfc174842d7d1ef488f5d362
URL=https://github.com/espi0207/tboidroid-duo/releases/download/$TAG

mkdir -p "$DIR/official"; cd "$DIR/official"
for f in SHA256SUMS.txt "$APK"; do
  [ -s "$f" ] || { echo "downloading $f" >&2; curl -fsSL -o "$f.part" "$URL/$f"; mv "$f.part" "$f"; }
done

# the sum written here: a SHA256SUMS.txt changed on GitHub does not change what is accepted
got=$(sha256sum "$APK" | cut -d' ' -f1)
[ "$got" = "$SUM" ] || { echo "$APK: SHA-256 $got, expected $SUM" >&2; exit 1; }
# and the release's own list
grep -E "^$SUM [ *]$APK\$" SHA256SUMS.txt >/dev/null || { echo "$APK: its sum is not in SHA256SUMS.txt" >&2; exit 1; }

for so in libisaac.so libopenal.so; do
  unzip -p "$APK" "lib/arm64-v8a/$so" > "$DIR/$so.part"
  [ -s "$DIR/$so.part" ] || { echo "$APK: no lib/arm64-v8a/$so" >&2; rm -f "$DIR/$so.part"; exit 1; }
  mv "$DIR/$so.part" "$DIR/$so"
done
echo "official $TAG native libraries checked and in $DIR" >&2
