# IsaacDroid: The Binding of Isaac for Android

**An unofficial port of Repentance+ for any phone, tablet or handheld. Bring your own copy of the game.**

> **Based on TboiDroid Duo by espi0207, https://github.com/espi0207/tboidroid-duo**
>
> IsaacDroid is a modified version of TboiDroid Duo 0.3.0, changed from 2026-12-25 on. It is a separate, personal project:
> espi0207 neither makes nor endorses it.

*En français : [README.fr.md](README.fr.md). En español: [README.es.md](README.es.md).*

IsaacDroid runs the PC version of **The Binding of Isaac: Repentance+** on Android (arm64), with no emulator, no Wine and
no Box86.

It is built on caos-obliquo's [tboi-recomp](https://github.com/caos-obliquo/tboi-recomp), which first brought the game to
Android. Without that work, and the projects behind it, this one would not exist.

## What it does

- **Your achievements, on your Steam account**, if you want and it has the game: you approve a code in the Steam app and never type your password.
  You do not need it to play: without an account the game's folder is enough.
- **Your play time counts on Steam** with that account, while the game is in front and there is a connection.
- **The same saves here and on your PC**, through Steam Cloud, if you turn it on in *Steam account* (it is off at first). They are compared before you
  play, and yours goes up when you leave. If both have changed, you choose, and the other one is kept.
- **Your own mods**, added from a folder in the start menu, where they can be turned off and removed too. The app downloads none.
- **Achievements stay on** with the two mods it gets along with: Enhanced Boss Bars and External Item Descriptions.
- **Your run is saved when you leave the app**, not only at the start of each floor (a setting, on at first).
- **Five languages:** English, Spanish, French, German and Russian, in the start menu. The game brings its own translation, and the Japanese, Korean and Chinese ones too.
- **A start menu** with the language, mods, save files, picture and touch buttons.

**Nothing from the game is distributed here.** The APK (10 MB) contains no game code and no game files: a small translator
turns **your own** `isaac-ng.exe` into ARM64 code on your device, once, in a few seconds. The Binding of Isaac is © Nicalis,
Inc. and Edmund McMillen; this project is not affiliated with or endorsed by them. If you like the game,
[buy it](https://store.steampowered.com/app/250900/).

## What was removed

TboiDroid Duo has more than this. IsaacDroid leaves out:

- **the second screen**: on a device with two, the lower one stays free for something else;
- **playing together**, nearby or far away, with TboiDroid Link for a friend on a PC;
- **the mod library**, mods in a ZIP, and the mods and settings the app put in place by itself.

If you want them, use [TboiDroid Duo](https://github.com/espi0207/tboidroid-duo). What IsaacDroid has to do, and what comes next,
is in [`SPEC.md`](SPEC.md).

## Status

Playable. It is made for the AYN Thor, the only device IsaacDroid itself has been tried on: playing, the achievements and the play
time that reach Steam, and a launcher that counts the time played.

The figures below were measured with TboiDroid Duo 0.3.0; IsaacDroid uses the native library of 0.3.6, which has not been measured again:

| Device | GPU | Result |
|---|---|---|
| AYN Thor (Android 13) | Adreno 740 | 60 fps, also with some sixty enemies in the room |
| Samsung Galaxy S24 Ultra (Android 17), with a finger and with a controller | Adreno 750 | 60 fps |

If you play on another device, tell how it went in an issue: *More options*, *Export the log*.

Requirements: any arm64 device with Android 11 or later, 1.2 GB free, and Repentance+ **v1.9.7.22** from Steam.

Good to know:

- **The game's own *Online* menu is not supported.** IsaacDroid has no playing together, but the menu is still there and may still
  find devices on the same network: the native library, still TboiDroid Duo's, answers it. It goes in a later version, when that library is rebuilt.
- With mods other than Enhanced Boss Bars and External Item Descriptions, the game holds achievements back until you beat Mom, as it does on PC.
- Mods that need REPENTOGON, which adds itself to the Windows game, do little or nothing here. The menu tells you which ones.
- Many mods at once make it slower: with some thirty, about 45 fps in an ordinary room on an AYN Thor, measured with TboiDroid Duo.
- With a language other than English, part of the game's own main menu stays in English.

## Install and play

1. Install the APK from [Releases](../../releases). [Obtainium](https://github.com/ImranR98/Obtainium) can also install it
   and keep it updated: add `https://github.com/ygr671/isaacdroid` as an app.
2. On the PC, in Steam: right click on the game, *Manage*, *Browse local files*. Copy that whole folder, *The Binding of Isaac
   Rebirth*, to your device.
3. Open IsaacDroid, tap **Import files** and pick the folder. You can delete the copy afterwards.
4. Tap **Play**. The first time it prepares the game from your copy (a progress bar; about 12 seconds on an AYN Thor).

To bring your progress without Steam Cloud, copy `rep+persistentgamedata1.dat` from `Steam\userdata\<a number>\250900\remote` (or, if you do not use
Steam Cloud, from `Documents\My Games\Binding of Isaac Repentance+`) and import it in **More options**. A save of Rebirth,
Afterbirth, Afterbirth+ or Repentance works too: the game converts it. The app keeps a copy of your progress when the game opens, if there is something new; **Earlier progress**, there too, puts one back.
Turn on **Open the game directly** to skip the start menu; tap the screen or press a button while it
opens to get it back.

### While playing

- **Seeds** are written with Android's keyboard, which comes up by itself. They can be pasted.
- **Daily Run**: the leaderboards show only your own runs, kept on the device: they are not
  Steam's, and nothing is sent there.

To read over the game what every item does, there is
[External Item Descriptions](https://steamcommunity.com/sharedfiles/filedetails/?id=836319872): if you are subscribed to it, it is in the
game's `mods` folder on your computer. Copy its folder to the device, then *Mods*, *Add a folder*.

## Build

On Linux, with a JDK, Python 3, curl and the Android SDK (`platforms/android-35` and `build-tools/35.0.0`):

```sh
export ANDROID_HOME=~/Android                         # where your SDK is
export KEYSTORE=my-key.jks KEYPASS=my-key.pass        # your signing key, and a file with its password
android/package_duo.sh out/IsaacDroid.apk
```

Without `KEYSTORE`, the APK is signed with a key made for the occasion: it cannot update an app signed with another one.

The native libraries are not built here: the script downloads the official TboiDroid Duo 0.3.6 APK, checks its SHA-256 and takes them
from it untouched. Their source is [that version's](https://github.com/espi0207/tboidroid-duo/tree/v0.3.6). Building them from this
repository is planned for v1.1.0.

The tests: `android/test/ci.sh java` and `android/test/ci.sh c`.

## How it works

- **Translator** (`translator/`, `android/jit/`): a Rust crate with [iced](https://github.com/icedland/iced) and
  [Cranelift](https://cranelift.dev) that turns the 32-bit x86 functions of your `isaac-ng.exe`, about 17,000, into ARM64
  code. All of them before the first start, anything else on demand, and kept in a file on the device.
- **Windows layer:** what the game asks of Windows, OpenGL and Steam, answered on Android. It comes from the projects this one
  is built on.
- **Android app** (`android/java/`): the start menu, the import and the game's screen.

What changed in each version: [`CHANGELOG.md`](CHANGELOG.md).

## Credits

- [TboiDroid Duo](https://github.com/espi0207/tboidroid-duo), by espi0207: the app this one is a modified version of, with its
  translator, its start menu and its native library.
- [tboi-recomp](https://github.com/caos-obliquo/tboi-recomp), by caos-obliquo, and the projects behind it:
  [the-browsing-of-isaac](https://github.com/chiikabu/the-browsing-of-isaac) and
  [isaac-repentance-plus-native-aarch64](https://github.com/erofey88/isaac-repentance-plus-native-aarch64).
- The Steam client that sends the achievements and the saves: erofey88's, from the project above, with some changes.
- Sound: [OpenAL Soft](https://github.com/kcat/openal-soft) (LGPL).
- Inside the translator: [Cranelift](https://cranelift.dev) (Apache 2.0 with the LLVM exception) and
  [iced-x86](https://github.com/icedland/iced) (MIT).
- In the native library, what kept playing together private: [Monocypher](https://monocypher.org), by Loup Vaillant (CC0 or
  BSD-2-Clause).
- [Enhanced Boss Bars](https://github.com/wofsauge/Enhanced-Boss-Bars), by Wofsauge (MIT): one of the two mods that
  do not hold achievements back. The app does not bring it.
- Where the completion marks live in a save file:
  [isaac-save-edit-script](https://github.com/jamesthejellyfish/isaac-save-edit-script) (MIT).
- Sines and logarithms that are the same on every device: [musl](https://musl.libc.org) (MIT).
- The start menu's letters: [National Park](https://github.com/benhoepner/National-Park) (SIL Open Font License).

## How AI was used

What IsaacDroid changes in TboiDroid Duo was made with an AI assistant, [Claude Code](https://claude.com/claude-code): it wrote most of
the code, the tests and the documentation, this page included. The person behind the project decides what to make, tries it on the
device and approves everything that is published. The instructions the assistant works under are public: [`CLAUDE.md`](CLAUDE.md) and
[`.claude/agents/`](.claude/agents).

This says nothing about TboiDroid Duo or the other projects credited above, whose authors speak for themselves.

## License

The code in this repository is GPL-3.0 (see [`LICENSE`](LICENSE)), like the projects it comes from. You can make
your own version: publish its source code under the same license, keep the credits, and give it its own name, icon and app id. Third-party components and
their licenses: [`NOTICE.md`](NOTICE.md). The game, its code and its data are not covered and remain the property of their
owners.
