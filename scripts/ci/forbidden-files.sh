#!/bin/bash
# IsaacDroid, based on TboiDroid Duo by espi0207, https://github.com/espi0207/tboidroid-duo
# SPDX-License-Identifier: GPL-3.0-only
# forbidden-files.sh [<repository>]
#
# R-10 and C-4: nothing of the game, no save, no key and no private file in what git tracks. Looks at every tracked file
# (git ls-files, so a file added with git add -f is seen too): its name, then its first bytes. Lists every file at fault,
# then exits 1 if there is one.
set -euo pipefail
cd "${1:-.}"
bad=0
say() { echo "forbidden: $1: $2" >&2; bad=1; }

while IFS= read -r -d '' f; do
  low=${f,,}
  case $low in
    *.exe|*.dll|*.iso)               say "$f" "a Windows program or a disc image (the game's isaac-ng.exe is the player's own)";;
    *.dat)                           say "$f" "a save file";;
    *.so|*.a|*.apk|*.aab|*.idsig)    say "$f" "a built library or APK";;
    *.jks|*.keystore|*.p12|*.pfx|*.pem|*.key) say "$f" "a key";;
    *.pass|*.password|*.pwd)         say "$f" "a password file";;
    *.bin|*.anm2)                    say "$f" "a format of the game (packed data, animations, Steam's list of achievements)";;
  esac
  case $low in
    *isaac-ng*)                      say "$f" "named after the game's program";;
  esac
  case $f in
    DECOUVERTE.md|notes/*)           say "$f" "a private file (.git/info/exclude)";;
  esac
  [ -f "$f" ] && [ ! -L "$f" ] || continue
  head=$(head -c 8 "$f" | od -An -c | tr -d ' \n')
  case $head in
    MZ*)       say "$f" "starts like a Windows program (MZ)";;
    TDJIT001*) say "$f" "code translated from the game (the translator's cache)";;
  esac
done < <(git ls-files -z)

[ $bad = 0 ] && echo "forbidden files: none in $(git ls-files | wc -l) tracked files" >&2
exit $bad
