# IsaacDroid: The Binding of Isaac for Android

**An unofficial port of Repentance+ for any phone, tablet or handheld. Bring your own copy of the game.**

> **Based on TboiDroid Duo by espi0207, https://github.com/espi0207/tboidroid-duo**
>
> IsaacDroid is a modified version of TboiDroid Duo 0.3.0, changed from 2026-12-25 on. It is a separate, personal project:
> espi0207 neither makes nor endorses it. The second screen is gone; playing together and the mod library are next, as
> [`SPEC.md`](SPEC.md) explains. Until this page is rewritten, the rest of the text below still describes TboiDroid Duo.

IsaacDroid runs the PC version of **The Binding of Isaac: Repentance+** on Android (arm64), with no emulator, no Wine and
no Box86.

> **Play together, near or far.** Up to four players, each on their own device, from the game's own Online menu. On the same
> wifi you find each other by yourselves; far away, you swap a code once. Everyone needs their own copy of the game. A friend on
> a PC can join too, with a small file next to their game. [How to](#play-together)

<img src="docs/duo/together.webp" alt="The same run on four devices at once: a PC with Windows, one with Linux, an AYN Thor with its two screens and a Galaxy S24 Ultra" width="880">

It is built on caos-obliquo's [tboi-recomp](https://github.com/caos-obliquo/tboi-recomp), which first brought the game to
Android. Without that work, and the projects behind it, this one would not exist.

## What TboiDroid Duo adds

- **Play with friends, near or far.** Up to four, from the game's own Online menu: by themselves on the same wifi, or with a
  code over the internet. No account needed. What you send each other is encrypted.
- **With a friend on a PC** (new): [TboiDroid Link](pc-link/README.md), one file next to their game. Windows and Linux, with a step by step guide.
- **Your achievements, on your Steam account**, if you want and it has the game: you approve a code in the Steam app and never type your password.
  You do not need it to play: without an account the game's folder is enough, and playing online works the same.
- **A mod library** in the start menu, with what is published on GameBanana and each author's name. Mods in a ZIP or a folder, too.
- **Achievements stay on** with the two mods it gets along with: Enhanced Boss Bars, which the app can download for you, and
  External Item Descriptions.
- **Your run is saved when you leave the app**, not only at the start of each floor.
- **Five languages:** English, Spanish, French, German and Russian, in the start menu. The game brings its own translation, and the Japanese, Korean and Chinese ones too.
- **A start menu** with the language, mods, save files, picture and touch buttons.

**Nothing from the game is distributed here.** The APK (10 MB) contains no game code and no game files: a small translator
turns **your own** `isaac-ng.exe` into ARM64 code on your device, once, in a few seconds. The Binding of Isaac is © Nicalis,
Inc. and Edmund McMillen; this project is not affiliated with or endorsed by them. If you like the game,
[buy it](https://store.steampowered.com/app/250900/).

*Versión en español: [README.es.md](README.es.md)*

## Status

Playable. Verified on the device: import from the Steam folder, menus, saves, a full run up to Mom, bosses, shops, achievements, mods,
saving on leaving and Continue, playing with touch only.

| Device | GPU | Result |
|---|---|---|
| AYN Thor (Android 13) | Adreno 740 | 60 fps, also with some sixty enemies in the room |
| Samsung Galaxy S24 Ultra (Android 17), with a finger and with a controller | Adreno 750 | 60 fps |

Other phones and handheld consoles have not been tried yet: if you play on one, tell how it went in an issue: *More options*, *Export the log*.

Requirements: any arm64 device with Android 11 or later, 1.2 GB free, and Repentance+ **v1.9.7.20** from Steam.

Good to know:

- Playing together is between devices with this app and PCs with [TboiDroid Link](pc-link/README.md); the rest of the players on Steam
  cannot be reached. Everyone needs the same version, and no mods but Enhanced Boss Bars and External Item Descriptions. Far friends depend on the network: with one of you on
  mobile data it works; with both, usually not.
- With other mods, the game holds achievements back until you beat Mom, as it does on PC.
- Mods that need REPENTOGON, which adds itself to the Windows game, do little or nothing here. The menu tells you which ones.
- Many mods at once make it slower: with some thirty, about 45 fps in an ordinary room on an AYN Thor.
- With a language other than English, part of the main menu stays in English.

## Install and play

1. Install the APK from [Releases](../../releases). [Obtainium](https://github.com/ImranR98/Obtainium) can also install it
   and keep it updated: add `https://github.com/ygr671/isaacdroid` as an app.
2. On the PC, in Steam: right click on the game, *Manage*, *Browse local files*. Copy that whole folder, *The Binding of Isaac
   Rebirth*, to your device.
3. Open IsaacDroid, tap **Import files** and pick the folder. You can delete the copy afterwards.
4. Tap **Play**. The first time it prepares the game from your copy (a progress bar; about 12 seconds on an AYN Thor).

To bring your progress, copy `rep+persistentgamedata1.dat` from *Steam\userdata\\<a number>\250900\remote* (or, if you do not use
Steam Cloud, from *Documents\My Games\Binding of Isaac Repentance+*) and import it in **More options**. A save of Rebirth,
Afterbirth, Afterbirth+ or Repentance works too: the game converts it. The app keeps copies of your progress as you play; **Earlier progress**, there too, puts one back.
Turn on **Open the game directly** to skip the start menu; tap the screen or press a button while it
opens to get it back.

### Play together

- **Nearby:** join the same wifi, or the hotspot of one of you. One goes to *Online*, *Public match* and creates a room; the others
  see it in the list.
- **Far away:** in the start menu, *Play together*, turn on *Play with far friends* and send your code to your friend; add theirs
  too. Then the same as nearby. If the room is not in the list yet, wait a few seconds and refresh it.

To find each other, both devices tell a small server ([`meet/`](meet/worker.js)) their internet address. It keeps it for a few
seconds, in memory; after that they play directly, and each one can see the other's address. It is off until you turn it on.

- **With a friend on a PC:** they put one file next to their game, once, and use the same menu. [Step by step](pc-link/README.md#step-by-step).
- **Seeds, room passwords and the chat** are written with Android's keyboard, which comes up by itself. Seeds can be pasted.
- **Daily Run**, alone or in a group (*Online*, *Daily Run*). The leaderboards show only your own runs, kept on the device: they are not
  Steam's, and nothing is sent there.

To read over the game what every item does, there is
[External Item Descriptions](https://steamcommunity.com/sharedfiles/filedetails/?id=836319872): if you are subscribed to it, the import brings it
along from the game's folder.

## Build

1. The translator, in `translator/`: `cargo build --release --lib --target aarch64-linux-android`.
2. The Windows layer comes from the projects behind this one, as told in
   [tboi-recomp](https://github.com/caos-obliquo/tboi-recomp#build-it-yourself).
   `android/build_android.py --jit --skip-java --skip-apk` compiles it with the translator (`TRADUCTOR` says where it is).
3. `android/package_duo.sh out.apk` makes the APK; the script says what it needs.

## How it works

- **Translator** (`translator/`, `android/jit/`): a Rust crate with [iced](https://github.com/icedland/iced) and
  [Cranelift](https://cranelift.dev) that turns the 32-bit x86 functions of your `isaac-ng.exe`, about 17,000, into ARM64
  code. All of them before the first start, anything else on demand, and kept in a file on the device.
- **Windows layer:** what the game asks of Windows, OpenGL and Steam, answered on Android. It comes from the projects this one
  is built on.
- **Playing together** (`android/duo_net.c`, `Together.java`, `meet/`): the answers the game expects from Steam for its rooms and
  packets, over the local network or straight between two homes.
- **Android app** (`android/java/`): the start menu, the import and the game's screen.

What changed in each version: [`CHANGELOG.md`](CHANGELOG.md).

## Credits

- [tboi-recomp](https://github.com/caos-obliquo/tboi-recomp), by caos-obliquo, and the projects behind it:
  [the-browsing-of-isaac](https://github.com/chiikabu/the-browsing-of-isaac) and
  [isaac-repentance-plus-native-aarch64](https://github.com/erofey88/isaac-repentance-plus-native-aarch64).
- The Steam client that sends the achievements: erofey88's, from the project above, with some changes.
- The mod library: [GameBanana](https://gamebanana.com), and the authors of each mod.
- What keeps playing together private: [Monocypher](https://monocypher.org), by Loup Vaillant.
- [Enhanced Boss Bars](https://github.com/wofsauge/Enhanced-Boss-Bars), by Wofsauge (MIT): the app downloads it from there if
  the player asks for it.
- Where the completion marks live in a save file:
  [isaac-save-edit-script](https://github.com/jamesthejellyfish/isaac-save-edit-script) (MIT).
- Sines and logarithms that are the same on every device, for playing together: [musl](https://musl.libc.org) (MIT).
- The start menu's letters: [National Park](https://github.com/benhoepner/National-Park) (SIL Open Font License).

## License

The code in this repository is GPL-3.0 (see [`LICENSE`](LICENSE)), like the projects it comes from. You can make
your own version: publish its source code under the same license, keep the credits, and give it its own name, icon and app id. Third-party components and
their licenses: [`NOTICE.md`](NOTICE.md). The game, its code and its data are not covered and remain the property of their
owners.
