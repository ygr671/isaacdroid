#!/bin/bash
# IsaacDroid, based on TboiDroid Duo by espi0207, https://github.com/espi0207/tboidroid-duo
# SPDX-License-Identifier: GPL-3.0-only
# ci.sh java|c [seconds]
#
# R-10: the unit tests that need neither the lift's headers (run.sh needs them) nor a file of the game.
#   java  ThumbStickTest, TypedTest, PadButtonsTest, RunsTest, SaveSyncTest, OnlineTest, GameFilesTest, GameImageTest,
#         GameImportTest, SteamNameTest and SteamPlayingTest, with a JDK; and gcc, as RunsTest finishes what duo_saves_test leaves cut at each step
#   c     duo_{secure,board,saves,runs,player,level,pixels,pictures}_test and steam_split_fuzz (for [seconds], 10 by
#         default), with gcc, the address and undefined behaviour sanitizers, and zlib; and steam_cloud.sh: the saves' way to
#         Steam Cloud against fake_steam.py, on this computer
# Left out: duo_lua_gc_test and duo_lua_fast_test (Lua from src/upstream), duo_net_fuzz, duo_version_test, duo_mod_files_test
# and duo_vertices_test (the lift), steam_link_test and steam_stats_test (the
# game's list of achievements, UserGameStatsSchema_250900.bin).
set -euo pipefail
cd "$(dirname "$0")"; O=$(mktemp -d); trap 'rm -rf "$O"' EXIT
case ${1:-} in
  java)
    javac -encoding UTF-8 -d "$O" ../java/org/tboi/recomp/ThumbStick.java ../java/org/tboi/recomp/{Typed,PadButtons,Runs,SaveSync,Online}.java \
      ../java/org/tboi/recomp/Game{Files,Image,Import}.java ../java/org/tboi/recomp/Steam{Wire,Playing,Line,Name}.java \
      ThumbStickTest.java TypedTest.java PadButtonsTest.java RunsTest.java SaveSyncTest.java OnlineTest.java GameFilesTest.java GameImageTest.java GameImportTest.java \
      SteamNameTest.java SteamPlayingTest.java
    java -cp "$O" org.tboi.recomp.ThumbStickTest
    java -cp "$O" org.tboi.recomp.TypedTest
    java -cp "$O" org.tboi.recomp.PadButtonsTest
    mkdir "$O/cuts"; gcc -pthread -I.. duo_saves_test.c -o "$O/saves"; "$O/saves" "$O/cuts" 2>/dev/null
    java -cp "$O" org.tboi.recomp.RunsTest "$O/cuts"
    java -cp "$O" org.tboi.recomp.SaveSyncTest
    java -cp "$O" org.tboi.recomp.OnlineTest
    java -cp "$O" org.tboi.recomp.GameFilesTest
    java -cp "$O" org.tboi.recomp.GameImageTest
    java -cp "$O" org.tboi.recomp.GameImportTest
    java -cp "$O" org.tboi.recomp.SteamNameTest
    java -cp "$O" org.tboi.recomp.SteamPlayingTest;;
  c)
    S="-g -O1 -fsanitize=address,undefined -fno-sanitize-recover=undefined -Wall -Wextra"
    gcc $S -I.. duo_secure_test.c ../duo_secure.c ../monocypher/monocypher.c -o "$O/secure"; "$O/secure"
    gcc $S -I.. duo_board_test.c ../duo_board.c -o "$O/board"; (cd "$O" && ./board)
    gcc $S -pthread -I.. duo_saves_test.c -o "$O/saves"; "$O/saves" 2>/dev/null
    for t in runs player level pixels pictures; do gcc $S -I.. duo_${t}_test.c -o "$O/$t"; "$O/$t"; done
    gcc $S -I../steam/cm steam_split_fuzz.c ../steam/cm/native_steamproto.c -o "$O/split" -lz
    "$O/split" "${2:-10}" "${GITHUB_RUN_ID:-$RANDOM}"
    # it only prints what went wrong; and nothing at all is wrong too: 7 ways of answering and 6 of noise
    ./steam_cloud.sh "${2:-10}" | tee "$O/cloud"
    if grep -q BAD "$O/cloud" || [ "$(grep -c ^good "$O/cloud")" != 13 ]; then echo "steam_cloud.sh: not good" >&2; exit 1; fi;;
  *) echo "ci.sh java|c [seconds]" >&2; exit 2;;
esac
