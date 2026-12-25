#!/usr/bin/env python3
# IsaacDroid, based on TboiDroid Duo by espi0207, https://github.com/espi0207/tboidroid-duo
# SPDX-License-Identifier: GPL-3.0-only
"""thor-check.py [--serial <device>] [--since "MM-DD HH:MM:SS.mmm"]

R-04, R-09 and the device test list: run it from the PC during a game. It only reads (dumpsys, logcat -d): it installs,
starts, touches and deletes nothing. Fails if
  - IsaacActivity is not the resumed activity of the main display
  - the app has an activity or a window on another display
  - the log has a crash, a native crash or an "is not responding" of the app (all the log still holds, or after --since)"""
import argparse
import re
import subprocess
import sys

APP = "io.github.ygr671.isaacdroid"
GAME = f"{APP}/org.tboi.recomp.IsaacActivity"
CRASH = re.compile(rf"Process: {re.escape(APP)}(?::\w+)?,|>>> {re.escape(APP)}(?::\w+)? <<<|\bANR in {re.escape(APP)}\b")


def by_display(activities: str) -> dict:
    """The lines of `dumpsys activity activities`, by display. After the last one come lines about the whole device, the
    first of them the activity in front ("  ResumedActivity: ..."): they belong to no display."""
    out, now = {}, None
    for line in activities.splitlines():
        m = re.match(r"\s*Display #(\d+)\b", line)
        if m:
            now = out.setdefault(int(m.group(1)), [])
        elif re.match(r"\S|  ResumedActivity:", line):
            now = None
        elif now is not None:
            now.append(line)
    return out


def check_activities(activities: str) -> list:
    displays = by_display(activities)
    if 0 not in displays:
        return ["dumpsys activity activities: no Display #0 in it, this check cannot read it"]
    bad = []
    resumed = [x for x in displays[0] if re.search(r"Resumed(Activity)?\s*[:=]", x)]
    if not any(re.search(rf"\s{re.escape(GAME)}[\s}}]", x) for x in resumed):
        bad.append("IsaacActivity is not the resumed activity of the main display: " + (resumed[0].strip() if resumed else "none is"))
    for d, lines in displays.items():
        if d and any(f" {APP}/" in x for x in lines):
            bad.append(f"the app has an activity on display {d}")
    return bad


def check_windows(windows: str) -> list:
    blocks = re.split(r"^\s*Window #\d+ ", windows, flags=re.M)[1:]
    if not blocks:
        return ["dumpsys window windows: no window in it, this check cannot read it"]
    bad = []
    for b in blocks:
        title = b.splitlines()[0]
        if APP not in title and not re.search(rf"\bpackage={re.escape(APP)}\b", b):
            continue
        d = re.search(r"\bmDisplayId=(\d+)", b)
        if not d:
            bad.append(f"no display for {title}")
        elif d.group(1) != "0":
            bad.append(f"the app has a window on display {d.group(1)}: {title}")
    return bad


def check_log(log: str) -> list:
    return [f"crash: {x.strip()}" for x in log.splitlines() if CRASH.search(x)]


def main() -> int:
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("--serial")
    p.add_argument("--since")
    a = p.parse_args()

    def adb(*args: str) -> str:
        cmd = ["adb", *(["-s", a.serial] if a.serial else []), *args]
        return subprocess.run(cmd, check=True, stdout=subprocess.PIPE, timeout=30).stdout.decode("utf-8", "replace")

    try:
        bad = check_activities(adb("shell", "dumpsys", "activity", "activities"))
        bad += check_windows(adb("shell", "dumpsys", "window", "windows"))
        bad += check_log(adb("logcat", "-d", "-b", "main,system,crash", *(["-T", a.since] if a.since else [])))
    except (OSError, subprocess.SubprocessError) as e:
        print(f"thor: {e}", file=sys.stderr)
        return 2
    for b in bad:
        print(f"thor: {b}", file=sys.stderr)
    if not bad:
        print("thor: the game is in front, nothing of the app is on another display, no crash in the log", file=sys.stderr)
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main())
