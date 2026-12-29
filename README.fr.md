# IsaacDroid : The Binding of Isaac pour Android

**Un portage non officiel de Repentance+ pour téléphone, tablette ou console portable. Apporte ta propre copie du jeu.**

> **Based on TboiDroid Duo by espi0207, https://github.com/espi0207/tboidroid-duo**
>
> IsaacDroid est une version modifiée de TboiDroid Duo 0.3.0, changée à partir du 25/12/2026. C'est un projet personnel et
> indépendant : espi0207 n'y participe pas et ne le cautionne pas.

*In English: [README.md](README.md). En español: [README.es.md](README.es.md).*

IsaacDroid fait tourner la version PC de **The Binding of Isaac: Repentance+** sur Android (arm64), sans émulateur, sans Wine et
sans Box86.

Il repose sur [tboi-recomp](https://github.com/caos-obliquo/tboi-recomp), de caos-obliquo, qui a le premier porté le jeu sur
Android. Sans ce travail, et les projets dont il part, celui-ci n'existerait pas.

## Ce qu'il fait

- **Tes succès, sur ton compte Steam**, si tu le veux et s'il a le jeu : tu approuves un code dans l'application Steam, sans jamais
  taper ton mot de passe. Ce n'est pas nécessaire pour jouer : sans compte, le dossier du jeu suffit.
- **Ton temps de jeu compte sur Steam** avec ce compte, tant que le jeu est au premier plan et qu'il y a une connexion.
- **Les mêmes sauvegardes ici et sur ton PC**, par Steam Cloud, si tu l'actives dans *Compte Steam* (c'est désactivé au départ). Elles
  sont comparées avant de jouer, et la tienne part quand tu quittes. Si les deux ont changé, tu choisis, et l'autre est gardée.
- **Tes propres mods**, ajoutés depuis un dossier dans le menu de démarrage, où tu peux aussi les désactiver et les retirer. L'appli
  n'en télécharge aucun.
- **Les succès restent actifs** avec les deux mods avec lesquels elle s'entend : Enhanced Boss Bars et External Item Descriptions.
- **Ta partie est sauvegardée quand tu quittes l'appli**, pas seulement au début de chaque étage (un réglage, activé au départ).
- **Cinq langues** dans le menu de démarrage : français, anglais, espagnol, allemand et russe. Le jeu apporte sa propre
  traduction, et aussi celles en japonais, en coréen et en chinois.
- **Un menu de démarrage** avec la langue, les mods, les sauvegardes, l'image et les commandes tactiles.

**Rien du jeu n'est distribué ici.** L'APK (10 Mo) ne contient ni code ni fichier du jeu : un petit traducteur transforme **ton
propre** `isaac-ng.exe` en code ARM64 sur ton appareil, une seule fois, en quelques secondes. The Binding of Isaac est © Nicalis,
Inc. et Edmund McMillen ; ce projet ne leur est pas affilié et n'a pas leur caution. Si le jeu te plaît,
[achète-le](https://store.steampowered.com/app/250900/).

## Ce qui a été retiré

TboiDroid Duo en fait plus. IsaacDroid laisse de côté :

- **le second écran** : sur un appareil qui en a deux, celui du bas reste libre pour autre chose ;
- **le jeu à plusieurs**, à proximité ou à distance, avec TboiDroid Link pour un ami sur PC ;
- **la bibliothèque de mods**, les mods en ZIP, et les mods et réglages que l'appli mettait en place d'elle-même.

Si tu les veux, utilise [TboiDroid Duo](https://github.com/espi0207/tboidroid-duo). Ce qu'IsaacDroid doit faire, et la suite prévue,
sont dans [`SPEC.fr.md`](SPEC.fr.md).

## État

Jouable. Il est fait pour l'AYN Thor, le seul appareil sur lequel IsaacDroid lui-même a été essayé : jouer, les succès et le temps
de jeu qui arrivent sur Steam, et un lanceur qui compte le temps joué.

Les chiffres ci-dessous ont été mesurés avec TboiDroid Duo 0.3.0 ; IsaacDroid utilise la bibliothèque native de la 0.3.6, qui n'a pas été mesurée à nouveau :

| Appareil | GPU | Résultat |
|---|---|---|
| AYN Thor (Android 13) | Adreno 740 | 60 i/s, même avec une soixantaine d'ennemis dans la salle |
| Samsung Galaxy S24 Ultra (Android 17), au doigt et à la manette | Adreno 750 | 60 i/s |

Si tu joues sur un autre appareil, raconte dans une issue comment ça s'est passé : *Plus d'options*, *Exporter le journal*.

Il faut un appareil arm64 avec Android 11 ou plus récent, 1,2 Go libres, et Repentance+ **v1.9.7.22** de Steam.

Bon à savoir :

- **Le menu *Online* du jeu lui-même n'est pas pris en charge.** IsaacDroid n'a pas de jeu à plusieurs, mais ce menu est toujours là
  et peut encore trouver des appareils sur le même réseau : la bibliothèque native, qui reste celle de TboiDroid Duo, lui répond. Il
  partira dans une version ultérieure, quand elle sera recompilée.
- Avec un mod autre qu'Enhanced Boss Bars ou External Item Descriptions, le jeu bloque les succès jusqu'à ce que tu battes Maman,
  comme sur PC.
- Les mods qui ont besoin de REPENTOGON, qui s'ajoute au jeu Windows, ne font ici presque rien. Le menu te dit lesquels.
- Beaucoup de mods à la fois ralentissent le jeu : avec une trentaine, environ 45 i/s dans une salle ordinaire sur une AYN Thor, mesurés
  avec TboiDroid Duo.
- Dans une autre langue que l'anglais, une partie du menu principal du jeu lui-même reste en anglais.

## Installer et jouer

1. Installe l'APK depuis les [Releases](../../releases). [Obtainium](https://github.com/ImranR98/Obtainium) peut aussi l'installer et
   le tenir à jour : ajoute `https://github.com/ygr671/isaacdroid` comme appli.
2. Sur le PC, dans Steam : clic droit sur le jeu, *Gérer*, *Parcourir les fichiers locaux*. Copie tout ce dossier, *The Binding of
   Isaac Rebirth*, sur ton appareil.
3. Ouvre IsaacDroid, touche **Importer les fichiers** et choisis le dossier. Tu peux ensuite effacer la copie.
4. Touche **Jouer**. La première fois, l'appli prépare le jeu à partir de ta copie (avec une barre de progression ; environ
   12 secondes sur une AYN Thor).

Pour apporter ta progression sans Steam Cloud, copie `rep+persistentgamedata1.dat` depuis `Steam\userdata\<un nombre>\250900\remote` (ou, sans Steam
Cloud, depuis `Documents\My Games\Binding of Isaac Repentance+`) et importe-le dans **Plus d'options**. Une sauvegarde de Rebirth,
Afterbirth, Afterbirth+ ou Repentance marche aussi : le jeu la convertit. L'appli garde une copie de ta progression à l'ouverture
du jeu, s'il y a du nouveau ; **Progression d'avant**, au même endroit, en remet une.
Active **Ouvrir le jeu directement** pour sauter le menu de démarrage ; touche l'écran ou appuie sur un bouton pendant l'ouverture
pour le retrouver.

### Pendant une partie

- **Les graines** s'écrivent avec le clavier d'Android, qui apparaît tout seul. Tu peux les coller.
- **Daily Run** : les classements ne montrent que tes propres parties, gardées sur l'appareil. Ce ne sont pas ceux de Steam, et rien
  n'y est envoyé.

Pour lire sur le jeu ce que fait chaque objet, il y a
[External Item Descriptions](https://steamcommunity.com/sharedfiles/filedetails/?id=836319872) : si tu y es abonné, il est dans le
dossier `mods` du jeu sur ton ordinateur. Copie son dossier sur l'appareil, puis *Mods*, *Ajouter un dossier*.

## Construire

Sous Linux, avec un JDK, Python 3, curl et le SDK Android (`platforms/android-35` et `build-tools/35.0.0`) :

```sh
export ANDROID_HOME=~/Android                         # l'emplacement de ton SDK
export KEYSTORE=ma-cle.jks KEYPASS=ma-cle.pass        # ta clé de signature, et un fichier avec son mot de passe
android/package_duo.sh out/IsaacDroid.apk
```

Sans `KEYSTORE`, l'APK est signé avec une clé créée pour l'occasion : il ne peut pas mettre à jour une appli signée avec une autre.

Les bibliothèques natives ne sont pas compilées ici : le script télécharge l'APK officiel de TboiDroid Duo 0.3.6, vérifie son
SHA-256 et les en extrait sans y toucher. Leur code source est
[celui de cette version](https://github.com/espi0207/tboidroid-duo/tree/v0.3.6). Leur compilation depuis ce dépôt est prévue pour la
v1.1.0.

Les tests : `android/test/ci.sh java` et `android/test/ci.sh c`.

## Comment ça marche

- **Traducteur** (`translator/`, `android/jit/`) : une crate Rust, avec [iced](https://github.com/icedland/iced) et
  [Cranelift](https://cranelift.dev), qui transforme en code ARM64 les fonctions x86 32 bits de ton `isaac-ng.exe`, environ 17 000.
  Toutes avant le premier lancement, le reste à la demande, et le résultat est gardé dans un fichier sur l'appareil.
- **Couche Windows** : ce que le jeu demande à Windows, à OpenGL et à Steam, avec une réponse côté Android. Elle vient des projets
  dont part celui-ci.
- **Appli Android** (`android/java/`) : le menu de démarrage, l'import et l'écran du jeu.

Ce qui a changé à chaque version : [`CHANGELOG.md`](CHANGELOG.md) (en anglais).

## Crédits

- [TboiDroid Duo](https://github.com/espi0207/tboidroid-duo), d'espi0207 : l'appli dont celle-ci est une version modifiée, avec son
  traducteur, son menu de démarrage et sa bibliothèque native.
- [tboi-recomp](https://github.com/caos-obliquo/tboi-recomp), de caos-obliquo, et les projets dont il part :
  [the-browsing-of-isaac](https://github.com/chiikabu/the-browsing-of-isaac) et
  [isaac-repentance-plus-native-aarch64](https://github.com/erofey88/isaac-repentance-plus-native-aarch64).
- Le client Steam qui envoie les succès et les sauvegardes : celui d'erofey88, du projet ci-dessus, avec quelques changements.
- Le son : [OpenAL Soft](https://github.com/kcat/openal-soft) (LGPL).
- Dans le traducteur : [Cranelift](https://cranelift.dev) (Apache 2.0 avec l'exception LLVM) et
  [iced-x86](https://github.com/icedland/iced) (MIT).
- Dans la bibliothèque native, ce qui gardait privé le jeu à plusieurs : [Monocypher](https://monocypher.org), de Loup Vaillant (CC0 ou
  BSD-2-Clause).
- [Enhanced Boss Bars](https://github.com/wofsauge/Enhanced-Boss-Bars), de Wofsauge (MIT) : l'un des deux mods qui ne bloquent pas
  les succès. L'appli ne l'apporte pas.
- L'emplacement des marques d'accomplissement dans une sauvegarde :
  [isaac-save-edit-script](https://github.com/jamesthejellyfish/isaac-save-edit-script) (MIT).
- Des sinus et des logarithmes identiques sur tous les appareils : [musl](https://musl.libc.org) (MIT).
- Les lettres du menu de démarrage : [National Park](https://github.com/benhoepner/National-Park) (SIL Open Font License).

## Usage de l'IA

Ce qu'IsaacDroid change dans TboiDroid Duo a été fait avec un assistant IA, [Claude Code](https://claude.com/claude-code) : il a écrit
l'essentiel du code, des tests et de la documentation, cette page comprise. La personne derrière le projet décide de ce qu'il faut
faire, l'essaie sur l'appareil et approuve tout ce qui est publié. Les consignes que suit l'assistant sont publiques :
[`CLAUDE.md`](CLAUDE.md) et [`.claude/agents/`](.claude/agents).

Cela ne dit rien de TboiDroid Duo ni des autres projets crédités plus haut : c'est à leurs auteurs d'en parler.

## Licence

Le code de ce dépôt est sous GPL-3.0 (voir [`LICENSE`](LICENSE)), comme les projets dont il vient. Tu peux faire ta propre version :
publie son code source sous la même licence, garde les crédits, et donne-lui son propre nom, sa propre icône et son propre
identifiant. Les composants tiers et leurs licences : [`NOTICE.md`](NOTICE.md). Le jeu, son code et ses données ne sont pas couverts
et restent la propriété de leurs détenteurs.
