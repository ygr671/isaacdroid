# IsaacDroid : consignes pour Claude Code

## But
IsaacDroid est un portage personnel de The Binding of Isaac: Repentance+ pour Android (arm64, cible AYN Thor,
Android 13), dérivé de TboiDroid Duo v0.3.0 (espi0207, GPL-3.0). Le joueur apporte sa propre copie Steam.
Référence des exigences : `SPEC.md` (fait foi) et `SPEC.fr.md`.

Retiré de Duo : second écran, jeu à plusieurs (réseau, `meet/`, `pc-link/`), bibliothèque de mods.
Gardé : traducteur, couche Windows, rendu, son, contrôles, import, sauvegardes, Steam et succès.

## Règles
- Répondre en français et expliquer les choix. Avancer phase par phase, et s'arrêter à la fin de chacune pour dire ce qui
  est vérifié et ce qui ne l'est pas.
- Une modification = un commit. **Aucune attribution à Claude** : ni `Co-Authored-By`, ni « Generated with Claude Code ».
- **Ne rien pousser** sans accord explicite, à chaque fois. Ne jamais ouvrir de PR, d'issue ou de release, et ne jamais rien
  envoyer vers `upstream` (espi0207). Son URL de push est `DISABLED`.
- Jamais dans git : fichiers du jeu, `isaac-ng.exe`, code traduit ou « lifté », sauvegardes (`*.dat`), clé de signature.
- Fichiers privés, listés dans `.git/info/exclude` : `DECOUVERTE.md`, `notes/`. Ne jamais les commiter.
- Garder les crédits, `LICENSE` et `NOTICE.md`, en particulier 7(b) : « Based on TboiDroid Duo by espi0207,
  https://github.com/espi0207/tboidroid-duo ».
- Sur la Thor : ne jamais effacer de données (pas de `adb uninstall`, `pm clear`, `rm`).
- Une étape qui échoue deux fois : expliquer le blocage au lieu de le contourner. Demander avant tout `sudo`.

## Branches (GitLab Flow)
- `main` : protégée, ne reçoit que des fusions (PR internes au fork).
- `features/<nom>` : une branche par fonctionnalité. `hotfix/<nom>` : correctifs.
- Tags `vX.Y.Z` avec X ≥ 1 : build et release par la CI. Les tags v0.x sont ceux d'espi0207.
- `release` : index des releases, sans historique commun avec le code, tenu par la CI. Un commit `release: vX.Y.Z` par
  release, avec un README (lien vers la release GitHub, commit source) et `SHA256SUMS.txt`. Jamais d'APK dans git :
  ils ne sont que dans les releases GitHub. On n'y commite jamais à la main, et on ne la fusionne jamais.
- Fusions écrasées (squash) : toute la branche devient un seul commit sur `main`, au format Conventional Commits.
  En local : `git merge --squash <branche>` puis `git commit`. Sur GitHub : « Squash and merge ».

## Commandes
```sh
export ANDROID_HOME=~/Android            # SDK : platforms/android-35, build-tools/35.0.0, ndk/29.0.14206865
export KEYSTORE=~/.android-keys/isaacdroid.jks KEYPASS=~/.android-keys/isaacdroid.pass
OPENAL=android/build-jit/libopenal.so android/package_duo.sh --id io.github.ygr671.isaacdroid out/IsaacDroid.apk
adb install -r out/IsaacDroid.apk
(cd translator && cargo build --release --lib --target aarch64-linux-android)
```

## Architecture
- `translator/` (Rust) et `android/jit/` : traduisent sur l'appareil le x86 32 bits de `isaac-ng.exe` en ARM64.
- Couche Windows : vient de tboi-recomp, the-browsing-of-isaac et isaac-repentance-plus-native-aarch64 (hors dépôt).
- `android/*.c` : JNI (`android_jni.c`), fenêtre EGL/GLES (`native_window_android.c`), entrées (`android_input.c`), Steam.
- `android/java/org/tboi/recomp/` : `Launcher` (menu), `IsaacActivity` (processus `:game`), `NativeBridge` (JNI).
- `android/package_duo.sh` : APK sans Gradle (aapt2, javac, d8, zipalign, apksigner).

## Agents (`.claude/agents/`)
- `architect` : au début de chaque version X ou Y. Propose les décisions d'architecture.
- `coder` : implémente une exigence de SPEC sur une branche `features/*`.
- `reviewer` : après l'implémentation et avant la PR. Lui passer la liste des fichiers modifiés et les exigences visées.
- `guardian` : avant chaque PR et chaque tag. Vérifie la conformité (jeu, licence, crédits, attribution, fichiers privés).
- `thor-tester` : à chaque APK. Installe avec adb, lit logcat, prépare les gestes de test.
