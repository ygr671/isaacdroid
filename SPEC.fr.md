# IsaacDroid : spécification

*Traduction de [SPEC.md](SPEC.md). La version anglaise fait foi.*

## Ce que c'est
IsaacDroid est un portage personnel et non officiel pour Android (arm64) de **The Binding of Isaac: Repentance+**. C'est
une version modifiée de [TboiDroid Duo](https://github.com/espi0207/tboidroid-duo) v0.3.0, d'espi0207. La cible
principale est l'AYN Thor (Android 13). Le joueur apporte sa propre copie du jeu, achetée sur Steam (v1.9.7.22, seule version prise en charge).

## Ce que ce n'est pas
- Ce projet ne distribue **aucun code ni aucun fichier du jeu**. Le programme du jeu est traduit sur l'appareil, à partir
  du `isaac-ng.exe` du joueur.
- Ce n'est pas TboiDroid Duo. Ni espi0207 ni les propriétaires du jeu (Nicalis, Edmund McMillen) ne le cautionnent.
- Il ne garde pas ces fonctions de Duo : second écran, jeu à plusieurs, bibliothèque de mods.

## Contraintes
- **C-1** GPL-3.0. Les crédits sont conservés, dont NOTICE 7(b) : « Based on TboiDroid Duo by espi0207,
  https://github.com/espi0207/tboidroid-duo » figure dans le README et dans le texte « À propos » de l'appli.
- **C-2** Le projet est signalé comme version modifiée, avec la date (NOTICE 7(c)). Il a son propre nom, sa propre icône et son propre identifiant
  d'application, jamais « TboiDroid Duo » (7(e)).
- **C-3** Android 11 (API 30) ou plus récent, arm64-v8a uniquement.
- **C-4** Aucun fichier du jeu, aucun `isaac-ng.exe`, aucun code du jeu traduit ou « lifté », aucune sauvegarde ni aucune clé
  de signature dans git, dans les artefacts de la CI ou dans un APK.
- **C-5** *Retirée (2026-12-25) : TboiDroid Duo n'est plus installé sur la Thor. C-2 garde un identifiant d'application distinct.*

## Exigences

Chaque exigence a un critère d'acceptation (**CA**) vérifiable.

### v1.0.0 : IsaacDroid sur la bibliothèque native officielle
- **R-01 Identité.** Le nom de l'appli est « IsaacDroid » dans toutes les langues, et son identifiant est
  `io.github.ygr671.isaacdroid`. Il ne reste aucun identifiant `io.github.espi0207` dans le manifeste ni dans le code Java.
  *CA :* `aapt2 dump badging` montre l'identifiant et le nom, et `grep -r io.github.espi0207 android/AndroidManifest.xml android/java` ne trouve rien.
- **R-02 Catégorie jeu.** `android:appCategory="game"` est déclaré sur l'application.
  *CA :* l'attribut figure dans `aapt2 dump xmltree` du manifeste de l'APK.
- **R-03 Empaqueter sans recompiler le natif.** L'APK est construit à partir des `libisaac-1.9.7.22.so` et `libopenal.so`
  de l'APK officiel TboiDroid Duo 0.3.6, dont le SHA-256 est vérifié avec le `SHA256SUMS.txt` de la release.
  Un jeu d'une autre version, déjà importé ou en cours d'import, est refusé en disant laquelle il faut ; importer la
  bonne par-dessus garde les sauvegardes. Des langues ajoutées seules doivent aussi être de cette version.
  *CA :* la construction échoue si la somme diffère, et l'APK lance une partie sur la Thor. Après la mise à jour de
  l'appli sur un jeu de la version d'avant, *Jouer* est désactivé jusqu'à l'import de la v1.9.7.22, et les sauvegardes sont toujours là.
- **R-04 Plus de second écran.** `DuoPanel`, `PanelBack`, `android/assets/panel/`, `android/texts/`, leurs entrées dans
  le manifeste et la permission `REORDER_TASKS` sont retirés. L'appli n'ouvre ni fenêtre ni activité sur un autre
  écran : ce que montre l'écran du bas dépend de l'appareil.
  *CA :* l'APK n'a pas de `assets/panel/` ; `NativeBridge` ne déclare ni `panel*`, ni `setPanel*`, ni `saveSoon`, ni
  `menuState` ; sur la Thor, pendant une partie, `dumpsys activity activities` et `dumpsys window windows` ne montrent
  rien de l'appli sur l'écran du bas, les pièces, les bombes et les clés sont affichées sur l'écran du haut, et logcat
  ne montre aucun plantage.
- **R-05 Plus de jeu à plusieurs dans l'appli.** `Together`, ses entrées de menu, `meet/`, `pc-link/` et les permissions
  `ACCESS_WIFI_STATE` et `CHANGE_WIFI_MULTICAST_STATE` sont retirés ; `WAKE_LOCK` ne reste que pour R-14. L'appli n'appelle jamais les fonctions
  natives `net*` et ne contacte ni serveur de rendez-vous ni serveur STUN. Limite connue : la bibliothèque officielle
  répond encore au menu *Online* du jeu lui-même. Il n'est pas pris en charge en v1.0.x et part avec R-21.
  *CA :* `INTERNET` et `WAKE_LOCK` sont les seules permissions de l'APK ; le menu de démarrage n'a plus d'entrée *Jouer ensemble* ;
  `classes.dex` ne contient ni `workers.dev` ni `stun.` ; le README énonce la limite du menu *Online*.
- **R-06 Plus de bibliothèque de mods.** `ModLibrary`, `ModZip`, `BundledMods` et leurs tests sont retirés, ainsi que
  tout téléchargement de mod et l'ajout d'un ZIP. La page *Mods* reste pour les mods du joueur : lister, activer ou
  désactiver, supprimer, ajouter depuis un dossier. L'import Steam ne copie que le jeu, aucun mod. L'appli n'active plus
  les barres de charge du jeu. Les mods et les options déjà sur l'appareil ne sont pas modifiés. Ce dont le reste de
  l'appli a besoin dans ces classes (trouver le jeu, lire et écrire des fichiers, les copies des parties en cours,
  savoir quels mods bloquent les succès) passe d'abord dans `GameFiles`, une classe sans import Android.
  *CA :* `classes.dex` ne contient ni `gamebanana` ni `codeload.github.com` ; sur la Thor, un mod ajouté depuis un
  dossier apparaît dans le jeu, se désactive et se supprime, un mod installé avant la mise à jour est toujours listé, et
  un import Steam n'ajoute rien dans `mods/`.
- **R-07 Ce qui reste fonctionne.** Import depuis le dossier Steam, sauvegardes, sauvegarde en quittant puis Continue,
  contrôles tactiles, manette, langue, connexion à Steam, succès, mods du joueur, copies de la progression et
  des parties en cours.
  *CA :* la liste de tests sur l'appareil (plus bas) passe.
- **R-08 Temps de jeu sur Steam.** Avec un compte Steam connecté, le temps joué y est compté, comme avec le jeu sur PC ou
  dans GameNative : l'appli indique à Steam que le jeu est en cours, seulement tant qu'il est au premier plan et qu'il y a
  une connexion. Une partie en cours avec le même compte sur un autre appareil n'est pas interrompue. Sans compte, rien
  n'est envoyé. L'appli ne tient pas de compteur à elle.
  *CA :* des tests unitaires couvrent les messages et la connexion (premier plan et arrière-plan, connexion perdue, clé
  refusée, autre appareil). Sur la Thor, Steam confirme que le jeu 250900 est en cours, les heures du compte augmentent
  après une partie, pas pendant qu'il est en arrière-plan, et les succès partent toujours.
- **R-09 Détection par le lanceur.** Un lanceur comme Cocoon peut compter le temps de jeu.
  *CA :* sur l'écran principal, `IsaacActivity` est l'activité à l'état « resumed » pendant la partie
  (`dumpsys activity activities`), et l'appli n'a aucune activité sur un autre écran.
- **R-10 CI.** Sur les pull requests vers `main` et sur les push vers `main`, `features/**` et `hotfix/**`, un workflow
  GitHub Actions fait ces vérifications : fichiers interdits, compilation Java et tests unitaires, tests unitaires C qui
  n'ont pas besoin des en-têtes « liftés », compilation et tests du traducteur, et APK de contrôle. Le contenu de cet APK
  est listé et limité à `classes.dex`, `AndroidManifest.xml`, `resources.arsc`, `res/`, `assets/`, `META-INF/`,
  `lib/arm64-v8a/libisaac-1.9.7.22.so` et `lib/arm64-v8a/libopenal.so`.
  Il vérifie aussi que chaque méthode native déclarée en Java est dans la bibliothèque officielle et que les classes et
  méthodes Java cherchées par le code natif existent, et que chaque texte de l'appli est utilisé et présent dans les 5 langues avec les
  mêmes valeurs. L'APK de contrôle n'a pas de `assets/panel/`, ni rien dans `classes.dex` qui ouvre
  quelque chose sur un autre écran, qui joue à plusieurs ou qui télécharge des mods, ni d'autre permission qu'`INTERNET` et `WAKE_LOCK`. Ces contrôles ont leurs propres tests, sur des cas faux.
  *CA :* le workflow passe sur `main`, et un commit qui ajoute un `.exe` ou un `.dat`, une méthode native absente de la
  bibliothèque ou un texte dans une seule langue le fait échouer.
- **R-11 Release.** Uniquement sur un tag `vX.Y.Z` avec X ≥ 1 : les mêmes vérifications sont lancées, puis l'APK est signé
  avec la clé du projet (un secret du dépôt), et `IsaacDroid-X.Y.Z.apk` est publié avec `SHA256SUMS.txt` dans une release
  GitHub de ce fork. La branche `release`, qui ne partage aucun historique avec le code, sert ensuite d'index des
  releases, pour qu'elles soient faciles à retrouver : un README relie chaque release GitHub à son commit source, et
  `SHA256SUMS.txt` donne la somme de chaque APK. Aucun APK dans git : ils ne sont que dans les releases GitHub.
  *CA :* les tags v0.x ne déclenchent rien, l'APK publié par la release passe `apksigner verify`, et après la release la
  branche `release` a un commit `release: vX.Y.Z` qui la référence et donne sa somme.
- **R-12 Documentation.** README en anglais et en français : ce que c'est, comment l'installer et le construire, ce qui a
  été retiré, les crédits (C-1) et une section sur l'usage de l'IA.
  *CA :* chaque crédit listé dans NOTICE.md figure dans le README.

- **R-13 A valide, B revient en arrière.** À la manette, dans les menus de l'appli et dans ceux du jeu, selon la lettre du
  bouton, où qu'il soit. Pendant une partie, chaque bouton tire de son côté. Chaque manette a sa propre disposition, sans
  réglage : celles de Nintendo ont A à droite, celles d'Xbox l'ont en bas, et la croix de PlayStation compte comme un A en
  bas. Le réglage d'une console AYN ne vaut que pour sa propre manette. Limite connue : une manette qui se présente comme
  une Xbox (celles de 8BitDo en mode X-input) est prise pour une Xbox, et valide avec le bouton du bas.
  *CA :* des tests unitaires couvrent la disposition de chaque manette, dans les menus et pendant une partie ; sur la
  Thor, avec sa propre manette dans les deux dispositions, A valide et B revient en arrière dans les deux menus, et le tir
  est le même qu'avant dans les quatre directions.
- **R-14 Sauvegardes sur Steam Cloud.** Si le joueur l'active dans *Compte Steam* (c'est désactivé au départ), les trois
  sauvegardes sont les mêmes sur l'appareil et sur son Steam Cloud. Elles sont comparées avant de jouer, pendant 15
  secondes au plus, et *Jouer* une seconde fois commence sans attendre ; ce qui est nouveau sur l'appareil part en quittant
  le jeu. La progression d'une sauvegarde et sa partie en cours voyagent toujours ensemble. Si un seul côté a changé, il va
  vers l'autre. Si les deux ont changé, la première fois, ou si des secrets seraient perdus, le joueur choisit, et rien ne
  bouge d'ici là. Ce qui est remplacé est d'abord gardé. Une sauvegarde abîmée, ou qui n'est pas telle que le jeu l'a
  écrite, ne part pas, et une partie d'une version plus récente du jeu reste où elle est. En quittant le jeu, une sauvegarde a 30 secondes pour
  partir, et le menu le dit pendant ce temps ; *Jouer* l'attend, et *Jouer* une seconde fois non. Ce qu'une coupure laisse ouvert
  dans Steam est fermé la fois suivante. L'appareil n'est gardé éveillé que pendant le trajet d'une sauvegarde, 45 secondes
  au plus (`WAKE_LOCK`), et la présence d'un réseau se lit sans permission.
  *CA :* des tests unitaires couvrent chacun de ces cas, un envoi coupé à chaque étape et une sauvegarde qui change pendant
  l'envoi, et le client natif est essayé contre un Steam à nous. Avec un vrai compte, une sauvegarde va dans les deux sens
  entre la Thor et un PC, un conflit pose la question, et aucun envoi ne reste ouvert. Option désactivée, sans compte ou
  sans réseau, rien n'est envoyé et les sauvegardes ne changent pas.
- **R-15 Une partie coupée n'est pas perdue.** Le jeu ne continue une partie qu'avec la progression enregistrée avec elle.
  La bibliothèque native met les deux en place ensemble, et ce qu'une coupure laisse à moitié est terminé avant l'ouverture
  du jeu, et avant tout import ou retour en arrière. Une partie que le jeu ne sait pas lire revient de sa copie ; une partie
  finie, non. On ne revient pas à une partie d'avant à la main : le menu n'a pas de bouton pour ça. Importer une sauvegarde,
  ou revenir à une progression précédente, met de côté la partie en cours, qui revient une fois si cette progression
  revient. La bibliothèque ne se prend pas sans `Runs.java`.
  *CA :* des tests unitaires couvrent une écriture coupée à chaque étape et à n'importe quel moment, une partie abîmée, une
  partie rejetée, une partie finie, et un import après une coupure ; sur la Thor, une partie continue après l'arrêt forcé
  de l'appli.
- **R-16 Nom du joueur.** Avec un compte Steam connecté, le jeu et le menu de démarrage affichent son nom de profil, comme
  le jeu officiel, jamais l'identifiant de connexion, que l'appli ne garde pas. Steam le donne sur la connexion de R-08, et
  il sert à partir de la partie suivante : rien de plus n'est demandé, et le lancement du jeu n'attend pas. Il est donné au
  jeu par `DUO_NET_NAME`, pas par les fonctions natives `net*` (R-05). Pour le jeu, les accents sont retirés et le nom est
  coupé à 16 lettres. Sans compte, ou tant qu'aucun nom n'est connu ou qu'aucune de ses lettres ne peut être dessinée, le
  joueur est « Isaac » ; le menu dit « Steam » tant que le nom du compte connecté n'est pas connu. La déconnexion oublie le nom.
  *CA :* des tests unitaires couvrent la réception, la conservation et le nettoyage du nom, et un nom absent ou illisible
  n'empêche pas le temps de jeu de compter ; sur la Thor, la deuxième partie affiche le nom de profil, et « Isaac » après
  une déconnexion.

### v1.1.0 : compiler la bibliothèque native
- **R-20 Compilation native à l'identique.** `translator/` et `libisaac.so` sont compilés depuis les sources, avec les
  entrées et les versions documentées, et l'APK se comporte comme en v1.0.0.
  *CA :* la liste de tests sur l'appareil passe avec la bibliothèque recompilée.
- **R-21 Retrait côté natif.** Le code natif des fonctions retirées est supprimé : `duo_secure.c` si Steam n'en a pas
  besoin, la partie panneau de `native_lua_state_duo.c`, les fonctions natives de `NativeBridge` devenues inutiles, et
  leurs tests. `duo_net.c` est scindé, pas supprimé : statistiques (succès), horloge et utilisateur restent, avec les
  points d'entrée qui y mènent (`duo_net_interface`, `duo_net_boards`) ; salons, paquets et amis partent, et avec eux le
  menu *Online* du jeu, autant que possible. Les scores locaux de la partie quotidienne (`duo_board.c`) restent, sauf si
  R-22 les remplace.
  *CA :* la compilation ne produit aucun avertissement nouveau, et la liste de tests sur l'appareil passe.
- **R-22 Intégration Steam.** Données du compte Steam du joueur au-delà de la connexion et des succès, comme les
  classements de la partie quotidienne. À spécifier avant de commencer : quelles données, en lecture seule ou aussi
  envoyées, et ce qui se passe sans compte.

### v1.2.0 : manette
- **R-30 Zone morte du stick.** Pour la manette, la zone morte ajoutée par Duo (`dz()`, 8000/32767 par axe, dans
  `android/android_input.c`) est retirée. Celle du jeu est conservée.
  *CA :* stick au repos, Isaac ne bouge pas, et une légère poussée le fait avancer lentement.
- **R-31 Vibrations.** À spécifier avant de commencer.

### Plus tard, uniquement sur demande
- Zoom optionnel comme sur Switch (vue 852x480, `ISAAC_NATIVE_FULLSCREEN_VIEW`), désactivé par défaut.
- Rendu interne en 1920x1080 au lieu de 960x540.

## Liste de tests sur l'appareil (à chaque APK)
1. Lancer l'appli depuis son icône dans le lanceur.
2. Jouer une run de quelques salles, à la manette et au tactile.
3. Regarder l'écran du bas de la Thor : rien d'IsaacDroid n'y apparaît. Le toucher : la manette commande toujours
   le jeu, au plus tard après un toucher sur l'écran du haut.
4. Sauvegarder et quitter, rouvrir, puis Continue.
5. Mettre l'appareil en veille pendant une run, le réveiller et continuer à jouer.
6. Aucun plantage, ANR ou erreur fatale dans `adb logcat`.
