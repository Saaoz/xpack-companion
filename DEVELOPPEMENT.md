# XPack Companion — développement

> Documentation technique du mod (en français). Le README présente le mod aux joueurs ; ce fichier explique comment il est construit. Les numéros (#34, #80…) renvoient aux issues du dépôt privé du site XPack, d’où vient l’historique de ce code.

Mod **client uniquement** qui envoie en temps réel tes progrès Minecraft à XPack et prévient avant toute triche. Les modpacks n'ont **jamais** à le déclarer comme dépendance :
- un serveur sans le mod accepte le joueur ;
- un modpack sans le mod fonctionne normalement.

| Loader | Minecraft | Jar |
|---|---|---|
| Fabric (sans Fabric API) | 1.21.1 | `fabric/1.21.1/build/libs/xpack-companion-fabric-1.21.1-<version>.jar` |
| Fabric (sans Fabric API) | 1.20 et 1.20.1 (Java 17) | `fabric/1.20.1/build/libs/xpack-companion-fabric-1.20.1-<version>.jar` |
| Fabric (sans Fabric API) | 1.19.2 (Java 17) | `fabric/1.19.2/build/libs/xpack-companion-fabric-1.19.2-<version>.jar` (voir « Fabric 1.19.2 ») |
| Fabric (sans Fabric API) | 1.20.4 (Java 17) | `fabric/1.20.4/build/libs/xpack-companion-fabric-1.20.4-<version>.jar` (voir « Fabric 1.20.4 ») |
| Fabric (sans Fabric API) | 1.18.2 (Java 17) | `fabric/1.18.2/build/libs/xpack-companion-fabric-1.18.2-<version>.jar` (voir « Fabric 1.18.2 ») |
| Fabric (sans Fabric API) | 1.21.11 | `fabric/1.21.11/build/libs/xpack-companion-fabric-1.21.11-<version>.jar` (voir « Fabric 1.21.11 ») |
| Fabric (sans Fabric API) | 1.21.9 à 1.21.10 | `fabric/1.21.10/build/libs/xpack-companion-fabric-1.21.10-<version>.jar` (voir « Fabric 1.21.9 à 1.21.10 ») |
| Fabric (sans Fabric API) | 1.21.4 | `fabric/1.21.4/build/libs/xpack-companion-fabric-1.21.4-<version>.jar` (voir « Fabric 1.21.4 ») |
| Fabric (sans Fabric API) | 1.21.5 | `fabric/1.21.5/build/libs/xpack-companion-fabric-1.21.5-<version>.jar` (voir « Fabric 1.21.5 ») |
| Fabric (sans Fabric API) | 1.21.2 à 1.21.3 | `fabric/1.21.3/build/libs/xpack-companion-fabric-1.21.3-<version>.jar` (un seul jar, voir « Fabric 1.21.2 à 1.21.3 ») |
| Fabric (sans Fabric API) | 1.21.6 à 1.21.8 | `fabric/1.21.8/build/libs/xpack-companion-fabric-1.21.8-<version>.jar` (un seul jar, voir « Fabric 1.21.6 à 1.21.8 ») |
| NeoForge | 1.21.1 | `neoforge/1.21.1/build/libs/xpack-companion-neoforge-1.21.1-<version>.jar` |
| NeoForge | 1.21.11 | `neoforge/1.21.11/build/libs/xpack-companion-neoforge-1.21.11-<version>.jar` (voir « NeoForge 1.21.4 à 1.21.11 ») |
| NeoForge | 1.21.9 à 1.21.10 | `neoforge/1.21.10/build/libs/xpack-companion-neoforge-1.21.10-<version>.jar` (un seul jar) |
| NeoForge | 1.21.6 à 1.21.8 | `neoforge/1.21.8/build/libs/xpack-companion-neoforge-1.21.8-<version>.jar` (un seul jar) |
| NeoForge | 1.21.4 | `neoforge/1.21.4/build/libs/xpack-companion-neoforge-1.21.4-<version>.jar` |
| Forge | 1.21.1 (Java 21) | `forge/1.21.1/build/libs/xpack-companion-forge-1.21.1-<version>.jar` (ForgeGradle 6, pas ModDevGradle ; noms officiels de Mojang, sans remappage) ; voir « Portages Forge » |
| Forge et NeoForge | 1.20.1 (Java 17) | `forge/1.20.1/build/libs/xpack-companion-forge-1.20.1-<version>.jar` (remappé pour Forge : c'est celui-là qu'il faut distribuer, pas celui de `build/devlibs`) ; un jar, deux loaders (voir plus bas) |
| Forge | 1.19.2 (Java 17) | `forge/1.19.2/build/libs/xpack-companion-forge-1.19.2-<version>.jar` (remappé, comme 1.20.1) ; voir « Portages Forge » |
| Forge | 1.18.2 et 1.18.1 (Java 17) | `forge/1.18.2/build/libs/xpack-companion-forge-1.18.2-<version>.jar` (remappé) ; voir « Portages Forge » |
| Forge | 1.16.5 (Java 8) | `forge/1.16.5/build/libs/xpack-companion-forge-1.16.5-<version>.jar` (projet à part, Architectury Loom : `cd forge/1.16.5 && ./gradlew build`) ; voir « Portages Forge » |

## Un jar, deux loaders : Forge et NeoForge 1.20.1 (#21)

NeoForge 1.20.1 (47.1.x) est un dérivé de Forge 47 : mêmes paquets `net.minecraftforge`, même `mods.toml`, même `javafml`, mêmes noms SRG au lancement (les mixins et leur refmap valent donc pour les deux). Le jar Forge 1.20.1 n'a pas de version dédiée.

Vérifié sans lancer le jeu : `forge_version` remplacé temporairement par Forge `1.20.1-47.1.0` (la plus ancienne 47.1.x), `./gradlew :forge:build` passe, donc aucune API apparue en 47.2 à 47.4 n'est utilisée. Les seules API Forge appelées (`ModLoadingContext`, `IExtensionPoint.DisplayTest`, `NetworkConstants`, `ConfigScreenHandler`, `ModList`, `FMLPaths`, `FMLEnvironment`, `IModInfo`) existent depuis Forge 47.0. Le `mods.toml` déclare `loaderVersion` et la dépendance `forge` en `[47,)`, et NeoForge 1.20.1 se présente comme le mod `forge` en 47.1.x : aucune borne à baisser. Le build officiel reste sur Forge 47.4.28. Si une future modification utilise une API de Forge 47.2 ou plus, refaire ce contrôle (ou prévoir un jar NeoForge 1.20.1 dédié).

Non vérifié en jeu : voir `docs/PROCHAINE-VERSION-MOD.md` du dépôt XPack.

## Mixins obligatoires et facultatifs

Un mixin obligatoire dont le point d'injection ne correspond plus fait planter le jeu au démarrage. Le mod est donc coupé en deux fichiers : `xpack.mixins.json` (obligatoire : `MinecraftMixin`, `ClientAdvancementsMixin`, et dans `ClientPacketListenerMixin` les commandes `sendCommand` / `sendUnsignedCommand`, indispensables à l'anti-triche) et `xpack.optional.mixins.json` (`"required": false`, `defaultRequire` à 0 : badge, bouton du menu pause, suggestions /xpack, toasts placés et chrono, minage). Si un mixin facultatif ne s'applique pas, il est ignoré avec un avertissement et le mod fonctionne sans (repli dans le code : toasts dans la file du jeu, pas de badge). `handleAwardStats` et `handleTakeItemEntity` sont aussi en `require = 0`. Avant de livrer, démarrer chaque loader.

## Ce que fait le mod

- **Liaison du compte** (#34) : uniquement depuis les réglages (menu pause → ⚙, ou `/xpack settings`, aussi au menu principal). Le code s'y affiche avec **Ouvrir le site** (`/link?code=…` prérempli, le site demande « Lier le compte Minecraft *Steve* ? ») et **Copier le code**. Dans le chat, un seul rappel par lancement (« lie ton compte via ⚙ »), jamais de code ni de lien. Un code expiré n'est pas relancé tout seul.
- **Mondes de test** : un monde que le mod découvre en créatif (ou en spectateur, ou créé en mode créatif) est un monde de test. Le joueur peut aussi en déclarer un depuis les réglages. Dans ces mondes, **rien n'est envoyé et rien n'est signalé** : ni succès, ni pénalité. C'est définitif pour le monde concerné, et les autres mondes ne changent pas. En revanche, un monde déjà suivi qui passe en créatif reste suivi et devient « signalé ».
- **Bouton ⚙ dans le menu pause** : réglages, liaison, déliaison, monde de test, contacter le support.
- **Place du bouton ⚙ (#78)** : le ⚙, le bouton Équipe (multijoueur) et le badge forment un seul bloc, en haut à gauche par défaut (à 4 pixels des bords, comme avant). Réglages → « Déplacer le bouton XPack… » ouvre un aperçu du menu pause où le bloc se glisse à la souris une fois déverrouillé (verrouillé à chaque ouverture) ; quatre boutons placent le bloc dans un coin (aussi les touches 1 à 4, et R pour réinitialiser). Le calcul est dans `common/…/core/PauseButtonLayout` (pur, testé, Java 8, partagé par toutes les versions) : la position est rangée par rapport au coin le plus proche (`pauseButtonCorner`, `pauseButtonDx`, `pauseButtonDy` dans `config/xpack.json`), le bloc est toujours ramené dans l'écran, et une valeur absente, inconnue ou hors limites redonne la place d'origine. Côté droit, l'ordre est inversé (badge, Équipe, ⚙) pour que le badge ne soit pas coupé ; la largeur du badge réservée est celle de son plus long texte, pour que le bloc ne bouge pas quand l'état change. Le badge se pose désormais à droite du bouton Équipe au lieu de passer dessus. Écran : `PauseButtonScreen` (`shared/commun`, `forge/legacy` pour 1.12.2 et 1.7.10) ; la souris passe par les charnières `XScreen.mouseDown/mouseDrag/mouseUp` (la signature change en 1.21.9, voir les `XScreen` des couches) et `LegacyGuiScreen.mouseUp`. Les réglages restent accessibles par `/xpack settings` quelle que soit la position.
- **Détection automatique sans blocage** : créatif, spectateur, invulnérabilité (le vol n'est pas détecté), mod interdit. Une notification reste 20 s : « Ce monde n'est plus comptabilisé », avec la raison et le renvoi vers le support (plus de touche dédiée depuis #45 : K est prise par trop de mods ; un ancien `supportKey` dans `config/xpack.json` est ignoré). Le même message s'affiche dans le chat, avec un lien cliquable. Les commandes de triche gardent leur écran de confirmation.
- **Support** : le joueur voit ce qui part (détections, modpack, versions, liste des mods ; jamais le chat, le journal du jeu ni ses fichiers) et ajoute un message. La demande arrive par e-mail à l'équipe, et la réponse va à l'e-mail du compte XPack. Il faut un compte lié.

### Commandes (dans le chat, traitées par le mod, jamais envoyées au serveur)

| Commande | Rôle |
|---|---|
| `/xpack diagnostic` | Copie, anonymisés, les fichiers du lanceur qui décrivent le modpack dans `<instance>/xpack-diagnostic/diagnostic-<date>/`, avec la liste des mods et ce que le mod a détecté. Un lien du chat ouvre le dossier. C'est ce dossier qu'il faut envoyer pour les tests de détection |
| `/xpack check` | Pour chaque autre joueur connecté : mod XPack « installé et lié », « installé, compte non lié » ou « non détecté » (#126). Les succès d'équipe ne sont vérifiés que si tout le groupe a le mod lié ; un rappel s'affiche une fois par jour quand on joue à plusieurs, et à chaque équipe rejointe |
| `/xpack support` | Écran de contact du support |
| `/xpack settings` | Réglages du mod |
| `/xpack` ou `/xpack help` | Aide : une ligne par commande, cliquable. Les commandes sont proposées en suggestion pendant la saisie, comme celles des autres mods (ajoutées à l'arbre de commandes du client) |
- **Les progrès du modpack sont les succès** (#80) : le mod envoie l'arbre des progrès tel que le jeu l'affiche (titres et descriptions du jeu et des mods, dans la langue du joueur). En solo, c'est l'arbre complet (progrès cachés compris) ; en multijoueur, ce que le serveur a rendu visible. Points : progrès 5, objectif 10, défi 25.
- **Progrès en temps réel** (#35) : lus dans les paquets que le serveur envoie au client, donc aussi sur un serveur distant sans mod. Le premier paquet (état complet) est envoyé comme « instantané », non vérifié.
- **Speedrun** (désactivé par défaut) : option à activer dans les réglages (bouton « Speedrun… ») ou par `/xpack speedrun`. Tant qu'elle est désactivée, le mod n'affiche aucun chrono, n'écoute aucune touche et ne lance aucune run. Une fois activée, un nouveau monde en solo démarre le chrono selon le mode choisi (tout auto, fin auto, début auto, tout manuel) ; un monde déjà ouvert n'est pas concerné. Un chrono retrouvé à l'entrée d'un monde (tous modes) reste en pause et repart au premier déplacement, une fois le terrain chargé ; les ticks de l'écran de chargement ne comptent jamais ; l'état est sauvegardé toutes les 30 s (écriture hors du fil du jeu) en plus de la sortie du monde. Seule la run « tout auto » peut être classée ; les autres sont des chronos libres, exportables (JSON, CSV, LiveSplit, texte pour speedrun.com).
- **Statistiques** (#36) : demandées au serveur toutes les 60 s, seulement celles utilisées par les succès du modpack.
- **File d'envoi** (#37) : lots toutes les 60 s par défaut, cadence annoncée par le serveur (30 s – 5 min, #89), présence jointe au lot, reprise en cas de coupure, événements non envoyés sauvegardés dans le monde.
- **Identification du modpack** (#38) : `modrinth.index.json`, base de la Modrinth App, `minecraftinstance.json` (CurseForge), `manifest.json`, `instance.cfg` (Prism), `instance.json` (ATLauncher, FTB App), sinon empreinte de la liste de mods.
- **HTTPS sur vieux Java** (`Tls`) : Prism livre Java 8u51, qui ne connaît pas la racine de Let's Encrypt. Le mod ajoute ISRG Root X1 et X2 à celles de Java, pour ses seules requêtes ; chaîne, dates et nom du serveur restent vérifiés. Rien ne change dès que Java connaît X1 (8u141 et plus).
- **Anti-triche** (#43, #44, #47, #48) :
  - alerte avant toute commande de triche, y compris F3+F4 ;
  - détection du mode créatif ou spectateur, de l'invulnérabilité en survie (le vol n'est pas détecté) ;
  - un monde signalé le reste, et le serveur fait foi.
- **Toast** « Succès XPack » (#39) et messages en français et en anglais.
- **Son des succès** (#59), joué avec le toast. Quatre sons au choix (gourmand par défaut, carillon, cloche, fanfare) ou coupé, avec un volume réglable. Plus le succès est rare, plus le son est marqué. Ce sont des sons du jeu : ils marchent aussi sur Fabric sans Fabric API. Le bouton **▶** des réglages fait écouter chaque rareté, de commune à légendaire.

## Structure

```
versions.json  La liste unique des versions : un objet par jar (loader, version, dossier, sous-projet Gradle, JDK).
               settings.gradle en tire les sous-projets du build racine ; la CI la lira aussi (#60).
common/        Logique pure Java, sans Minecraft : règles, intégrité, file, API, détection du modpack. Tests JUnit.
               Compilée en --release 8 (elle sert aussi les ports 1.12.2 et 1.7.10).
spec/          Règles anti-triche et fixtures, partagées avec le site et l'API (voir plus bas).
shared/        Code Minecraft vanilla (noms Mojang) commun à tous les loaders : mixins, écrans, toasts, textes.
  commun/      Minecraft 1.20 et plus (java/ et resources/, dont les fichiers de langue).
  <version>/   Une couche par version du jeu (1.16.5, 1.18.2 … 1.21.11, 26.1 … 26.4) : seulement ce qui change.
               Chaque build.gradle empile ses couches, la plus prioritaire d'abord : un fichier d'une couche remplace
               celui du même chemin dans les suivantes. Ex. Fabric 1.21.5 = 1.21.5, 1.21.4, 1.21.1, commun.
               Une couche porte le nom de la version où l'appel change ; elle peut servir à plusieurs loaders
               (shared/1.20.1 : Forge 1.20.1, Fabric 1.20.1, Forge 1.19.2…). C'est pourquoi elle n'est pas sous un loader.
fabric/
  commun/      Point d'entrée Fabric et Mod Menu (java/), communs à toutes les versions Fabric.
  1.21.1/      Fabric 1.21.1 (+ run « smoke » pour le test de bout en bout). Sous-projet :fabric.
  1.20.1/      Fabric 1.20.1, voir « Fabric 1.20.1 ». Sous-projet :fabric1201.
  1.19.2/      Fabric 1.19.2, voir « Fabric 1.19.2 ». Couches 1.19.2, 1.20.1, commun. Sous-projet :fabric1192.
  1.20.4/      Fabric 1.20.4, voir « Fabric 1.20.4 ». Couches 1.20.4, 1.20.1, commun. Sous-projet :fabric1204.
  1.18.2/      Fabric 1.18.2, voir « Fabric 1.18.2 ». Couches 1.18.2, 1.19.2, 1.20.1, commun. Sous-projet :fabric1182.
  1.21.3/      Fabric 1.21.2 à 1.21.3, un jar. Couches 1.21.4, 1.21.1, commun (aucune couche propre).
  1.21.4/      Fabric 1.21.4. Couches 1.21.4, 1.21.1, commun.
  1.21.5/      Fabric 1.21.5. Couches 1.21.5, 1.21.4, 1.21.1, commun.
  1.21.8/      Fabric 1.21.6 à 1.21.8, un jar. Couches 1.21.6, 1.21.10, 1.21.11, commun.
  1.21.10/     Fabric 1.21.9 à 1.21.10, un jar. Couches 1.21.10, 1.21.11, commun.
  1.21.11/     Fabric 1.21.11. Couches 1.21.11, commun.
  26.x/        Fabric 26.1 à 26.4 : projet Gradle à part (Gradle 9.8, Java 25), quatre jars, voir « Fabric 26.x ».
forge/
  legacy/      Code commun des ports 1.12.2 et 1.7.10 (java/, Java 8, package net.xpack.companion.legacy) : écrans, textes,
               affichage, suggestions du chat. Compilé par chacun des deux projets (srcDir dans leur build.gradle). Ce qui
               dépend de l'API du jeu passe par deux classes qui existent sous le même nom dans chaque port : `Platform`
               (pont vers Client/Sounds/Toasts) et `LegacyGuiScreen` (base des écrans). Une correction d'un écran ou d'un
               texte se fait donc une seule fois ici ; `Client*`, `Toasts*`, `Sounds*`, `PacketSpy`, `XPackCommand` restent par version.
  1.7.10/      Projet à part (RetroFuturaGradle, JDK 25 + JDK 8), voir « Portage 1.7.10 ».
  1.12.2/      Projet à part (ForgeGradle 2.3, JDK 8), voir « Portage 1.12.2 ».
  1.16.5/      Projet à part (Architectury Loom, compilé en --release 8). Couches 1.16.5, 1.18.2, 1.19.2, 1.20.1, commun.
  1.18.2/      Forge 1.18.1 et 1.18.2 (ModDevGradle « legacyforge »). Sous-projet :forge1182.
  1.19.2/      Forge 1.19.2 (même outil). Sous-projet :forge1192.
  1.20.1/      Forge 1.20.1 (ModDevGradle « legacyforge » : remappage SRG et refmap des mixins). Sous-projet :forge.
  1.21.1/      Forge 1.21.1 (ForgeGradle 6, noms officiels de Mojang, ni remappage ni refmap). Sous-projet :forge1211.
neoforge/
  1.21.1/      NeoForge 1.21.1. Sous-projet :neoforge.
  1.21.4/      NeoForge 1.21.4. Couches 1.21.4, 1.21.1, commun. Sous-projet :neoforge12104.
  1.21.8/      NeoForge 1.21.6 à 1.21.8, un jar. Couches 1.21.6, 1.21.10, 1.21.11, commun. Sous-projet :neoforge12108.
  1.21.10/     NeoForge 1.21.9 à 1.21.10, un jar. Couches 1.21.10, 1.21.11, commun. Sous-projet :neoforge12110.
  1.21.11/     NeoForge 1.21.11. Couches 1.21.11, commun. Sous-projet :neoforge12111.
scripts/       Série de tests locale, jars de test, tests en jeu dans Docker (jeu-docker/).
```

Les sous-projets du build racine gardent leur ancien nom Gradle (`:fabric12105`, `:forge1192`…) : seuls les dossiers ont changé.
Ajouter une version = un objet dans `versions.json`, son dossier sous le loader, et sa couche sous `shared/` si des appels changent.

Les règles anti-triche viennent de `spec/integrity-rules.json`, le même fichier que le site et l’API XPack (copie synchronisée depuis le dépôt du site). `spec/launcher-fixtures/` contient des fichiers réels de lanceurs pour les tests de détection du modpack.

## Commandes

```bash
./gradlew :common:test          # tests unitaires du cœur
./gradlew build                 # jars Fabric et NeoForge (1.21.1) et Forge (1.20.1)
./gradlew :forge:build          # jar Forge 1.20.1 seul (Windows : .\gradlew.bat :forge:build)
./gradlew :forge1192:build      # jar Forge 1.19.2 seul (aussi construit par ./gradlew build)
./gradlew :forge1182:build      # jar Forge 1.18.2 (et 1.18.1) seul
./gradlew :forge1211:build      # jar Forge 1.21.1 seul (aussi construit par ./gradlew build)
./gradlew :fabric12111:build     # jar Fabric 1.21.11 seul (aussi construit par ./gradlew build)
cd forge/1.16.5 && ./gradlew build   # jar Forge 1.16.5 (projet à part, pas construit par ./gradlew build)
cd fabric/26.x && ./gradlew build -Pfabric26_minecraft_version=26.4   # un jar Fabric 26.x (JDK 25 ; aussi 26.1.2, 26.2, 26.3)
```

> **Attention : `./gradlew build` ne construit pas 1.16.5, 1.12.2, 1.7.10 ni Fabric 26.x.** `forge/1.16.5/`, `forge/1.12.2/`, `forge/1.7.10/` et `fabric/26.x/` sont des projets Gradle à part (sections plus bas) : sans les reconstruire, leurs jars locaux restent ceux de la version précédente (#209). Pour tester une version, prendre les 5 jars du workflow « Publish » (artefacts) ou de la release GitHub, ou lancer `./gradlew build` dans chacun de ces dossiers. Le plus simple : `scripts/jars-de-test.sh` (voir « Jars de test »).

### Série de tests locale

`scripts/test-local.sh` regroupe les vérifications à passer avant d'ouvrir une PR. Elle ne demande ni compte, ni API XPack, ni dépôt privé.

```bash
scripts/test-local.sh            # rapide et hors ligne (défaut), ~1 min
scripts/test-local.sh --jeu      # en plus : lance le vrai client et le surveille
scripts/test-local.sh --jeu-seul # uniquement la partie en jeu
```

Sous Windows, la lancer depuis Git Bash.

La passe rapide cherche les **erreurs** avant qu'elles n'arrivent en jeu : marqueurs de fusion oubliés, clés de langue absentes d'une des deux langues ou citées par le code sans traduction (le bouton afficherait `xpack.settings.x` au lieu de son libellé), classes de mixin citées par un `mixins.json` mais inexistantes (le jeu ne démarre pas), tests unitaires du cœur, puis compilation de toutes les cibles (dont Forge 1.16.5, garde-fou du code partagé en Java 8). Les portages 1.12.2, 1.7.10 et Fabric 26.x sont ignorés avec un avertissement si les JDK qu'ils exigent (8 et 25) sont absents de la machine.

La passe `--jeu` lance `:fabric:runSmoke` et surveille le journal :

| Cherche | Comment |
|---|---|
| **Crash** | rapport dans `fabric/run-smoke/crash-reports/`, ou code de sortie non nul |
| **Erreur** | exception citant `xpack` dans le journal, ou ligne `[SMOKE] FAIL` écrite par le scénario |
| **Gel** | plus aucune ligne de journal pendant `XPACK_GEL_S` secondes (150 par défaut), ou durée totale au-delà de `XPACK_LIMITE_S` (900) ; en plus, `SmokeTest` abandonne de lui-même une étape qui n'aboutit pas en 2 minutes, en disant laquelle |
| **Option inutilisable** | à la fin du scénario, `SmokeTest` ouvre les écrans réglages, support, équipe et speedrun et vérifie chaque option : libellé traduit, taille non nulle, position dans l'écran, et, pour les boutons à valeurs, que les presser ne lève pas d'exception. Les boutons simples ne sont pas pressés : certains délient le compte ou ouvrent le navigateur |

Le premier lancement a besoin du réseau (le jeu télécharge ses ressources). Tout est écrit dans `scripts/.sortie/`, ignoré par git.

### Jars de test : un dossier par commit (#43)

**`scripts/test-local.sh` ne fait que compiler** : il ne refabrique pas les jars de `*/build/libs/`, qui peuvent donc dater d'un autre commit. Pour fabriquer les jars à donner aux testeurs :

```bash
scripts/jars-de-test.sh
```

Il lance `./gradlew build` à la racine (Fabric 1.21.1, 1.20.1, 1.20.4 et 1.18.2, NeoForge 1.21.1, 1.21.11, 1.21.9-1.21.10, 1.21.6-1.21.8 et 1.21.4, Forge 1.21.1, 1.20.1, 1.19.2, 1.18.2), puis `forge1165`, `forge1122` (JDK 8), `forge1710` (JDK 25) et les quatre jars de `fabric26` (JDK 25), avec la même détection de JDK que `test-local.sh` : une version sans son JDK est signalée et sautée. Les jars (sans `-sources` ni `-dev`) sont copiés dans `build/test-jars/<sha court>/` (suffixe `-dirty` si l'arbre a des modifications non commitées : commiter avant d'envoyer des jars), puis listés. Gradle y tourne en `--offline` (`XPACK_EN_LIGNE=1` pour l'autoriser à télécharger).

Le commit est écrit dans chaque jar au build (`gradle/build-info.gradle`, appliqué par chaque loader : ressource `xpack/build-info.properties`, y compris en 1.12.2 et 1.7.10) et `/xpack diagnostic` l'affiche (« Commit : … ») et l'écrit dans le résumé du dossier produit. Le testeur compare avec le commit demandé. Un build sans git (archive) n'échoue pas : le commit vaut « inconnu ».

### Test de bout en bout

Le test de bout en bout (`smoke_test.py`) vit dans le dépôt du site XPack, car il démarre l’API XPack (privée) :
1. démarre l’API ;
2. lie un joueur de test ;
3. génère un monde avec le serveur officiel ;
4. lance le client Fabric sans écran (`xvfb-run`, rendu logiciel Mesa) avec `-Dxpack.smoke=true`.

Le mod tape alors `/give`, vérifie l'écran d'alerte, confirme, s'accorde deux progrès puis quitte. Le script vérifie ensuite, côté API, la session, les événements, le statut « signalé » et le succès débloqué.

**Garde-fou :** `-Dxpack.smoke=true` ne suffit pas. `SmokeTest` ne s'active que si le code tourne depuis un dossier de classes (espace de travail Gradle, tâche `runSmoke`), jamais depuis un jar : un jar de release, même lancé avec cet argument par un profil de lanceur, ne peut pas accepter le consentement ni confirmer l'alerte à la place du joueur.

Prérequis : Java 21, Node 20+, `xvfb-run`, Mesa, et `pip install nbtlib`.

### CI : workflow « Mod » (#60)

Un seul workflow, `.github/workflows/mod.yml`, remplace « Build », « Portages Forge », « Runtime test » et « Tests en jeu (Docker) ». Son premier job, **Plan** (`scripts/ci/plan.mjs`, quelques secondes, aucun téléchargement), lit `versions.json` et les fichiers modifiés, puis décide :

| Fichiers modifiés (PR) | Construits | Lancés en jeu |
|---|---|---|
| dossier d'une version (`fabric/1.21.5/…`) | cette version | cette version |
| couche `shared/<version>/…` | les versions qui empilent cette couche | les mêmes |
| dossier partagé (`fabric/commun/…`, `forge/legacy/…`) | les versions qui le compilent | les mêmes |
| `common/`, `spec/`, `shared/commun/`, Gradle racine, `versions.json`, la CI | les 19 jars (+ tests du cœur) | une version par loader (`representant`), variantes du scénario comprises |
| `scripts/jeu-docker/`, `scripts/jars-de-test.sh` | les représentants | les représentants (+ variantes) |
| docs, `release-notes/`, README | rien | rien |

- **Fusion sur `main`** : rien, la PR a déjà tout vérifié. Exception : si les dépendances changent (un `build.gradle`, un `gradle.properties`, `settings.gradle`, `gradle/`, `versions.json`), tout est reconstruit une fois. C'est ce qui remplit le cache Gradle, qui n'est écrit que depuis `main` et que les PR relisent : moins de téléchargements, donc moins de « 429 Too Many Requests » de Maven Central.
- **Rebuild à la demande** : Actions → **Mod** → Run workflow, avec `versions` (ids de `versions.json` séparés par des espaces, ou `tous`), `raison` (obligatoire, écrite en tête du résumé du run) et `jeu` (lancer aussi les tests en jeu).
- **Build racine** : un seul job pour tous ses sous-projets retenus, avec `--configure-on-demand` (seuls les sous-projets demandés sont configurés, donc seules leurs dépendances sont téléchargées). Chaque projet à part (1.7.10, 1.12.2, 1.16.5, chaque plage 26.x) a son job.
- **Tests en jeu** : lancés même si un autre jar n'a pas pu être construit ; une version sans jar échoue visiblement.
- **Versions du jeu en plus (`jeuAussi`, #72)** : un jar couvre souvent plusieurs versions de Minecraft (Fabric 1.21.1 couvre aussi la 1.21), mais le test en jeu lit la version dans le nom du jar. Le champ facultatif `"jeuAussi": ["1.21"]` d'une version de `versions.json` ajoute des lancements du MÊME jar sur d'autres versions du jeu, par `lancer.sh --mc` : ids `fabric-1.21`, `neoforge-1.21` (job « En jeu fabric-1.21 », artefact `jeu-fabric-1.21`). Ils partent quand un fichier propre de la version change (dossier, couche, partage) ou quand elle est demandée au bouton « Run workflow » ; pas quand elle n'est lancée que comme représentant pour du code commun. Un id en double est refusé par le plan. Gradle ignore ce champ. La sortie `jeu` du plan est une liste d'objets `{version, jar, mc}` (`mc` vide = lancement normal). Versions couvertes en plus : 1.21 (jars Fabric et NeoForge 1.21.1, #72) ; 1.21.6 et 1.21.7 (jars Fabric et NeoForge 1.21.8, #73 et #74) ; 26.1 et 26.1.1 (jar Fabric 26.1.2, #75 et #76).
- **Mod Menu** n'est cherché que chez TerraformersMC (`exclusiveContent`) : avant, Gradle le demandait d'abord à Maven Central, qui ne l'a pas, et un 429 y faisait échouer le build.
- **Maven Central passe par le miroir Google** (`gradle/maven-central.gradle`, appliqué par `gradle/versions.gradle`) : l'adresse de tout dépôt Maven Central est réécrite, y compris ceux qu'ajoutent Fabric Loom, Architectury Loom ou ModDevGradle (Forge 1.16.5 échouait sur un 429 pour ASM). Le vrai Maven Central reste en dernier recours. Forge 1.12.2 et 1.7.10 gardent leurs dépôts.
- Ajouter une version : un objet dans `versions.json`, rien à changer dans le workflow.

Simuler le plan en local :

```bash
node scripts/ci/plan.mjs --base origin/main                                  # comme une PR
node scripts/ci/plan.mjs --fichiers shared/1.21.4/java/X.java README.md       # fichiers donnés
node scripts/ci/plan.mjs --versions "forge-1.16.5 fabric-26.3" --raison "…"  # comme le bouton
```

Le scénario sans écran le plus court (`-Dxpack.smoke.ci=true`) reste dans le mod : le client rejoint un monde solo, le mod accorde `minecraft:story/root` via le serveur intégré et écrit `XPACK SMOKE OK` dans `run/logs/latest.log` quand le mixin le détecte (code dans `SmokeTest`, inactif sans la propriété **et** sans l'API locale `http://localhost:8787` : un modpack ou un profil de lanceur qui passerait l'argument à un joueur ne fait rien, pas même refuser le consentement, #13). Les tests en jeu Docker ci-dessous le jouent, avec le reste du scénario.

### Test en jeu local sans écran : les 19 jars dans Docker (#49)

Sans minutes GitHub Actions : les jars de `scripts/jars-de-test.sh` sont lancés chacun dans un vrai client sans écran (Xvfb + Mesa en rendu logiciel, JDK 8/17/21/25 Temurin, HeadlessMC 3.0.0-RC5 + MC-Runtime-Test 5.0.0, les outils de l'action MC-Runtime-Test). Prérequis : Docker Desktop démarré.

**Sur GitHub (dépôt public, minutes gratuites) : jobs « En jeu » du workflow « Mod ».** Les versions à lancer sont choisies par le plan (voir « CI » plus haut) ; les jars viennent des jobs de construction, puis un job par version lance `lancer.sh --seulement <loader>-<mc>-` (image Docker en cache GitHub). Chaque job publie son `resume.txt` dans le résumé du run et ses journaux, captures et `api-recue.jsonl` en artefact `jeu-<version>`. Fabric 26.4 répond « NON GÉRÉ » sans échec (#55). Ajouter une version : une ligne dans la matrice `jouer`.

```bash
scripts/jars-de-test.sh                          # fabrique build/test-jars/<sha>/
scripts/jeu-docker/lancer.sh                     # le dossier build/test-jars/* le plus récent, 2 clients en parallèle
scripts/jeu-docker/lancer.sh build/test-jars/<sha> --parallele 3 --seulement forge-1.20
scripts/jeu-docker/lancer.sh build/test-jars/<sha> --seulement fabric-1.21.1- --mc 1.21   # le jar 1.21.1 lancé sur Minecraft 1.21
```

`--mc <version>` lance les jars retenus sur cette version de Minecraft au lieu de celle de leur nom (c'est ce que fait la CI pour `jeuAussi`, voir « CI »). Le dossier de sortie prend le suffixe `-mc-<version>` (`<sha>-mc-1.21/`, cumulable avec `-cas-<nom>`) : le `resume.txt` d'un lancement normal n'est jamais écrasé. La ligne de chaque version dit quel jar a été lancé. Sans manifeste `packs/<loader>-<version>.json` pour la version forcée, le lancement se fait sans mini-modpack (dit dans le verdict). Versions couvertes par `--mc` au fil des tickets : 1.21 (#72), 1.21.6 (#73), 1.21.7 (#74), 26.1 (#75), 26.1.1 (#76).

`XPACK_DELAI_S` (défaut 600) fixe le délai par version, `XPACK_MEMOIRE` (défaut 6g) la mémoire de chaque client. Le premier lancement construit l'image et télécharge Minecraft, les loaders et MC-Runtime-Test dans le volume Docker `xpack-jeu-cache` ; ensuite rien n'est retéléchargé (`docker volume rm xpack-jeu-cache` pour repartir de zéro ; changer `IMAGE` dans `lancer.sh` pour forcer la reconstruction de l'image). Sortie : `scripts/.sortie/jeu-docker/<sha>/resume.txt` (tableau), `galerie.html` (voir plus bas) et, par version, `console.txt`, `logs/latest.log`, `crash-reports/`, `captures/`, `api-recue.jsonl` (dossier ignoré par git).

Verdicts, jamais plus que ce qui est prouvé :

- **RÉUSSI** (jar avec le scénario complet, #51) : toutes les étapes `[SMOKE]` jouées sans aucune ligne `[SMOKE] FAIL`, jusqu'à `[SMOKE] quitting`, et `XPACK SMOKE OK`. Depuis #52 le verdict exige aussi : monde suivi (`in world, status=COUNTED`), écran d'alerte de triche affiché (`[SMOKE] warning screen shown`) et ce que la fausse API a reçu (session ouverte, événement `integrity` avec `detail: "/give"` sans arguments, progrès hors instantané). Une vérification absente = **ÉCHEC** avec sa raison (« monde non suivi », « fausse API : … »), jamais RÉUSSI.
- **RÉUSSI** : `XPACK SMOKE OK` dans `logs/latest.log` (le client a rejoint un monde et le mod a vu le progrès accordé), sans plantage. Jars plus anciens, sans scénario complet.
- **DÉMARRAGE SEUL** : le jar n'a pas de scénario `smoke.ci` (aucune version actuellement : 1.12.2 et 1.7.10 ont le leur) ; on prouve seulement : monde rejoint, pas de plantage, aucune exception citant xpack. Le consentement et le compte étant pré-remplis (voir plus bas), le mod n'ouvre plus d'écran de consentement : le client quitte seul. Le détail note si la fausse API a vu une session s'ouvrir (le mod 1.12.2/1.7.10 envoie bien session, catalogue et événements). Si un écran du mod restait ouvert, le script arrêterait le client après 60 s d'attente et le dirait dans le tableau.
- **NON GÉRÉ** : MC-Runtime-Test 5.0.0 n'existe pas pour cette version (Fabric 26.4 : sa dernière version est 26.3) ; rien n'est lancé.
- **ÉCHEC** : plantage, délai dépassé, ligne absente, exception citant xpack. **ERREUR OUTIL** : l'installation du jeu a échoué avant le mod.

**Scénario complet sur les jars de release (#51, décision du propriétaire du 11/12/2026).** `SmokeTest` joue, dans le monde créé par MC-Runtime-Test : progrès accordés et détectés, commande de triche et alerte (seulement dans un monde suivi par un compte lié), écran pause et badge (capture `captures/xpack-badge.png`), audit des écrans réglages, support, équipe et speedrun (libellés traduits, tailles, positions, boutons à valeurs pressés). Il ne s'active que si `-Dxpack.smoke.ci=true` **et** l'API du mod est réglée sur `http://localhost:8787` (`entree.sh` écrit `config/xpack.json`) : rien ne peut partir vers l'API en ligne ni compter dans les classements. Il n'accepte jamais le consentement lui-même : la réponse est déjà rangée dans le dossier XPack du conteneur (voir « Fausse API et compte lié » ci-dessous). MC-Runtime-Test quitte le jeu 100 ticks après l'arrivée dans le monde : `entree.sh` recompile sa classe `McRuntimeTest` (MIT, commit fixé, copie jamais redistribuée) pour que `tickHook()` rende la main tant que la propriété `xpack.mcrt.hold` vaut `true` ; le scénario la pose en entrant dans le monde et la retire en quittant.

**Fausse API et compte lié (#52).** `scripts/jeu-docker/fausse-api/serveur.js` (Node du conteneur, aucune dépendance npm, rien de secret) écoute sur `127.0.0.1:8787` DANS le conteneur, lancée par `entree.sh` avant le client (le dossier est monté en lecture seule, pas dans l'image). Elle répond juste ce que le mod demande (`/v1/health`, `/v1/link/*`, `/v1/sessions` et ses `events`, `catalog`, `icon-gaps`, `icons`, `/v1/support/reports`, `/v1/presence`, `/v1/teams/*`, `/v1/speedrun/categories`) : une session s'ouvre, un monde qui reçoit un événement `integrity` passe à `signale`, tout jeton non vide est accepté. Chaque requête (méthode, chemin, corps JSON, jeton présent oui/non, statut) est écrite dans `<version>/api-recue.jsonl` ; le jeton lui-même n'est jamais écrit. `fausse-api/verifier.js` relit ce journal à la fin de chaque lancement (résultat : `sortie-conteneur/verification-api.txt`) et le verdict de `lancer.sh` s'appuie dessus.

Pour qu'un monde solo soit suivi, `entree.sh` écrit aussi, **hors de l'instance** (là où `Credentials.defaultLocation()` le cherche sous Linux : `~/.config/xpack/credentials.json` du conteneur), l'état d'un joueur qui a déjà dit oui sur ce PC (décision du propriétaire du 11/12/2026) : `consent: true` et un jeton factice pour `http://localhost:8787` et le joueur hors ligne de HeadlessMC (pseudo `Offline`, UUID `22689332a7fd41919600b0fe1135ee34`, identiques dans toutes les versions). Le mod n'est pas modifié pour cela : aucune garde (`runsFromClassesDirectory`, `isAllowedApi`, consentement) n'est contournée, l'API reste limitée à `localhost:8787`. Cas forcés pour des scénarios à venir, par `XPACK_FAUSSE_API_CAS` (noms séparés par des virgules) : `support_429_retry` (`429 { error: "too_many_reports", retryAfter: 3600 }`), `support_429_sans_retry` (même 429 sans `retryAfter`), `link_start_vide` (`200 {}` sur `/v1/link/start`). Ils ne sont encore exercés par aucun scénario de `SmokeTest` : le serveur est prêt, pas le test.

**1.12.2 et 1.7.10 : scénario complet aussi (#53).** `SmokeTest1122` et `SmokeTest1710` (dans `forge/1.12.2/` et `forge/1.7.10/`) rejouent le même scénario que `SmokeTest`, avec la même garde (`-Dxpack.smoke.ci=true`, API locale `http://localhost:8787`, dossier de classes). Le consentement est refusé par `LegacyUi.askConsent` dans ce mode (le compte est pré-rempli) ; en 1.12.2 la commande de triche est postée par l'événement de chat Forge ; en 1.7.10 elle est jouée avec le nom du joueur au lieu de `@s`. Ils vérifient l'alerte, le progrès détecté, le badge du menu pause et les écrans réglages, support et équipe (chevauchements compris). Captures aux mêmes noms que le `SmokeTest` moderne pour la galerie (`ScreenShotHelper`, alerte, badge, réglages, support, équipe ; pas d'écran speedrun dans ces ports).

**Toasts, limite du support, coupure de l'envoi, config forgée (#54).** Dans le scénario complet (pas en 1.12.2 ni 1.7.10) :
- toasts de succès, avant la triche (monde comptabilisé) : un progrès accordé par coin (`top_right`, `top_left`, `bottom_right`, `bottom_left`). La fausse API répond `unlocked` pour chaque progrès compté d'un monde non signalé, le toast doit apparaître (`[SMOKE] toast affiché`) ; captures `xpack-toast-<coin>.png`. Si le mixin de dessin des coins n'est pas actif, le journal le dit (`ATTN`) ;
- limite du support : trois demandes depuis l'écran du support. La fausse API répond 200, puis 429 avec `retryAfter`, puis 429 sans délai (comme le serveur, 3 par heure) ; le message attendu (`sent`, `limited`, `limitedNoTime`) est vérifié, captures `xpack-support-1..3.png` ;
- vraies entrées clavier et souris (`SmokeInputs`) : `xdotool` (installé dans l'image) envoie de vrais événements X11 au jeu, comme un joueur. Le mod ne lance aucun programme : il dépose ses ordres dans un dossier (`-Dxpack.smoke.entrees`), `relais-entrees.sh` les joue dans le conteneur. `scripts/ci/jars-propres.sh` refuse tout jar contenant `ProcessBuilder` ou `Runtime.exec`. Avant la triche : `/xpack sett` + Tab doit donner `/xpack settings` puis Entrée ouvre les réglages ; `/xpack support`, `team`, `diagnostic` (dossier écrit), `toast` (toast d'essai) tapés dans le chat ; speedrun (option activée le temps du test, départ manuel) : clic sur le bouton de la touche de départ puis G, G lance le chrono, pavé 1 le met en pause puis le relance, pavé 4 le remet à zéro (pavé envoyé avec Verr. num. éteint : `KP_End`, `KP_Left`) ; Mod Menu s'il est dans le mini-modpack (Fabric 1.21.1) : bouton « Mods » du menu pause, puis `ModMenu.getConfigScreen("xpack")` doit rendre les réglages ; F3+F4 (joueur opérateur le temps du test) : sélecteur de mode de jeu, alerte du mod, clic sur « Annuler », toujours en survie et comptabilisé. Ligne `entrées réelles (principal) : N OK, M échec(s)`, au moins 12 exigés par `lancer.sh`. Rien de tout ça hors de l'image Docker (pas de relais : étape sautée). Le mini-modpack contient FTB Quests, qui prend aussi T pour son éditeur : le chat s'y ouvre par « / ».

Variantes, une par lancement : `lancer.sh --cas <nom>` (sortie `<sha>-cas-<nom>/`, job `variantes` du workflow « Mod »). Les jars 1.12.2 et 1.7.10 n'ont pas de variantes : « NON GÉRÉ ».
- `pause` : monde comptabilisé, sans triche. L'envoi est coupé depuis les réglages : l'écran de confirmation doit s'ouvrir (capture `xpack-confirmation-coupure.png`). Le serveur accorde un progrès et 3 blocs de diamant (objet de valeur de `spec/integrity-rules.json`) pendant la coupure, puis l'envoi est rétabli et le mod sort du monde et y revient (`XPackClient.rejoinForTest` : `onLeaveWorld` puis `onJoinWorld`, le monde de Minecraft reste chargé). Attendu : `tracking_paused` reçu, progrès envoyé `duringPause` et instantané, blocs de diamant `via: "pause"`, aucun `integrity`, statut `TRACKING_STOPPED` après le retour.
- `alerte` : monde propre que le serveur passe en créatif. Le mod doit le détecter seul (premier signalement : `alert xpack.flagged.creative`, capture `xpack-alerte-auto.png`, événement `integrity` raison `creative`) et écrire « [Contacter le support] » dans le chat ; le lien est cherché sous la souris comme le fait `ChatScreen` (`Compat.chatStyleAt`), cliqué avec `xdotool`, et l'écran du support doit s'ouvrir (rien n'est envoyé).
- `config-url` : `config/xpack.json` forgé vers `http://evil.example:8787`, avec un jeton rangé pour cette adresse. Le mod doit revenir à l'API officielle, que `lancer.sh` bloque (`--add-host` vers 127.0.0.1, pour tous les lancements) : aucune requête ne doit arriver à la fausse API avec l'hôte `evil.example`.
- `config-consent` : `"consented": true` forgé, compte lié mais aucun consentement rangé hors de l'instance. Le mod doit redemander (`consent auto-refused (CI)` dans le journal) et n'ouvrir aucune session.

**Galerie.** `galerie.html` (dans le dossier du lancement) : une ligne par version, une colonne par capture (`xpack-alerte-triche`, `xpack-badge`, `xpack-ecran-settings`, `-support`, `-team`, `-speedrun`), liens relatifs vers `<version>/captures/*.png`, sans ressource externe : elle s'ouvre hors ligne, à côté de ses dossiers. Elle sert à juger le rendu (texte net, pas de `%s` ni de clé brute, rien hors de l'écran) en quelques minutes, mais c'est un œil humain qui juge : l'audit automatique des libellés reste celui de `SmokeTest`. La capture `xpack-consent.png` n'existe que dans `runSmoke` (l'écran de consentement n'apparaît plus ici, il est déjà répondu).

**Mini-modpacks de test avec mods de quêtes (#50).** Pour chaque version qui a un manifeste `scripts/jeu-docker/packs/<loader>-<mc>.json`, `entree.sh` n'installe pas que le mod : il y ajoute FTB Quests et ses dépendances (FTB Library, FTB Teams, Architectury, Fabric API selon le loader), un `modrinth.index.json` (nom « XPack Test Pack », version 1.0.0, comme un `.mrpack` décompressé : `ModpackDetector` y voit un vrai modpack) et le petit livre de quêtes `packs/livres/ftbquests-1.21/` (ou `-1.20/`, format des anciennes versions) copié dans `config/ftbquests/quests/` : 3 quêtes d'objet (terre, pierre taillée, lingot de netherite). Rien de tiers n'est commité : chaque mod est téléchargé au lancement, version fixée, **SHA-256 vérifié** (un écart = `ERREUR OUTIL`, jamais de repli), puis gardé dans le volume (`/cache/packs`). Manifeste : `fichier`, `url`, `sha256` par mod. **FTB Quests n'est pas sur Modrinth** : ses jars viennent de `maven.ftb.dev` (publique, sans clé, avec `.sha256` publié) ; Architectury et Fabric API viennent de l'API publique `api.modrinth.com/v2` (SHA-512 de Modrinth vérifié à la génération). Pour changer une version, mettre à jour `url` et `sha256` à la main (somme : `curl -s <url> | sha256sum`).

Manifestes présents (tous passés RÉUSSI le 11/12/2026) : Fabric 1.21.1, NeoForge 1.21.1, Fabric 1.21.11 (livre `ftbquests-1.21.11` : FTB Quests 2111 exige tous les champs de `data.snbt` et `default_quest_shape` par chapitre), Forge 1.20.1, Fabric 1.20.1, Forge 1.19.2 (FTB Quests 1902 exige Item Filters, pris sur Modrinth), Fabric 26.1.2 (livre `ftbquests-26` en `.json5`, #56), Forge 1.18.2 et Forge 1.16.5 (ajoutés le 11/12/2026, livre `ftbquests-1.20`). Item Filters 1802 et 1605, obligatoire pour FTB Quests sur ces deux versions, n'est ni sur Modrinth ni sur un maven public : il vient du CDN public de CurseForge (`mediafilez.forgecdn.net`, sans clé, numéro de fichier fixé, SHA-256 vérifié comme les autres). **Pas de manifeste** (le mod est lancé seul, et le verdict le dit) : les autres Fabric 1.21.x et 26.x (même code de lecture que leurs voisines couvertes). **BetterQuesting (1.12.2 et 1.7.10)** : BetterQuesting et Standard Expansion (CDN de CurseForge, comme Item Filters), livre `packs/livres/betterquesting/DefaultQuests.json` copié dans `config/betterquesting/` (champ `livreCible` du manifeste) et repris par BetterQuesting dans le nouveau monde : quêtes 11 (terre), 12 (pierre taillée), 13 (étoile du Nether, jamais faite). `SmokeTest1122` et `SmokeTest1710` donnent les deux objets, la pause sauvegarde le monde (`QuestProgress.json`), puis le scénario attend que le mod ait vu les deux quêtes avant l'audit. RÉUSSI le 11/12/2026 sur les deux versions. Le scénario attend que le mod ait vu les deux quêtes avant d'auditer les réglages (l'audit coupe l'envoi : une quête lue après partirait marquée `duringPause`) ; `verifier.js` refuse une quête terminée marquée `duringPause`.

Scénario (jar de release gardé uniquement, `-Dxpack.smoke.quests=true` posé par `entree.sh` quand le livre est installé) : après l'étape de progrès, `SmokeTest` fait donner par le **serveur intégré** `give @a dirt` et `cobblestone` (aucune commande client, aucun consentement accepté), attend 8 s, lance `save-all flush` (FTB Quests écrit alors `<monde>/ftbquests/<équipe>.snbt`), puis attend l'envoi. Le mod lit le livre et la progression comme dans un vrai modpack. `verifier.js … quetes` contrôle ce que la fausse API a reçu : modpack nommé « XPack Test Pack » 1.0.0 à l'ouverture de session, catalogue de quêtes envoyé et accepté avec les 3 titres, événements `advancement` des quêtes terre et pierre taillée, **aucun** pour la quête netherite. Une vérification absente (mod non installé, livre absent, étape non jouée, fichier de vérification manquant) est un `ÉCHEC`, jamais un `RÉUSSI`.

Pas couvert : les toasts de succès (la fausse API ne renvoie jamais `unlocked`), les touches, l'envoi vérifié des événements `tracking_paused`, `duringPause` et `via: "pause"` ni les réponses 429 (cas prévus, scénarios à écrire), la liaison de compte elle-même (le compte est pré-rempli), le multijoueur. Ça réduit le test à la main du propriétaire, ça ne le remplace pas pour ces points. Durée : chaque version prend 40 à 90 s ; les 14 jars, 2 en parallèle, durent environ 7 à 8 minutes avec le cache chaud (448 s mesurés). Un premier lancement à froid ajoute la construction de l'image et le téléchargement du jeu et des loaders : compter une dizaine de minutes en tout.

## Configuration (`config/xpack.json`)

| Clé | Rôle |
|---|---|
| `apiUrl` | Adresse de l'API XPack. Seules `https://api.xpack.saaoz.fr` et `http://localhost:8787` sont acceptées, à l'identique ; toute autre valeur (un modpack peut livrer ce fichier) est ignorée au profit de la valeur par défaut |
| `linkUrl` | Page du site où saisir le code de liaison. Même origine que `https://xpack.saaoz.fr` (ou `http://localhost:5173` en développement), sinon valeur par défaut |
| `consented` | **N'est plus lu dans ce fichier.** La réponse à l'écran de consentement (absente = pas encore demandé ; rien n'est envoyé sans `true`) est rangée hors de l'instance, dans `credentials.json` du dossier utilisateur (`%APPDATA%XPack` sous Windows), comme les jetons, pour qu'un modpack ne puisse pas la pré-cocher. Un ancien `"consented"` présent dans `config/xpack.json` est ignoré (jamais migré). `-Dxpack.credentials` n'est honoré que depuis un dossier de classes, pas depuis un jar |
| `enabled` | Coupe tout envoi sans délier le compte |
| `toasts` | Notifications de succès en jeu |
| `badge` | Pastille d'état XPack dans le menu pause (comptabilisé / hors-ligne / non comptabilisé) |
| `eventsApi` | API d'événements locale pour les autres mods (`false` par défaut ; voir « API d'événements » plus bas). Se règle à la main dans le fichier |
| `sound` | Son des succès : `gourmand` (défaut), `carillon`, `cloche`, `fanfare` ou `off` |
| `soundVolume` | Volume de ce son, de 0 à 100 (défaut 80), en plus du volume général du jeu |

Ces réglages sont aussi modifiables en jeu : bouton **⚙** du menu pause, bouton **Configurer** de la liste des mods sur NeoForge, ou Mod Menu sur Fabric (facultatif).

### Journal

Les échecs sans conséquence pour le joueur (fichier illisible, disque indisponible, API injoignable) laissent une ligne dans le journal du jeu, via `XLog` (`common`, `java.util.logging`, logger `xpack`). Jamais de jeton, de contenu de fichier, de corps de requête ni de dossier personnel : le nom de l'exception et un message court, un même message une fois par minute. Un loader peut rediriger ces lignes avec `XLog.setSink`.

### API d'événements (package `net.xpack.companion.api`)

Les autres mods du même jeu peuvent s'abonner à ce que XPack affiche déjà au joueur, sans rien envoyer de plus au serveur : tout reste local. Point d'entrée : `XPackEvents` (`register`, `unregister`, `enabled`) et l'interface `XPackEvents.Listener` (méthodes `default` vides).

| Méthode | Quand | Champs |
|---|---|---|
| `onAchievementUnlocked` | une réponse du serveur contient un succès débloqué | `name`, `points`, `rarity`, `item`, `percent`, `difficulty`, `quest` (ceux du toast) |
| `onMilestone` | palier 25, 50 ou 75 % | `modpackName`, `tier`, `achievements`, `total` |
| `onModpackCompleted` | 100 % | `modpackName`, `achievements`, `playtimeTicks` |
| `onWorldTracking` | le suivi du monde change | `tracked`, `reason` : `joined` (entrée), `practice` (monde de test), `flagged` (monde signalé, ne compte plus), `left` (sortie) |

- **Option** : `eventsApi` dans `config/xpack.json`, `false` par défaut. Tant qu'elle est coupée (ou sans écouteur), la diffusion ne fait rien. Le cœur la relit à chaque événement (`XPackEvents.bind`), donc un changement de configuration s'applique tout de suite.
- **Thread** : le thread du jeu, comme le reste du cœur (`XPackCore`). Les succès, paliers et le 100 % partent dès l'arrivée de la réponse du lot, **même si les toasts sont coupés** et sans le délai des toasts.
- **Isolation** : chaque appel d'écouteur est protégé par `try/catch` ; l'exception est journalisée une fois (`System.err`, `common` n'a pas de logger propre) et n'empêche ni les autres écouteurs, ni le toast, ni le jeu.
- **Rien de personnel** : ni UUID, ni pseudo, ni jeton, ni identifiant de monde ou de session, ni liste de mods, ni rien qui ne soit déjà dans un toast ou un message. Toute nouvelle donnée envoyée au serveur doit d'abord être discutée dans une issue (voir `CONTRIBUTING.md`) ; cette API n'en ajoute aucune.
- **Dépendance facultative** : les mods clients déclarent XPack Companion en `compileOnly` et vérifient sa présence avant tout appel.
- **Stabilité** : on n'enlève et on ne renomme ni classe, ni champ, ni méthode de ce package sans changement de version majeure. On peut ajouter des champs, des événements et des méthodes `default`. Les valeurs de `reason` documentées ne changent pas de sens.
- `XPackEvents.bind`, `dispatch` et `clearListeners` sont publics parce que le cœur est dans un autre package : ils sont réservés à XPack (la documentation le dit), les autres mods n'ont à utiliser que `register`, `unregister` et `enabled`.

### Jetons : jamais dans l'instance

Le jeton de liaison **n'est pas** dans `config/xpack.json`. Le dossier `config/` part avec les exports de modpack (CurseForge, Modrinth, Prism), les archives d'instance partagées et les dépôts Git des créateurs : un jeton rangé là finirait publié, et n'importe qui pourrait envoyer de faux progrès au nom du joueur. Il est donc rangé dans le dossier de l'utilisateur, avec un jeton par serveur XPack et par compte Minecraft. Toutes les instances le partagent : on ne lie son compte qu'une fois.

| Système | Fichier |
|---|---|
| Windows | `%APPDATA%\XPack\credentials.json` |
| macOS | `~/Library/Application Support/XPack/credentials.json` |
| Linux | `$XDG_CONFIG_HOME/xpack/credentials.json` (sinon `~/.config/xpack/`) |
| Autre emplacement | `-Dxpack.credentials=<fichier>` (tests et espace de travail Gradle seulement ; ignoré depuis un jar de release) |

Un jeton laissé dans `config/xpack.json` par une ancienne version est déplacé automatiquement au démarrage.

L'état multijoueur (identifiant de monde et événements en attente, un `<empreinte>.json` par serveur) est rangé dans le dossier `servers/` **à côté** de `credentials.json`, pas dans `config/xpack/servers/` (qui voyageait avec les exports). Les anciens fichiers sont déplacés une fois au démarrage (`ServerStore`). `/xpack diagnostic` ne copie des fichiers JSON du lanceur que des listes de champs (`ModpackDetector.WHITELIST` + `Diagnostics.EXTRA_KEYS`).

## Portages Forge : 1.19.2, puis 1.18.2, 1.16.5 et 1.21.1 (décision du 06/12/2026, #22)

Chaque nouveau portage part du précédent : 1.19.2 (fait, #24) → 1.18.2 (fait, #23) → 1.16.5 (fait, #22). Forge 1.21.1 (fait, #27) suit, avec un outil différent (voir ci-dessous).

**Une version = un sous-projet Gradle** nommé `forgeXXXX` (`forge1192`, `forge1182`, `forge1165`…), pas de montage multi-versions (préprocesseur, Stonecutter…) : chaque jar se construit et se lit comme les autres.
- Il ne contient que ce qui est propre au loader : `build.gradle`, `XPackForge` et `XPackForgeClient` (paquet `net.xpack.companion.forgeXXXX`), `META-INF/mods.toml`, `pack.mcmeta`, `xpack.mixins.json` et `xpack.optional.mixins.json`. Ses versions sont dans le `gradle.properties` racine (`forgeXXXX_minecraft_version`, `forgeXXXX_version`).
- **Dans le build racine** (`include` dans `settings.gradle`) quand ModDevGradle « legacyforge » le permet, c'est-à-dire Forge 1.17 à 1.20.1 : 1.19.2 et 1.18.2. Java 17, `options.release = 17`.
- **Projet à part** (comme `forge/1.12.2/`, avec son wrapper) quand l'outil n'entre pas dans le build racine : 1.16.5 (ModDevGradle ne descend pas sous la 1.17 ; Architectury Loom, compilé en Java 8 : voir plus bas). Pour Forge 1.21.1, essayer d'abord le build racine ; projet à part si le plugin entre en conflit avec ModDevGradle. **Résultat (#27) : Forge 1.21.1 entre dans le build racine** avec ForgeGradle 6.0.53 (`net.minecraftforge.gradle`) et MixinGradle 0.7.38 (plugins déclarés dans `build.gradle` racine, dépôts `maven.minecraftforge.net` et Sponge dans `settings.gradle`), sans conflit avec ModDevGradle ni Loom.
- Réutilisé tel quel : `common/` (Java 8), tout `shared/commun` (écrans, toasts, sons, commandes, anti-triche, speedrun, mixins), `shared/commun/resources` (langues), `spec/integrity-rules.json`. Aucune donnée nouvelle n'est envoyée : le code qui envoie est le même.

**Couches de code Minecraft.** `shared/commun` est écrit pour Minecraft 1.20 et plus. Ce qui change d'une version à l'autre passe par quelques classes « charnières » : `Gfx` (dessin), `XScreen` (base des écrans), `XToast` (base des toasts), `Widgets` (boutons, bulles d'aide, champs), `Game` (registres, commande envoyée, sons, texte de secours), `Compat`, `ItemIcons` (rendu des icônes hors écran) et les mixins.
- Un portage plus ancien a son dossier `shared/<version>/java` dont chaque fichier **remplace** celui du même chemin dans les couches suivantes. C'est la liste `couches` de son `build.gradle` : 1.19.2 = `["1.19.2", "1.20.1", "commun"]` (`1.20.1` apporte ce que la 1.19.2 partage avec la 1.20.1) ; 1.18.2 = `["1.18.2", "1.19.2", "1.20.1", "commun"]` ; 1.16.5 = `["1.16.5", "1.18.2", "1.19.2", "1.20.1", "commun"]`. On ne met donc dans `1.18.2` que ce qui diffère de la 1.19.2.
- Règle : ne remplacer que les charnières, `Compat` et les mixins. Si un écran ou une classe de `shared/commun` ne compile pas sur une version, ajouter une méthode à une charnière (version 1.20+ dans `main`, même comportement qu'avant) et l'appeler, plutôt que copier le fichier : un écran copié, c'est chaque correction à faire deux fois.
- Les mixins propres à une version (cible ou signature différente) vont dans `mcXXXX/…/mixin/` sous le même nom ; un mixin en plus est ajouté au `xpack.mixins.json` du sous-projet (ex. `LocalPlayerMixin` en 1.19.2, obligatoire comme les commandes de `ClientPacketListenerMixin` en 1.20.1).
- Un changement de `shared/commun` se vérifie avec `./gradlew build`, qui construit aussi les portages du build racine.

**Pour la 1.21.1 (#27)** : `forge/1.21.1/` (`forge1211`, paquet `net.xpack.companion.forge1211`) compile les couches `["1.21.1", "commun"]`, les mêmes que NeoForge 1.21.1 (mêmes mixins, mêmes `Compat`) ; aucune couche nouvelle. Seul le propre à Forge diffère : `XPackForge` (pas de `NetworkConstants` depuis la 1.20.2 : le mod client seul se déclare par `displayTest = "IGNORE_ALL_VERSION"` dans `mods.toml`), `XPackForgeClient` (identique à 1.20.1 : `ConfigScreenHandler`, `FMLPaths`, `ModList`). Particularités du build : ModDevGradle « legacyforge » ne va pas au-delà de la 1.20.1, donc ForgeGradle 6 avec les noms officiels de Mojang. Forge 52 tourne lui aussi en noms officiels (comme NeoForge depuis la 1.20.5) : pas de `reobfJar` ni de refmap. Piège vu par le test en jeu de la CI : un jar remappé en SRG plante au démarrage (« could not find any targets matching m_91398_ »), même si Forge publie un jar universel nommé « srg ». `mods.toml` : `loaderVersion` et `forge` en `[52,)`, Minecraft `[1.21.1,1.21.2)` (Forge 51 = 1.21, non couvert). Build officiel sur Forge 52.1.21. Piège : le démon Gradle garde l état de ForgeGradle ; après un premier échec de résolution, `./gradlew --stop` (erreur « project services has been closed »).

**Code partagé = Java 8 (décision du 06/12/2026, pour la 1.16.5).** `common/`, `shared/commun` et toutes les couches `shared/<version>` sont écrits en Java 8 (syntaxe et API), comme `common/` l’était déjà : pas de `record`, de `var`, de `switch` en flèche ou en expression, d’`instanceof` avec variable, de bloc de texte, ni d’API Java 9+ (`List.of`/`Set.of`/`Map.of`, `List.copyOf`, `Stream.toList`, `String.strip`/`isBlank`/`repeat`, `Optional.isEmpty`, `HexFormat`, `Files.readString`/`writeString`…). Les équivalents exacts sont dans `common/…/core/J8.java` (`J8.listOf`, `J8.copyOf`, `J8.toList`, `J8.strip`, `J8.hex`, `J8.readString`/`writeString`, `J8.parseJson` pour le Gson 2.8.0 de la 1.16.5). Un `record` privé devient une petite classe finale (champs finaux + accesseurs du même nom). Les sous-projets récents gardent `release 17`/`21` : seule la source doit rester compatible. Pas de Jabel ni de rétroportage. Le contrôle : le build de `forge1165` compile tout ce code en Java 8, et `./gradlew build` le reste sur les autres versions.

**CI.** Workflow « Mod » (voir « CI : workflow « Mod » ») : un portage est construit et lancé en jeu quand son dossier, une de ses couches ou le code commun change. Ajouter une version : un objet dans `versions.json` (`id`, `dossier`, `projet` ou projet à part, `couches`, `java`).

**Ce qui a changé pour la 1.19.2** (contenu de `shared/1.19.2`), utile pour les suivantes :
- dessin par `PoseStack` et `GuiComponent` (pas de `GuiGraphics`) ; les déplacements des toasts et du chrono passent par la pile model-view (`RenderSystem.getModelViewStack()`), comme les toasts du jeu ; `ItemRenderer.renderAndDecorateFakeItem` pour les objets ;
- `new Button(x, y, l, h, texte, action[, OnTooltip])` (pas de `Button.builder` ni de `Tooltip`) ; pas d'`EditBox.setHint` (les cases d'étapes du speedrun n'ont pas de texte d'aide) ; `AbstractWidget.x` / `.y` publics ;
- `Registry.ITEM` (pas `BuiltInRegistries`), `SoundEvents.NOTE_BLOCK_*` sans `.value()`, pas de `Component.translatableWithFallback` ni de `ConfirmLinkScreen.confirmLinkNow`, `Minecraft.hasSingleplayerServer()` ;
- commandes : `LocalPlayer.commandSigned(String, Component)` (chat) et `commandUnsigned(String)` (F3+F4, liens cliquables) au lieu de `ClientPacketListener.sendCommand` / `sendUnsignedCommand` ;
- icônes : `com.mojang.math.Matrix4f`, repère de l'interface à -2000 (comme `GameRenderer`).
- `mods.toml` : `loaderVersion` et `forge` en `[43,)`, Minecraft `[1.19.2,1.19.3)`. Le build officiel est sur Forge 43.5.2 ; vérifié sans lancer le jeu qu'il compile aussi contre la toute première, 43.0.0 (`./gradlew :forge1192:compileJava -Pforge1192_version=1.19.2-43.0.0`). 1.19 et 1.19.1 ne sont pas couvertes (signature des commandes différente, très peu de modpacks).

**Pour la 1.18.2 (#23)** : copier `forge/1.19.2/` en `forge/1.18.2/` (paquet, `archivesName`, versions Forge 40.x dans `gradle.properties`, `pack_format` 8, `mods.toml` en `[40,)` et la plage Minecraft retenue), couches `["1.18.2", "1.19.2", "1.20.1", "commun"]`, ajouter la version à `versions.json` (le build et la CI la lisent) et à `test-local.sh`. Puis compiler et traiter chaque erreur par une charnière. À prévoir : `Component.literal/translatable/empty` n'existent pas encore (`TextComponent`, `TranslatableComponent`) : passer les appels de `commun` par des méthodes de `Game` ; pas de signature des messages (commande envoyée par le chat, `LocalPlayer.chat("/…")`, mixin à adapter) ; vérifier si 1.18.1 peut partager le jar (même contrôle de compilation que ci-dessus).

**Ce qui a changé pour la 1.18.2** (fait, #23 ; `forge/1.18.2/` + `shared/1.18.2`, qui ne contient que ce qui diffère de la 1.19.2), utile pour la 1.16.5 :
- **Un jar pour 1.18.1 et 1.18.2** : `mods.toml` en `[39,)` pour Forge et `[1.18.1,1.18.3)` pour Minecraft. Vérifié sans lancer le jeu : `./gradlew :forge1182:compileJava -Pforge1182_version=<v> -Pforge1182_minecraft_version=<mc>` passe avec `1.18.1-39.0.0`, `1.18.1-39.1.2`, `1.18.2-40.0.0` et `1.18.2-40.3.12` (build officiel). Le contrôle a fait trouver une API absente de la 1.18.1 : `com.mojang.logging.LogUtils` (SmokeTest utilise maintenant `LogManager` de Log4j, présent partout). Même contrôle à refaire après toute modification de `shared/`.
- **Textes** : pas de `Component.literal` / `empty` / `translatable`. Tout `shared/commun` passe par `Game.literal`, `Game.empty()` et `Game.translatableKey` (1.20+ : les mêmes appels qu'avant ; 1.18.2 : `TextComponent` / `TranslatableComponent`). Ne plus écrire `Component.literal(…)` dans `main`.
- **Commandes** : ni signature ni `commandSigned` : le chat, F3+F4, F3+N et les liens cliquables passent tous par `LocalPlayer.chat(String)`, avec le « / ». `LocalPlayerMixin` (obligatoire) retire le « / », traite `/xpack …`, applique l'alerte anti-triche, et renvoie la commande confirmée par `chat("/…")`. Un message sans « / » n'est pas touché. `Game.sendCommand` envoie par la même voie ; `Game.runServerCommand` (serveur intégré, test seulement) remplace `performPrefixedCommand` par `performCommand`.
- **Widgets** : pas de `MultiLineEditBox` (1.19) : `Widgets.multiLine` (nouvelle charnière) donne en 1.18.2 un champ sur une ligne (limite de 2000 caractères conservée, pas de texte d'aide). `XScreen.rebuildWidgets()` est défini par la couche (absent de `Screen` avant la 1.19). Forge : `ConfigGuiHandler.ConfigGuiFactory` à la place de `ConfigScreenHandler`.
- Le reste (dessin par `PoseStack`, `new Button`, `Registry.ITEM`, `Matrix4f`, toasts) est identique à la 1.19.2 et hérité de `1.19.2` (Compat, Gfx, ItemIcons, XToast, trois mixins) ; `pack_format` 8.

**Ce qui a changé pour la 1.16.5** (fait, #22 ; `forge/1.16.5/` + `shared/1.16.5`, qui ne contient que ce qui diffère de la 1.18.2) :
- **Outil : Architectury Loom, pas ForgeGradle.** ForgeGradle 5 applique bien les mappings officiels en 1.16.5, mais seulement aux champs et méthodes : les classes gardent leurs noms MCP (`net.minecraft.client.gui.screen.Screen`, `MatrixStack`…), ce qui interdit de réutiliser `shared/`. Architectury Loom (mode Forge, `gradle.properties` du dossier : `loom.platform=forge`) applique les mappings de Mojang en entier, remappe le jar en noms SRG pour Forge et écrit le refmap des mixins. Projet à part (Gradle 8.14, son wrapper) : le plugin n'entre pas dans le build racine à côté de Fabric Loom et de ModDevGradle. Il lit `mod_version`, `forge1165_version` et `forge1165_minecraft_version` dans le `gradle.properties` racine (pas de quatrième `mod_version`).
- **Garde-fou Java 8** : tout (`common/`, les couches, le point d'entrée) est compilé en `--release 8`. Avec le JDK courant (21) : pas besoin d'installer un JDK 8 pour construire.
- **`mods.toml`** : `loaderVersion` et `forge` en `[36,)`, Minecraft `[1.16.5]`. Pas de clé `displayTest` (Forge 36 ne la lit pas) : `XPackForge` déclare `ExtensionPoint.DISPLAYTEST` (`FMLNetworkConstants.IGNORESERVERONLY`). Bouton « Config » : `ExtensionPoint.CONFIGGUIFACTORY`. `pack_format` 6. Vérifié sans lancer le jeu : `cd forge/1.16.5 && ./gradlew compileJava -Pforge1165_version=1.16.5-36.0.0` passe, comme le build officiel sur 36.2.42 ; Forge fournit Mixin dès 36.0.0 (0.8.2 ; 0.8.4 en 36.2.42). 1.16.4 et avant (Forge 35) ne sont pas couvertes.
- **Écrans** : pas d'`addRenderableWidget` (1.17) : `XScreen.addRenderableWidget` (couche) appelle `addButton` ; `PauseScreenMixin` a sa version (`addButton`). Pas de `CycleButton` (1.17) : nouvelles charnières `Widgets.onOff` et `Widgets.cycle` (1.17+ : `CycleButton`, comme avant), plus `Widgets.isCycle` / `pressCycle` pour `SmokeTest` ; en 1.16.5, `Widgets.Cycle` reproduit l'affichage (« libellé : valeur », textes du jeu `options.generic_value`, `options.on`/`off`) et les gestes (clic, Maj+clic, molette).
- **Dessin** : pas de pile « model-view » : `Gfx.push/pop/translate/scale` passent par `RenderSystem.pushMatrix/translatef/scalef`, comme les toasts du jeu en 1.16.5. `ItemIcons` : `RenderTarget` (pas de `TextureTarget`) et projection orthographique par `RenderSystem.ortho`.
- **Jeu** : nouvelles charnières `Game.inventory`, `Game.abilities`, `Game.carried` (champs du joueur en 1.16.5), `Game.screenshot` (autre signature de `Screenshot.grab`), `Game.amethystChime` (pas d'améthyste avant la 1.17 : le carillon des blocs musicaux le remplace dans les sons « gourmand » et « carillon » : seule différence audible). `Style.withColor(TextColor.fromRgb(…))` au lieu de `withColor(int)` (1.17), et constantes de touches `GLFW.GLFW_KEY_*` au lieu de `InputConstants.KEY_*` (1.17) : mêmes valeurs partout.
- Hérité tel quel de la 1.18.2 (`1.18.2`, puis `1.19.2`, `1.20.1`) : textes (`TextComponent`), commandes par `LocalPlayer.chat` (`LocalPlayerMixin`), toasts, `Compat`, les autres mixins (cibles vérifiées par le refmap généré : toutes trouvées en 1.16.5).
- **Probablement sans effet en 1.16.5** : la détection des modes triche de JEI/REI/EMI/FTB Quests (#49) cherche les classes des versions 1.20+ de ces mods ; leurs versions 1.16.5 ont d'autres noms, donc rien n'est détecté (pas d'erreur, la question n'est simplement pas posée). À adapter si besoin.

## Portage 1.12.2 (Forge) — en cours (#173)

`forge/1.12.2/` est un projet Gradle **à part** : ForgeGradle 2.3 impose Gradle 4.10 et Java 8, incompatibles avec le build principal (Gradle 8, Java 21).

```bash
cd forge/1.12.2
# JAVA_HOME doit pointer sur un JDK 8
./gradlew setupDecompWorkspace build    # la première fois : ~3 min (télécharge et décompile Minecraft)
```

Forge 1.12.2-14.23.5.2847 : c'est la dernière version dont le paquet `userdev` existe encore sur le Maven de Forge (les versions 2855 et 2860 n'en ont plus). Le mod tourne avec n'importe quel Forge 1.12.2 récent.

État : le squelette compile et produit un jar (`@Mod` client uniquement), avec le cœur `common/` à l'intérieur.

- **Cœur en Java 8** : `common/` est compilé en `--release 8` (les tests restent en Java 21). Pas de `record`, de `switch` moderne, de `java.net.http` ni de `List.of` : les équivalents sont dans `J8.java`, et le transport HTTP passe par `HttpURLConnection`.
- **Gson 2.2.4** : c'est la version qu'embarque Minecraft 1.12.2. Pas de `JsonParser.parseString`, ni de `deepCopy` publique : utiliser `J8.parseJson` et `J8.copy`. Le projet 1.12.2 compile le cœur face à ce Gson, donc une API trop récente fait échouer son build.

- **Couche client 1.12.2** (`forge/1.12.2/src/main/java/.../forge/1.12.2/`) : sans Mixin. `PacketSpy` s'insère dans le pipeline Netty de la connexion et lit les paquets de progrès, de statistiques et de ramassage sans les modifier ; les commandes passent par `ClientChatEvent` de Forge, le reste par le tick client. Les statistiques 1.12.2 (`stat.mineBlock.minecraft.stone`) sont traduites au format commun par `LegacyStats`. Les textes sont les mêmes fichiers `lang/*.json` que les autres versions.
- **Quêtes BetterQuesting** (RLCraft, solo) : chaque quête du livre compte dans la jauge « Avancement » (pas dans les succès), lue dans les fichiers `betterquesting/` du monde par `QuestWatcher` (voir aussi la 1.7.10).
- **Fait** : progrès en temps réel et catalogue, statistiques, objets reçus, détection du mode de jeu, de la triche et du mode créatif, commandes `/xpack settings|check|diagnostic`, alerte avant une commande de triche (écran oui/non du jeu), consentement, toasts, écran de réglages (liaison du compte) et bouton XPack du menu pause.
- **Alignés sur les autres versions** : toasts (succès, paliers, alerte d'intégrité : mêmes couleurs, durées et regroupement ; un succès s'affiche tout de suite, sous le toast du jeu, paliers et alertes après lui), son des succès, badge d'état du menu pause, écran de réglages (envoi, toasts, badge, son, volume, écoute, liaison, monde de test, support) et écran de contact du support.
- **Pas encore fait** : écran Équipe, mode triche de JEI/FTB Quests, suivi des blocs minés pour la détection de x-ray.
- **Pas encore testé dans un vrai client 1.12.2** : le jar compile et se construit, le cœur tourne sous Java 8, mais aucune partie n'a été jouée.

## Portage 1.7.10 (Forge, GT: New Horizons)

`forge/1.7.10/` est un projet Gradle **à part**, avec [RetroFuturaGradle](https://github.com/GTNewHorizons/RetroFuturaGradle) (l'outil de la communauté GTNH pour la 1.7.10). Il demande **Gradle 9.2 lancé avec Java 25** ; le code est compilé en Java 8 (toolchain).

```bash
cd forge/1.7.10
# JAVA_HOME doit pointer sur un JDK 25 (pour Gradle) ; un JDK 8 doit être installé (compilation)
./gradlew build    # la première fois : ~2 min (télécharge et décompile Minecraft 1.7.10)
```

Même cœur que les autres versions (`common/`, Java 8, Gson 2.2) et mêmes textes. La couche client est adaptée à la 1.7.10 :
- **Pas de progrès** (advancements) : les succès XPack sont les *achievements* du jeu et des mods (GT: New Horizons en a des centaines), lus dans le paquet de statistiques ; le premier paquet d'une partie est l'état initial (non vérifié). Leur identifiant est `achievement:<nom du jeu>`.
- **Statistiques** : les identifiants numériques de la 1.7.10 (`stat.mineBlock.1`) sont traduits en noms (`minecraft:mined/minecraft:stone`) par `LegacyStats`.
- **Commandes de triche** : pas d'événement de chat en 1.7.10, la commande est retenue dans la connexion (`PacketSpy.Outbound`) avant l'envoi, puis renvoyée si le joueur confirme.
- **Toasts** : la 1.7.10 n'a pas de système de toasts (il date de la 1.12) : la pile et le glissement sont dessinés par le mod (`Toasts1710`), au même dessin que les autres versions.
- **Quêtes BetterQuesting** (solo) : comme en 1.12.2, jauge « Avancement » pour tous les modpacks (seuil de 300 progrès retiré le 04/11/2026). Format GTNH pris en charge : identifiants UUID, `QuestProgress/<uuid>.json`, livre envoyé en plusieurs parties.
- Textes, sons, badge du menu pause, réglages, support, `/xpack` avec complétion et suggestions : comme en 1.12.2.
- **Pas encore fait** : écran Équipe, mode triche de JEI/FTB Quests, suivi des blocs minés (x-ray).
- **Pas encore testé dans un vrai client 1.7.10** : le jar compile et se construit, mais aucune partie n'a été jouée.

## Fabric 1.20.1 (#25)

**Décision : second sous-projet `fabric/1.20.1/`**, pas un choix de version dans `fabric/1.21.1/`. Minecraft, mappings, Java (17 contre 21), cible des mixins et refmap diffèrent ; un interrupteur de version dans `fabric/` alourdirait le build principal et risquerait de casser le jar 1.21.1. Comme `forge/`, le projet est dans `settings.gradle` et dans `./gradlew build`.

- Aucune source dupliquée : `fabric/1.20.1/build.gradle` compile `fabric/commun/java` (entrée Fabric et Mod Menu), `common`, `shared/commun` et `shared/1.20.1` (les mêmes mixins et `Compat` que Forge 1.20.1). Seuls `fabric.mod.json` et les deux `*.mixins.json` (niveau Java 17, comme ceux de Forge) sont propres au projet.
- Jar : `fabric/1.20.1/build/libs/xpack-companion-fabric-1.20.1-<version>.jar`. Mod Menu 7.2.2 (`fabric1201_modmenu_version`) ; sans Fabric API.
- `fabric.mod.json` déclare `minecraft >=1.20 <1.20.2` (1.20 et 1.20.1 : correctif sans changement de code ni de mappings des cibles de mixin), `java >=17`.
- Non vérifié en jeu (client 1.20 et 1.20.1, écran titre, monde, Mod Menu, toasts, bouton du menu pause) : à faire par le propriétaire.

## Fabric 1.19.2 (#26)

Copie de `fabric/1.20.1/` (sous-projet `:fabric1192`, `fabric1192_*` dans `gradle.properties`, Mod Menu 4.0.6, Java 17, sans Fabric API). Couches `["1.19.2", "1.20.1", "commun"]` : celles de Forge 1.19.2, donc aucun code Minecraft nouveau ; aucune couche Fabric propre (le code Fabric est dans `fabric/commun`, compilé tel quel : aucun appel Fabric API ne change).

- Seule différence avec 1.20.1 : `xpack.mixins.json` ajoute `LocalPlayerMixin` (commandes tapées, obligatoire : anti-triche), comme Forge 1.19.2. `fabric.mod.json` déclare `minecraft` = `1.19.2` exactement (1.19 et 1.19.1 : signature des commandes différente, non couvertes).
- Jar : `fabric/1.19.2/build/libs/xpack-companion-fabric-1.19.2-<version>.jar`. Aucune nouvelle donnée envoyée.
- Non vérifié en jeu (client 1.19.2, écran titre, monde, Mod Menu, toasts, bouton du menu pause, commandes) : à faire par le propriétaire.

## Fabric 1.20.4 (#30)

Copie de `fabric/1.20.1/` (sous-projet `:fabric1204`, `fabric1204_*` dans `gradle.properties`, Mod Menu 9.0.0, Java 17, sans Fabric API). Couches `["1.20.4", "1.20.1", "commun"]` : `shared/1.20.4` ne contient que ce qui change depuis 1.20.1.

- `Compat` : progrès par `AdvancementHolder` / `AdvancementTree` (comme 1.21.1), fond d'écran déjà dessiné par `Screen.render` (le `renderBackground` à 4 arguments est appelé par le jeu), `confirmLinkNow(Screen, String)`, `User.getProfileId()`, `PauseScreen.showsPauseMenu()` public. Le reste (PoseStack pour les icônes, `getAllowCommands`) reste celui de 1.20.1. `ClientAdvancementsMixin` : copie de celui de 1.21.1 (`Map<AdvancementHolder, AdvancementProgress>`). `ClientPacketListenerMixin` de 1.20.1 inchangé.
- `PauseScreenAccessor` n'est plus nécessaire (retiré de `xpack.optional.mixins.json`).
- `fabric.mod.json` déclare `minecraft` = `1.20.4` exactement (1.20.3 n'est pas vérifié) ; `fabricloader >=0.15.0` (première version qui gère 1.20.3 et 1.20.4 ; non vérifié avec un Loader plus ancien) ; Java 17.
- Jar : `fabric/1.20.4/build/libs/xpack-companion-fabric-1.20.4-<version>.jar`. Aucune nouvelle donnée envoyée.

## Fabric 1.18.2 (#30)

Copie de `fabric/1.19.2/` (sous-projet `:fabric1182`, `fabric1182_*` dans `gradle.properties`, Mod Menu 3.2.5, Java 17, sans Fabric API). Couches `["1.18.2", "1.19.2", "1.20.1", "commun"]` : celles de Forge 1.18.2, donc aucun code Minecraft nouveau (`shared/1.18.2` : `TextComponent`, commandes par `LocalPlayer.chat`) ; aucune couche Fabric propre. Mêmes deux `xpack*.mixins.json` que Forge 1.18.2 (refmap `xpack.refmap.json`, `useLegacyMixinAp`).

- `fabric.mod.json` déclare `minecraft` = `1.18.2` exactement (1.18 et 1.18.1 non couvertes ici) ; `fabricloader >=0.13.3` (Loader exigé par le lanceur de la 1.18.2 ; non vérifié avec un Loader plus ancien que le 0.16.14 du build) ; Java 17.
- Mod Menu 3.2.5 (compilation seulement, facultatif à l'exécution) est celui de la 1.18.2.
- Jar : `fabric/1.18.2/build/libs/xpack-companion-fabric-1.18.2-<version>.jar`. Aucune nouvelle donnée envoyée.
- Non vérifié en jeu par le propriétaire (écran titre, monde, Mod Menu, toasts dans les quatre coins, bouton du menu pause, commandes).
- Non vérifié en jeu par le propriétaire (écran titre, monde, Mod Menu, toasts dans les 4 coins, menu pause, commandes) : à faire.

## NeoForge 1.21.4 à 1.21.11 (#28)

Quatre sous-projets du build racine, un jar chacun : `neoforge/1.21.4` (`:neoforge12104`), `neoforge/1.21.8` (`:neoforge12108`, 1.21.6 à 1.21.8), `neoforge/1.21.10` (`:neoforge12110`, 1.21.9 à 1.21.10) et `neoforge/1.21.11` (`:neoforge12111`). Couches de `shared/` identiques à celles du jar Fabric de la même plage (`versions.json`), même liste de mixins (`ClientCommonPacketListenerMixin` en plus dès 1.21.8). Le point d'entrée `XPackNeoForge` est le même qu'en 1.21.1 : les API NeoForge utilisées (`@Mod(dist = CLIENT)`, `IConfigScreenFactory`, `FMLPaths`, `ModList`) n'ont pas changé jusqu'à 21.11, et NeoForge reste en noms Mojang (pas de refmap). Versions de compilation dans le `gradle.properties` racine (`neoforge12111_…` : 21.11.48, 21.10.64, 21.8.57, 21.4.161). `neoforge.mods.toml` déclare la plage exacte de Minecraft et de NeoForge (21.6 à 21.8, 21.9 à 21.10). Jars vérifiés à la compilation et à l'inspection seulement, pas en jeu.

## Fabric 1.21.11 (#28)

**Décision : troisième sous-projet Fabric `fabric/1.21.11/`, dans le build racine** (`settings.gradle`, `./gradlew build`), avec une couche de code Minecraft propre `shared/1.21.11`. Jar : `fabric/1.21.11/build/libs/xpack-companion-fabric-1.21.11-<version>.jar`, sans Fabric API. NeoForge 1.21.11 : voir « NeoForge 1.21.4 à 1.21.11 ».

**Outils** (versions dans le `gradle.properties` racine, `fabric12111_…`) :
- **Fabric Loom 1.13.6** (monté depuis 1.11.8 pour tout le build racine, pas de projet à part). Raison : Mod Menu 17 (le seul pour la 1.21.11, `>=1.21.11 <26`) est compilé avec Loom 1.13.6, et Loom refuse de remapper un mod construit par un Loom plus récent que lui. La montée n'a rien cassé dans `fabric`, `fabric1201`, `neoforge`, `forge`, `forge1192`, `forge1182` ni `forge1165` (qui a son propre Loom). Un seul changement de configuration : depuis Loom 1.13 le processeur d'annotations Mixin n'est plus actif par défaut, donc `loom { mixin { useLegacyMixinAp = true } }` dans `fabric`, `fabric1201` et `fabric12111` (sinon plus de refmap : `xpack.refmap.json` vérifié présent dans les trois jars).
- Fabric Loader **0.18.4** à la compilation, `>=0.18.1` exigé par le jar (minimum de Fabric pour la 1.21.11) ; Mod Menu **17.0.1** (facultatif à l'exécution) ; Gradle 8.14.3 (celui du wrapper) ; Java 21 (compilation et lancement).
- `fabric.mod.json` : `minecraft >=1.21.11 <1.21.12`, `java >=21`. La plage n'est pas élargie à 1.21.9 et 1.21.10 : le jeu y est différent (Mod Menu 16 et Loader 0.17 sur ces versions) et rien n'a été compilé contre elles.

**Couches** : `fabric/1.21.11/build.gradle` compile `fabric/commun/java` (entrée Fabric et Mod Menu, inchangées), `common`, `shared/commun` et `shared/1.21.11`, avec le remplacement par chemin des couches Forge (liste `couches = ["1.21.11", "commun"]`). `1.21.1` (1.21.1) n'est pas dans la liste : ses trois fichiers (`Compat`, `ClientAdvancementsMixin`, `ClientPacketListenerMixin`) sont tous remplacés. Seuls `fabric.mod.json` et les deux `*.mixins.json` (niveau Java 21, un mixin de plus dans l'obligatoire) sont propres au projet.

**Contenu de `shared/1.21.11`** (seulement ce qui diffère de `commun`) :
- `Gfx` : `GuiGraphics.pose()` est une `Matrix3x2fStack` (2D : `pushMatrix`/`translate(x, y)`, le `z` est ignoré, l'ordre de dessin fait l'empilement) ; **un texte sans canal alpha est invisible depuis la 1.21.6** (avant, le jeu le rendait opaque) : `Gfx` ajoute l'alpha comme le faisait le jeu ; `label` passe par le collecteur de texte (`MultiLineLabel.visitLines`).
- `XScreen` : `keyPressed(KeyEvent)` (voir `keyDown` plus bas) ; le fond est dessiné par le jeu avant `render`, `Compat.background` ne fait rien.
- `XToast` et `ToastHost` : `Toast` est coupé en `update` (visibilité voulue) et `render(GuiGraphics, Font, long)` ; nos toasts décident de leur durée en dessinant, la visibilité demandée est celle du dernier dessin. `ToastComponent` devient `ToastManager`.
- `Widgets` : `MultiLineEditBox.Builder`, `CycleButton.builder(affichage, valeur de départ)`, clic = `MouseButtonEvent`.
- `Game` : `Identifier` à la place de `ResourceLocation`, `LevelLoadingScreen` (écran de chargement du terrain), `Screenshot.grab(…, échelle, …)`.
- `Compat` : `Identifier`, plus de repère d'objet hors écran.
- `Versioned` : événements de clic et de survol en `record` (`ClickEvent.RunCommand`, `HoverEvent.ShowText`…), `SharedConstants.getCurrentVersion().name()`, `ResourceKey.identifier()`, `GameProfile` en `record`, permissions par `PermissionSet` (`Permissions.COMMANDS_GAMEMASTER`, le niveau 2 d'avant), `Window.handle()`, `Minecraft.schedule` à la place de `tell`.
- `ItemIcons` : **ne fait rien** (voir « Non porté »).
- Mixins remplacés : `ClientAdvancementsMixin` (`Identifier`), `ClientPacketListenerMixin` (`sendUnsignedCommand` n'existe plus : `sendUnattendedCommand(String, Screen)`, utilisé par les liens cliquables du chat, y compris `/xpack support`), `GameRendererToastsMixin` (cible `ToastManager.render`, `nextStratum()` avant nos toasts et le chrono), `ToastComponentAccessor` (cible `ToastManager`).
- **Mixin ajouté : `ClientCommonPacketListenerMixin` (obligatoire)**. En 1.21.11, F3+F4 et F3+N n'envoient plus `/gamemode …` mais directement `ServerboundChangeGameModePacket` : sans ce mixin, l'alerte anti-triche « commande de triche » ne se déclencherait plus pour ces deux raccourcis. Le paquet est présenté à l'anti-triche comme la commande `gamemode <mode>` qu'il remplace, avec la même alerte, et repart à la confirmation.

**Ajouts à `shared/commun`** (même comportement qu'avant pour les autres versions, vérifié par `./gradlew build` et `forge1165` en `--release 8`) :
- `Versioned` (nouvelle charnière, remplacée seulement par `1.21.11`, aucune autre couche n'a besoin d'en avoir une) : les appels de `XPackClient`, `SpeedrunClient`, `MinecraftUi`, `XPackCommands` qui ne s'écrivent plus pareil, extraits tels quels.
- `ToastHost` (nouvelle charnière) : enveloppe `ToastComponent` pour que `XToast`, `XPackToasts` et les trois toasts ne nomment plus ce type ; `XToast` de `1.19.2` et `GameRendererToastsMixin` (main et `1.19.2`) appellent `new ToastHost(toasts)`.
- `XScreen` (main, `1.19.2`, `1.18.2`, `1.16.5`) : crochet `keyDown(keyCode, scanCode, modifiers)` ; `SpeedrunScreen` le redéfinit à la place de `keyPressed`, dont la signature a changé en 1.21.9.
- `XPackClient` : deux variables de type `ResourceLocation` deviennent `Object` (elles ne servent qu'à `toString()`).

**Non porté, à décider** : le rendu des icônes d'objets de mods (#189, `ItemIcons`). Depuis la 1.21.6 l'interface se dessine en deux temps (état de rendu puis `GuiRenderer`, qui ne cible que la cible principale) : l'ancien rendu dans une image n'a plus d'équivalent simple. Le client 1.21.11 ne répond donc à aucune demande d'icône ; le serveur garde celles qu'il lit dans les fichiers du modpack, les autres restent le losange du site. Rien n'est envoyé en plus : c'est seulement une réponse de moins.

**Aucune nouvelle donnée envoyée** : tout le code qui envoie (`common/`, `XPackClient`) est commun et inchangé.

**CI** : workflow « Mod », comme les autres versions (voir « CI »). **Pas dans « Publish »** : à ajouter quand le propriétaire l'aura testé en jeu.

**Non vérifié en jeu** (compilé, jar construit, refmap généré avec toutes les cibles de mixin résolues ; jamais lancé) : démarrage et écran titre, monde solo et multijoueur, Mod Menu, bouton ⚙ et badge du menu pause, écrans (réglages, support, équipe, speedrun, alertes), saisie multiligne du support, boutons à valeurs, couleur et netteté du texte, toasts (haut à droite via la file du jeu, autres coins, empilement avec les toasts du jeu), chrono du speedrun et sa touche de capture, `/xpack …` tapé ou cliqué dans le chat, alerte anti-triche sur `/give` tapé, cliqué et sur F3+F4 / F3+N, progrès et statistiques en temps réel, catalogue des progrès, détection du modpack.

## Fabric 1.21.9 à 1.21.10 (#28)

**Décision : quatrième sous-projet Fabric `fabric/1.21.10/`, dans le build racine, un seul jar pour 1.21.9 et 1.21.10.** Jar : `fabric/1.21.10/build/libs/xpack-companion-fabric-1.21.10-<version>.jar`, `fabric.mod.json` : `minecraft >=1.21.9 <1.21.11`. Loader `>=0.17.0` exigé par le jar : le minimum de la première Fabric API de cette version, pas celui de la compilation (un modpack figé sur un Loader plus ancien que 0.18.1 était refusé au démarrage). Sans Fabric API. Outils : Loom et Loader du build racine (0.18.4), Mod Menu 16.0.1, Java 21 (`fabric12110_…` dans `gradle.properties`).

**Un jar pour deux versions** : le sous-projet compile sans erreur contre 1.21.10 **et** contre 1.21.9 (`-Pfabric12110_minecraft_version=1.21.9`) avec les mêmes sources, y compris toutes les cibles de mixin. Il n'y a pas de test en jeu automatique pour la 1.21.9 (le test Docker tourne en 1.21.10).

**Couches** : `["1.21.10", "1.21.11", "commun"]`. La 1.21.9 a apporté les événements de saisie (`MouseButtonEvent`, `KeyEvent`), la pile 2D `Matrix3x2fStack` et l'interface « extraite » : tout ce que la couche `1.21.11` fait pour cela vaut déjà pour 1.21.9 et 1.21.10 (`XScreen`, `XToast`, `ToastHost`, `ItemIcons`, mixins de toasts et d'alerte F3+F4 / F3+N). La 1.21.11 n'ajoute que quelques renommages, que `1.21.10` défait.

**Contenu de `shared/1.21.10`** (uniquement ce qui diffère de `1.21.11`) :
- `Compat`, `Game`, `ClientAdvancementsMixin` : `ResourceLocation` à la place de `Identifier` (renommé en 1.21.11).
- `Versioned` : `dimension().location()` (au lieu de `identifier()`) et `player.hasPermissions(2)` (au lieu de `permissions().hasPermission(...)`).
- `Widgets` : `CycleButton.builder(display).withValues(...).withInitialValue(...)` (la valeur de départ dans le builder est née en 1.21.11).
- `Gfx` : texte sur plusieurs lignes par `MultiLineLabel.render(g, Align.CENTER, x, y, 9, true, couleur)` (`TextAlignment` et `visitLines` n'existent qu'en 1.21.11).
- `ClientPacketListenerMixin` : sans `@Nullable` de jspecify (absent du classpath de 1.21.10).

**Aucune nouvelle donnée envoyée** : code qui envoie inchangé. **Non publié** : pas dans « Publish » ni dans les workflows ; à ajouter après les tests en jeu du propriétaire.

## Fabric 1.21.4 (#28)

**Décision : cinquième sous-projet Fabric `fabric/1.21.4/`, dans le build racine.** Jar : `fabric/1.21.4/build/libs/xpack-companion-fabric-1.21.4-<version>.jar`, `fabric.mod.json` : `minecraft >=1.21.4 <1.21.5`. Loader `>=0.16.9` exigé par le jar : le minimum de la première Fabric API de cette version, pas celui de la compilation (un modpack figé sur un Loader plus ancien que 0.18.1 était refusé au démarrage). Sans Fabric API. Mod Menu 13.0.2, Loader 0.18.4, Java 21 (`fabric12104_…` dans `gradle.properties`). Les autres 1.21.x ont leur sous-projet : `fabric12103` (1.21.2–1.21.3), `fabric12105` (1.21.5), `fabric12108` (1.21.6–1.21.8), `fabric12110` (1.21.9–1.21.10).

**Couches** : `["1.21.4", "1.21.1", "commun"]` : la 1.21.4 garde la pile de pose `PoseStack` et le dessin de la 1.21.1 (`commun`), mais a déjà le `ToastManager` et l'interface `Toast` « mise à jour / dessin » de la 1.21.11. `shared/1.21.4` ne contient donc que :
- `XToast`, `ToastHost`, `ToastComponentAccessor` : copies de `1.21.11` (le nom `ToastManager`, `Toast.update/render`).
- `GameRendererToastsMixin` : comme `1.21.11` sans `nextStratum()` (né en 1.21.6).
- `Compat` : celle de `1.21.1` sans `toastTime` (le `ToastHost` appelle directement le gestionnaire) et sans le repère d'icônes hors écran (`applyModelViewMatrix` n'existe plus).
- `ItemIcons` : la version **inerte** de `1.21.11` (le rendu hors écran de `commun` ne compile plus : `TextureTarget`, `VertexSorting`).
- `Versioned` : celle de `commun` avec `Minecraft.execute` au lieu de `tell`.
- `xpack.mixins.json` sans `ClientCommonPacketListenerMixin` (paquet de mode de jeu F3+F4 propre à la 1.21.11 ; en 1.21.4 F3+F4 passe par une commande, déjà surveillée).

**Aucune nouvelle donnée envoyée.** **Non publié** : pas dans « Publish » ni dans les workflows.

## Fabric 1.21.5 (#28)

**Décision : sous-projet Fabric `fabric/1.21.5/`, dans le build racine.** Jar : `fabric/1.21.5/build/libs/xpack-companion-fabric-1.21.5-<version>.jar`, `fabric.mod.json` : `minecraft >=1.21.5 <1.21.6`. Loader `>=0.16.10` exigé par le jar : le minimum de la première Fabric API de cette version, pas celui de la compilation (un modpack figé sur un Loader plus ancien que 0.18.1 était refusé au démarrage). Sans Fabric API. Mod Menu 14.0.0, Loader 0.18.4, Java 21 (`fabric12105_…` dans `gradle.properties`).

**Couches** : `["1.21.5", "1.21.4", "1.21.1", "commun"]` : pour le code du mod, la 1.21.5 est identique à la 1.21.4, sauf les événements de clic et de survol du chat, devenus des `record`. `shared/1.21.5` ne contient donc que `Versioned` (celle de `1.21.4` avec `ClickEvent.RunCommand`, `SuggestCommand`, `OpenFile` et `HoverEvent.ShowText`). Mixins et fichiers JSON comme en 1.21.4.

**Aucune nouvelle donnée envoyée.** **Non publié** : pas dans « Publish » ni dans les workflows.

## Fabric 1.21.2 à 1.21.3 (#28)

**Décision : sous-projet Fabric `fabric/1.21.3/`, dans le build racine, un seul jar pour 1.21.2 et 1.21.3.** Jar : `fabric/1.21.3/build/libs/xpack-companion-fabric-1.21.3-<version>.jar`, `fabric.mod.json` : `minecraft >=1.21.2 <1.21.4`. Loader `>=0.16.7` exigé par le jar : le minimum de la première Fabric API de cette version, pas celui de la compilation (un modpack figé sur un Loader plus ancien que 0.18.1 était refusé au démarrage). Sans Fabric API. Mod Menu 12.0.0, Loader 0.18.4, Java 21 (`fabric12103_…` dans `gradle.properties`).

**Couches** : `["1.21.4", "1.21.1", "commun"]` : aucune couche propre. Les toasts de la 1.21.2 et de la 1.21.3 ont déjà `ToastManager` et la séparation `update` / `render` de la 1.21.4 ; le reste est comme en 1.21.1. Le sous-projet compile sans erreur contre 1.21.3 et contre 1.21.2 (`-Pfabric12103_minecraft_version=1.21.2`). Mixins et fichiers JSON comme en 1.21.4. Test Docker réel seulement pour 1.21.3.

**Aucune nouvelle donnée envoyée.** **Non publié** : pas dans « Publish » ni dans les workflows.

## Fabric 1.21.6 à 1.21.8 (#28)

**Décision : sixième sous-projet Fabric `fabric/1.21.8/`, dans le build racine, un seul jar pour 1.21.6, 1.21.7 et 1.21.8.** Jar : `fabric/1.21.8/build/libs/xpack-companion-fabric-1.21.8-<version>.jar`, `fabric.mod.json` : `minecraft >=1.21.6 <1.21.9`. Loader `>=0.16.13` exigé par le jar : le minimum de la première Fabric API de cette version, pas celui de la compilation (un modpack figé sur un Loader plus ancien que 0.18.1 était refusé au démarrage). Sans Fabric API. Mod Menu 15.0.0, Loader 0.18.4, Java 21 (`fabric12108_…` dans `gradle.properties`).

**Un jar pour trois versions** : le sous-projet compile sans erreur contre 1.21.8, 1.21.7 **et** 1.21.6 (`-Pfabric12108_minecraft_version=1.21.6`) avec les mêmes sources, y compris toutes les cibles de mixin. Le test en jeu automatique (Docker) tourne en 1.21.8, 1.21.7 et 1.21.6 (`jeuAussi`, #73 et #74).

**Couches** : `["1.21.6", "1.21.10", "1.21.11", "commun"]`. La 1.21.6 a apporté la pile 2D `Matrix3x2fStack`, `nextStratum()` et le texte sans alpha invisible : `1.21.11` (Gfx, toasts, mixins) et `1.21.10` (`ResourceLocation`, `Compat`, `Game`) s'appliquent tels quels. Les événements de saisie (`KeyEvent`, `MouseButtonEvent`) ne sont nés qu'en 1.21.9 ; `shared/1.21.6` ne contient donc que :
- `XScreen` : copie de celui de `commun` (`keyPressed(int, int, int)`).
- `Versioned` : celui de `1.21.10` avec les touches en `InputConstants.getKey(code, scan)`, `Window.getWindow()`, `GameProfile.getName()/getId()` (authlib 6) et `Minecraft.execute`.
- `Widgets` : celui de `1.21.10` avec `CycleButton.onPress()` sans événement.
- `Gfx` : celui de `1.21.10` avec `MultiLineLabel.renderCentered` (le `render(…, Align, …)` est né en 1.21.9).

**Aucune nouvelle donnée envoyée** : code qui envoie inchangé. **Non publié** : pas dans « Publish » ni dans les workflows ; à ajouter après les tests en jeu du propriétaire.

## Fabric 26.x (#29)

**Décision : projet Gradle à part `fabric/26.x/`** (comme `forge/1.16.5/` : son wrapper, ses versions lues dans le `gradle.properties` racine, `fabric26_…`), qui fabrique **quatre jars**, un par plage du jeu. Fabric seulement (pas de NeoForge ni de Forge 26.x pour l'instant).

**Pourquoi un projet à part.** Depuis la 26.1 le jeu n'est plus obfusqué : plus de mappings ni de remappage. Fabric le prend en charge avec le plugin `net.fabricmc.fabric-loom` (Loom 1.19.7, sans remappage ; `fabric-loom-remap` reste pour les anciennes versions), qui exige **Gradle 9.8 et Java 25** pour faire tourner Gradle (métadonnées du plugin : API Gradle 9.8.0, JVM 25). Le build racine est sur Gradle 8.14.3 / Loom 1.13.6, qui ne sait pas lire un jeu non obfusqué : le monter en Gradle 9 toucherait tous les autres jars (ModDevGradle, Loom 1.13, Mod Menu 17 compilé par Loom 1.13…). `fabric/26.x/` a donc son wrapper Gradle 9.8.2 (celui du mod d'exemple de Fabric) et se lance avec un JDK 25 (`JAVA_HOME`). Le code est compilé en `--release 25` ; la source partagée reste en Java 8 (contrôle : `forge1165`).

**Quatre jars, pourquoi.** Chaque version 26.x casse des appels du mod, d'une façon qu'on ne peut pas écrire une seule fois pour deux versions voisines (même source compilée contre les deux) :

| Jar | Minecraft (`fabric.mod.json`) | Couches | Compilé et vérifié contre |
|---|---|---|---|
| `xpack-companion-fabric-26.1.2-<version>.jar` | `>=26.1 <=26.1.2` | `26.1`, `1.21.11`, `commun` | 26.1, 26.1.1, 26.1.2 : **classes identiques octet pour octet** |
| `xpack-companion-fabric-26.2-<version>.jar` | `26.2` | `26.2`, puis les mêmes | 26.2 |
| `xpack-companion-fabric-26.3-<version>.jar` | `26.3` | `26.3`, `26.2`, puis les mêmes | 26.3 |
| `xpack-companion-fabric-26.4-<version>.jar` | `26.4` | `26.4`, `26.3`, `26.2`, puis les mêmes | 26.4 |

- 26.1 → 26.2 : l'écran ouvert, l'interface masquée (F1), le chat et les toasts passent de `Minecraft` à `Minecraft.gui` (`gui.setScreen`, `gui.screen()`, `gui.hud`, `gui.toastManager()`) ; les toasts sont dessinés par `Gui` et non plus par `GameRenderer`.
- 26.2 → 26.3 : la fenêtre passe de **GLFW à SDL3** (plus de `org.lwjgl.glfw` : codes de touches SDL, `InputConstants.Type.KEYBOARD`, `KeyEvent` sans `scancode`, `isKeyDown(int)`) ; `DisplayInfo`, `ClientAdvancements` et le paquet des progrès deviennent des `record` ; liens en `URI`.
- 26.3 → 26.4 : `extractRenderState` des écrans ne reçoit plus que le `GuiGraphicsExtractor` (souris et fraction de tick dedans) ; sons en `Holder<SoundEvent>` ; `SharedSuggestionProvider` disparaît (arbre des commandes du client dans `SuggestionBox`) ; `AbstractWidget.visible` n'est plus public ; paquet de ramassage en `record`.
- Nom du jar : sa plus haute version, comme `forge-1.18.2` (1.18.1–1.18.2) et `fabric-1.20.1` (1.20–1.20.1). Les plages ne sont pas élargies aux correctifs futurs (26.2.1…) : rien n'a été compilé contre eux.

**Construire et contrôler** (JDK 25) : `cd fabric/26.x && ./gradlew build -Pfabric26_minecraft_version=<v>` avec `26.1.2`, `26.2`, `26.3` ou `26.4` (défaut du `gradle.properties` racine : 26.4). La version donnée choisit la plage, donc les couches et la plage écrite dans `fabric.mod.json` (`fabric/26.x/build.gradle`, table `plages`). `-Pfabric26_minecraft_version=26.1` ou `26.1.1` compile le jar 26.1–26.1.2 contre ces versions : contrôle à refaire après toute modification de `shared/`, comme pour Forge 1.18.1. Les quatre jars sortent dans `fabric/26.x/build/libs/`. Sans remappage, il n'y a ni refmap ni contrôle des cibles de mixin à la compilation : elles ont été vérifiées une à une avec `javap` sur le jeu de chaque version (méthode, signature, appel redirigé), y compris l'envoi de `ServerboundChangeGameModePacket` par F3+F4 / F3+N.

**Outils** (`gradle.properties` racine) : Fabric Loader **0.20.1** à la compilation et `>=0.20.1` exigé par les jars (plus bas non vérifié) ; Mod Menu **21.0.2** en `compileOnly` (seule l'interface `ModMenuApi` sert, la même de Mod Menu 18 pour 26.1 à 22 pour 26.4) ; `java >=25` ; sans Fabric API ; mixins en `JAVA_25`, sans refmap.

**Contenu des couches** (chacune ne contient que ce qui diffère de la précédente ; un fichier remplace celui du même chemin) :
- `26.1` (sur `1.21.11`) : `Gfx`, `XScreen`, `XToast` (`GuiGraphics` devient `GuiGraphicsExtractor`, `render` devient `extractRenderState`, `drawString` devient `text`…) ; `Compat` (icône d'un progrès en `ItemStackTemplate`) ; `Versioned` (chat par `addClientSystemMessage`, difficulté par `getSerializedName`) ; mixins `GameRendererToastsMixin` (`GameRenderer.extractGui`) et `PauseBadgeMixin` (`extractRenderState`).
- `26.2` : `Screens`, `Game` (`isLocalServer`, cible de rendu de `GameRenderer` pour la capture d'écran du test), `ToastHost`, `Versioned` (chat de `gui.hud`) ; `GameRendererToastsMixin` vise `Gui.extractRenderState(DeltaTracker, boolean, boolean)` (même nom de mixin, toujours facultatif).
- `26.3` : `Versioned` (touches SDL : pavé numérique par `InputConstants.KEY_NUMPAD*`, Échap, `isKeyDown`, nom d'une touche sans construire de `KeyEvent`), `XScreen` (`keycode`), `Compat` (accesseurs de `record`, `URI`), `ClientAdvancementsMixin` (`progress()`, `added()`). Les noms de touches enregistrés (`key.keyboard.keypad.1`…) ne changent pas.
- `26.4` : `XScreen` et `PauseBadgeMixin` (rendu sans souris), `Screens` (`isVisible()`), `UiSounds` (`Holder.direct`), `ClientPacketListenerMixin` (`itemId()`…), `CommandTreeMixin` (vise `SuggestionBox.fromPacket` et hérite de `CommandBox` pour ajouter /xpack à son `dispatcher`).
- Hérité sans changement de `1.21.11` : `Widgets`, `ItemIcons` (**inerte**, comme en 1.21.11 : pas de rendu hors écran simple), `ClientCommonPacketListenerMixin` (alerte anti-triche sur F3+F4 / F3+N par le paquet de changement de mode), `ToastComponentAccessor`, `ClientPacketListenerMixin` (jusqu'à 26.3).

**Ajouts à `shared/commun`** (même comportement qu'avant pour toutes les autres versions ; vérifié par `./gradlew :common:test build` et `cd forge/1.16.5 && ./gradlew compileJava`) :
- `Screens` (nouvelle charnière, publique) : `set`, `current`, `hideGui`, `isVisible`. Tous les `mc.setScreen(…)`, `minecraft.setScreen(…)`, `mc.screen`, `options.hideGui` de `commun` passent par elle.
- `UiSounds` (nouvelle charnière) : le son « défi accompli » et la lecture d'un son d'interface (`XPackSounds`).
- `Versioned` (main et `1.21.11`) : `chat`, `difficultyName`, `keypad`, `isEscape` ; `SpeedrunClient` et `SpeedrunScreen` ne nomment plus GLFW.
- `XPackCommands.register` devient générique (`<S>`) et `CommandTreeMixin` lit `CommandDispatcher<?>` : même méthode pour Mixin (type effacé).
- `XPackClient.translate` : `Language.getInstance().has` au lieu de `I18n.exists` (retiré en 26.2 ; c'est ce qu'il appelait).

**Aucune nouvelle donnée envoyée** : le code qui envoie (`common/`, `XPackClient`) est le même ; seuls des appels au jeu changent de forme.

**CI** : workflow « Mod », un job de construction par plage (`fabric/26.x`, JDK 25, `options` de `versions.json`). MC-Runtime-Test 5.0.0 n'a pas encore de jar 26.4 : le test en jeu 26.4 répond NON GÉRÉ, sans échec (#55).

**Non vérifié en jeu** (compilé, jars construits, cibles des mixins vérifiées par `javap` ; jamais lancé), pour chacun des quatre jars : démarrage et écran titre, monde solo et multijoueur, Mod Menu, bouton ⚙ et badge du menu pause, écrans (réglages, support, équipe, speedrun, alertes), saisie multiligne du support, boutons à valeurs, couleur et netteté du texte, toasts (dessinés par `Gui` depuis 26.2), chrono du speedrun, ses touches par défaut (pavé numérique, codes SDL en 26.3 et 26.4) et la capture d'une touche, `/xpack …` tapé, cliqué et proposé par les suggestions du chat (`SuggestionBox` en 26.4), alerte anti-triche sur `/give` tapé, cliqué et sur F3+F4 / F3+N, sons des succès (`Holder` en 26.4), progrès et statistiques en temps réel, catalogue des progrès, détection du modpack. Quilt non vérifié. Fabric Loader plus ancien que 0.20.1 non essayé.
