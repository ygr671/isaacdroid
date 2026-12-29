#!/bin/bash
# IsaacDroid, based on TboiDroid Duo by espi0207, https://github.com/espi0207/tboidroid-duo
# SPDX-License-Identifier: GPL-3.0-only
# fetch_official.sh [<dir>]
#
# R-03: the native libraries of IsaacDroid 1.0.x are those of the official TboiDroid Duo 0.3.1 APK, not rebuilt.
# Downloads that APK and the release's SHA256SUMS.txt once into <dir>/official (android/build-jit by default, kept out of
# git), checks the APK against both the sum written below and the one in SHA256SUMS.txt, then puts libisaac-1.9.7.22.so and
# libopenal.so in <dir>/official/lib and checks them too. That APK has a library for each version of the game it knows;
# this is the one of GameImage.java. Any difference stops everything: nothing is extracted from an
# APK that does not match. A library built here (build_android.py --jit, in <dir> itself) is never written over.
set -euo pipefail
A=$(cd "$(dirname "$0")" && pwd)
DIR=$(realpath -m "${1:-$A/build-jit}")
TAG=v0.3.1
APK=TboiDroidDuo-0.3.1.apk
SUM=618a1543afccf5943857ae11f4c20ee52e4039badf6d2562e2a8cb9b7311e3e6
SO_SUMS="638cb4a18f98f94c9a879d1f9df7b23f747e1b3d4c20bd8bdda7a6974dd96a30  libisaac-1.9.7.22.so
2ce78bd76196219f5fd3bfdfbb80e3f767c1bdce12dfe81f1f47472ac8ffe476  libopenal.so"
URL=https://github.com/espi0207/tboidroid-duo/releases/download/$TAG

mkdir -p "$DIR/official"; cd "$DIR/official"
# the list with the tag in its name: that of another release may be here from before
for f in SHA256SUMS.txt "$APK"; do
  to=${f/#SHA256SUMS/SHA256SUMS-$TAG}
  [ -s "$to" ] || { echo "downloading $f" >&2; curl -fsSL -o "$to.part" "$URL/$f"; mv "$to.part" "$to"; }
done

# the sum written here: a SHA256SUMS.txt changed on GitHub does not change what is accepted
got=$(sha256sum "$APK" | cut -d' ' -f1)
[ "$got" = "$SUM" ] || { echo "$APK: SHA-256 $got, expected $SUM (to download it again: rm -r $DIR/official)" >&2; exit 1; }
# and the release's own list
grep -E "^$SUM [ *]$APK\$" "SHA256SUMS-$TAG.txt" >/dev/null || { echo "$APK: its sum is not in SHA256SUMS.txt" >&2; exit 1; }

mkdir -p lib; rm -f lib/*.so
for so in libisaac-1.9.7.22.so libopenal.so; do unzip -p "$APK" "lib/arm64-v8a/$so" > "lib/$so"; done
(cd lib && echo "$SO_SUMS" | sha256sum --quiet -c -) || { echo "$APK: its libraries are not the expected ones" >&2; rm -f lib/*.so; exit 1; }
echo "official $TAG native libraries checked and in $DIR/official/lib" >&2
