# IsaacDroid, based on TboiDroid Duo by espi0207, https://github.com/espi0207/tboidroid-duo
# SPDX-License-Identifier: GPL-3.0-only
"""What thor-check.py reads in dumpsys and logcat, on samples in the format of an AYN Thor (Android 13)."""
import importlib.util
import os
import pathlib
import subprocess
import sys
import tempfile
import unittest

SCRIPT = pathlib.Path(__file__).parents[2] / "thor-check.py"
SPEC = importlib.util.spec_from_file_location("thor_check", SCRIPT)
thor = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(thor)

ACTIVITIES = """ACTIVITY MANAGER ACTIVITIES (dumpsys activity activities)
Display #0 (activities from top to bottom):
  * Task{1903a97 #12 type=standard A=10200:io.github.ygr671.isaacdroid U=0 visible=true visibleRequested=true mode=fullscreen}
    topResumedActivity=ActivityRecord{4d5e6f u0 io.github.ygr671.isaacdroid/org.tboi.recomp.IsaacActivity} t12}
    * Hist  #0: ActivityRecord{4d5e6f u0 io.github.ygr671.isaacdroid/org.tboi.recomp.IsaacActivity} t12}
      packageName=io.github.ygr671.isaacdroid processName=io.github.ygr671.isaacdroid:game

  Resumed activities in task display areas (from top to bottom):
    Resumed: ActivityRecord{4d5e6f u0 io.github.ygr671.isaacdroid/org.tboi.recomp.IsaacActivity} t12}

Display #4 (activities from top to bottom):

  * Task{d2b6ac2 #3 type=standard A=10114:com.example.launcher U=0 visible=true visibleRequested=true mode=fullscreen}
    topResumedActivity=ActivityRecord{aabbcc u0 com.example.launcher/.Second} t3}

  Resumed activities in task display areas (from top to bottom):
    Resumed: ActivityRecord{aabbcc u0 com.example.launcher/.Second} t3}

  ResumedActivity: ActivityRecord{4d5e6f u0 io.github.ygr671.isaacdroid/org.tboi.recomp.IsaacActivity} t12}

ActivityTaskSupervisor state:
  Display: mDisplayId=0 (organized)
  mFocusedApp=ActivityRecord{4d5e6f u0 io.github.ygr671.isaacdroid/org.tboi.recomp.IsaacActivity} t12}
"""
WINDOWS = """WINDOW MANAGER WINDOWS (dumpsys window windows)
  Window #0 Window{11 u0 com.example.launcher/com.example.launcher.Second}:
    mDisplayId=4 rootTaskId=3
    mOwnerUid=10100 showForAllUsers=false package=com.example.launcher appop=NONE
  Window #1 Window{22 u0 io.github.ygr671.isaacdroid/org.tboi.recomp.IsaacActivity}:
    mDisplayId=0 rootTaskId=12
    mOwnerUid=10200 showForAllUsers=false package=io.github.ygr671.isaacdroid appop=NONE
"""
GAME = "io.github.ygr671.isaacdroid/org.tboi.recomp.IsaacActivity"


class Thor(unittest.TestCase):
    def test_good(self):
        self.assertEqual(thor.check_activities(ACTIVITIES), [])
        self.assertEqual(thor.check_windows(WINDOWS), [])

    def test_the_menu_is_in_front(self):
        self.assertIn("not the resumed", thor.check_activities(ACTIVITIES.replace("IsaacActivity} t12", "Launcher} t12"))[0])

    def test_the_game_is_there_but_not_resumed(self):
        text = ACTIVITIES
        for what in ("topResumedActivity=", "    Resumed: "):
            text = text.replace(f"{what}ActivityRecord{{4d5e6f u0 {GAME}", what + "ActivityRecord{1 u0 com.example/.A")
        self.assertIn("not the resumed", thor.check_activities(text)[0])

    def test_an_activity_below(self):
        text = ACTIVITIES.replace("com.example.launcher/.Second", "io.github.ygr671.isaacdroid/org.tboi.recomp.PanelBack")
        self.assertEqual(thor.check_activities(text), ["the app has an activity on display 4"])

    def test_a_window_below(self):
        self.assertIn("window on display 4", thor.check_windows(WINDOWS.replace("package=com.example.launcher", "package=io.github.ygr671.isaacdroid"))[0])

    def test_what_cannot_be_read_is_not_good(self):
        self.assertIn("cannot read", thor.check_activities("")[0])
        self.assertIn("cannot read", thor.check_windows("")[0])

    def test_log(self):
        for line in ("E AndroidRuntime: Process: io.github.ygr671.isaacdroid:game, PID: 812",
                     "F DEBUG   : pid: 812, tid: 830, name: isaac-main  >>> io.github.ygr671.isaacdroid:game <<<",
                     "E ActivityManager: ANR in io.github.ygr671.isaacdroid (io.github.ygr671.isaacdroid/org.tboi.recomp.Launcher)"):
            with self.subTest(line):
                self.assertEqual(len(thor.check_log("I x: fine\n" + line)), 1)
        self.assertEqual(thor.check_log("E AndroidRuntime: Process: com.example.launcher, PID: 9\nI x: io.github.ygr671.isaacdroid"), [])

    def run_script(self, *args, log="", adb_fails=False):
        """The whole script, with an adb made here that answers the samples and writes down what it was asked."""
        with tempfile.TemporaryDirectory() as t:
            d = pathlib.Path(t)
            for name, text in (("activity", ACTIVITIES), ("window", WINDOWS), ("log", log)):
                (d / name).write_text(text)
            (d / "adb").write_text(f"""#!/bin/sh
echo "$*" >> {d}/asked
{"exit 1" if adb_fails else ""}
case "$*" in *"dumpsys activity"*) cat {d}/activity;; *"dumpsys window"*) cat {d}/window;; *logcat*) cat {d}/log;; esac
""")
            (d / "adb").chmod(0o755)
            r = subprocess.run([sys.executable, "-B", SCRIPT, *args], capture_output=True, text=True,
                               env={**os.environ, "PATH": f"{d}:{os.environ['PATH']}"})
            return r.returncode, r.stderr, (d / "asked").read_text()

    def test_script(self):
        code, err, asked = self.run_script("--serial", "abc", "--since", "12-25 21:00:00.000")
        self.assertEqual(code, 0, err)
        self.assertEqual(asked.splitlines(), ["-s abc shell dumpsys activity activities", "-s abc shell dumpsys window windows",
                                              "-s abc logcat -d -b main,system,crash -T 12-25 21:00:00.000"])

    def test_script_with_a_crash(self):
        code, err, _ = self.run_script(log="E AndroidRuntime: Process: io.github.ygr671.isaacdroid, PID: 812\n")
        self.assertEqual(code, 1)
        self.assertIn("crash:", err)

    def test_script_without_a_device(self):
        self.assertEqual(self.run_script(adb_fails=True)[0], 2)


if __name__ == "__main__":
    unittest.main()
