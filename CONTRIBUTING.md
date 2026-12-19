# Contributing to XPack Companion

*Français plus bas.*

Thanks for your interest! This repository holds the source code of the XPack Companion client mod. The XPack website and API are not open source; the mod talks to the public API at `api.xpack.saaoz.fr`.

## Build

| What | Command | Java |
|---|---|---|
| Core unit tests | `./gradlew :common:test` | 21 |
| Fabric 1.21.1, 1.20.1, 1.19.2, 1.20.4, 1.18.2, 1.21.11, 1.21.9-1.21.10, 1.21.6-1.21.8, 1.21.4, 1.21.5 and 1.21.2-1.21.3, NeoForge 1.21.1, 1.21.11, 1.21.9-1.21.10, 1.21.6-1.21.8 and 1.21.4, Forge 1.21.1, 1.20.1, 1.19.2 and 1.18.2 | `./gradlew build` | 21 |
| Forge 1.16.5 | `cd forge/1.16.5 && ./gradlew build` | 21 (compiles with `--release 8`) |
| Forge 1.12.2 | `cd forge/1.12.2 && ./gradlew setupDecompWorkspace build` | 8 |
| Forge 1.7.10 | `cd forge/1.7.10 && ./gradlew build` | 25 for Gradle, 8 installed for compiling |
| Fabric 26.x (one jar per range) | `cd fabric/26.x && ./gradlew build -Pfabric26_minecraft_version=26.4` (or `26.1.2`, `26.2`, `26.3`) | 25 |

`./gradlew build` does **not** rebuild the 1.16.5, 1.12.2, 1.7.10 and Fabric 26.x jars: they are separate Gradle projects. Details are in [DEVELOPPEMENT.md](DEVELOPPEMENT.md) (French). A map of the code: [ARCHITECTURE.md](ARCHITECTURE.md).

Layout: one folder per loader, one subfolder per version (`fabric/1.21.5`, `forge/1.19.2`, `neoforge/1.21.1`); Minecraft code shared across loaders lives in `shared/commun` plus one layer per version (`shared/1.21.4`…). `versions.json` lists every jar: Gradle and the CI read it. The CI (workflow « Mod ») only builds and tests what a pull request changes; a docs-only pull request runs nothing.

`scripts/test-local.sh` runs all of the above in one go, plus checks that catch what a build does not: missing translation keys (a button would show `xpack.settings.x` as its label), mixin classes named in a `mixins.json` but missing (the game will not start), and leftover merge markers. Add `--jeu` to launch the real client and watch it for a crash, an error, a freeze or an option that cannot be used. On Windows, run it from Git Bash.

## Ground rules

These rules protect players (many of them are young) and keep the mod acceptable on Modrinth and CurseForge. A pull request that breaks one of them will not be merged.

- **No new data sent without discussion.** Open an issue first. Any change to what the mod sends must update the "Your data" section of the README in the same pull request.
- **No new personal data** (real name, birth date, chat, logs, files…).
- **Prevent rather than punish.** The anti-cheat only records signals and asks for confirmation; it never bans, kicks or blocks the game. A new automatic signal must come with its false-positive story (quests, farms, chests, jetpacks…).
- **Speedrun features stay off by default**: no timer, keybind or HUD unless the player enables them.
- **Client-side only**: servers and modpacks must never need the mod.
- **Both languages**: every player-facing text goes into both `shared/commun/resources/assets/xpack/lang/en_us.json` and `fr_fr.json`.
- A wrong name in a required mixin crashes the game at startup: say on which loaders you tested in game.
- **Shared code is Java 8**: `common/`, `shared/commun` and every `shared/<version>` layer are also compiled for Minecraft 1.16.5 (Java 8). No `record`, `var`, `switch` with `->`, `instanceof` with a variable, text blocks, `List.of`, `Stream.toList`, `String.strip`… Use the helpers in `common/…/core/J8.java` (`J8.listOf`, `J8.toList`, `J8.strip`…). The Forge 1.16.5 build fails if Java 9+ code slips in.

## Pull requests

1. Fork, create a branch, keep changes focused.
2. Run `scripts/test-local.sh` (it covers `./gradlew :common:test build` and the 1.12.2 / 1.7.10 builds when the matching JDKs are installed).
3. Describe what you tested, and on which loader and Minecraft version.

Security issues: do not open a public issue, see [SECURITY.md](SECURITY.md).

## Releasing (maintainers)

1. Bump `mod_version` in the three `gradle.properties` (root, `forge/1.12.2/`, `forge/1.7.10/`): the workflow fails if they differ.
2. Write `release-notes/<version>.md`: English first, then French. The same text goes on every CurseForge file.
3. Merge to `main`, then Actions → **Publish** → Run workflow (branch `main`), and pick the release type and the jars.
4. The `CURSEFORGE` secret (CurseForge author API token) lives in the `curseforge` environment of this repository (Settings → Environments).

Run on a pull request that edits the workflow, it only builds and checks the jars; nothing is published.

By contributing, you agree that your contributions are licensed under the [MIT license](LICENSE).

---

# Contribuer à XPack Companion

Merci de ton intérêt ! Ce dépôt contient le code source du mod client XPack Companion. Le site et l'API XPack ne sont pas open source ; le mod parle à l'API publique `api.xpack.saaoz.fr`.

## Compiler

| Quoi | Commande | Java |
|---|---|---|
| Tests du cœur | `./gradlew :common:test` | 21 |
| Fabric 1.21.1, 1.20.1, 1.19.2, 1.20.4, 1.18.2, 1.21.11, 1.21.9-1.21.10, 1.21.6-1.21.8, 1.21.4, 1.21.5 et 1.21.2-1.21.3, NeoForge 1.21.1, 1.21.11, 1.21.9-1.21.10, 1.21.6-1.21.8 et 1.21.4, Forge 1.21.1, 1.20.1, 1.19.2 et 1.18.2 | `./gradlew build` | 21 |
| Forge 1.16.5 | `cd forge/1.16.5 && ./gradlew build` | 21 (compile en `--release 8`) |
| Forge 1.12.2 | `cd forge/1.12.2 && ./gradlew setupDecompWorkspace build` | 8 |
| Forge 1.7.10 | `cd forge/1.7.10 && ./gradlew build` | 25 pour Gradle, 8 installé pour compiler |
| Fabric 26.x (un jar par plage) | `cd fabric/26.x && ./gradlew build -Pfabric26_minecraft_version=26.4` (ou `26.1.2`, `26.2`, `26.3`) | 25 |

`./gradlew build` ne reconstruit **pas** les jars 1.16.5, 1.12.2, 1.7.10 et Fabric 26.x : ce sont des projets Gradle à part. Tous les détails sont dans [DEVELOPPEMENT.md](DEVELOPPEMENT.md). Une carte du code : [ARCHITECTURE.md](ARCHITECTURE.md).

Organisation : un dossier par loader, un sous-dossier par version (`fabric/1.21.5`, `forge/1.19.2`, `neoforge/1.21.1`) ; le code Minecraft commun aux loaders est dans `shared/commun` et une couche par version (`shared/1.21.4`…). `versions.json` liste tous les jars : Gradle et la CI le lisent. La CI (workflow « Mod ») ne construit et ne teste que ce que la PR modifie ; une PR de documentation ne lance rien.

`scripts/test-local.sh` enchaîne tout ce qui précède, plus ce qu'une compilation ne voit pas : clés de langue manquantes (le bouton afficherait `xpack.settings.x` au lieu de son libellé), classe de mixin citée par un `mixins.json` mais inexistante (le jeu ne démarre pas), marqueurs de fusion oubliés. Avec `--jeu`, il lance le vrai client et le surveille : crash, erreur, gel, option inutilisable. Sous Windows, le lancer depuis Git Bash.

## Règles

Elles protègent les joueurs (dont beaucoup sont jeunes) et gardent le mod acceptable sur Modrinth et CurseForge. Une PR qui en enfreint une ne sera pas fusionnée.

- **Aucune nouvelle donnée envoyée sans discussion.** Ouvre d'abord une issue. Tout changement de ce que le mod envoie met à jour la section « Tes données » du README dans la même PR.
- **Aucune nouvelle donnée personnelle** (nom, date de naissance, chat, journaux, fichiers…).
- **Prévenir plutôt que punir.** L'anti-triche enregistre des signaux et demande confirmation ; il ne bannit, n'expulse et ne bloque jamais le jeu. Tout nouveau signal automatique doit venir avec son histoire de faux positifs (quêtes, fermes, coffres, jetpacks…).
- **Le speedrun reste désactivé par défaut** : aucun chrono, aucune touche, aucun HUD tant que le joueur ne l'a pas activé.
- **Client uniquement** : ni les serveurs ni les modpacks ne doivent avoir besoin du mod.
- **Les deux langues** : chaque texte affiché aux joueurs va dans `shared/commun/resources/assets/xpack/lang/fr_fr.json` et `en_us.json`.
- Un mixin obligatoire au nom faux fait planter le jeu au démarrage : indique sur quels loaders tu as testé en jeu.
- **Code partagé = Java 8** : `common/`, `shared/commun` et chaque couche `shared/<version>` sont aussi compilés pour Minecraft 1.16.5 (Java 8). Pas de `record`, de `var`, de `switch` avec `->`, d’`instanceof` avec variable, de bloc de texte, de `List.of`, de `Stream.toList`, de `String.strip`… : utiliser les équivalents de `common/…/core/J8.java` (`J8.listOf`, `J8.toList`, `J8.strip`…). Le build Forge 1.16.5 échoue si du Java 9+ s’y glisse.

## Pull requests

1. Fork, crée une branche, garde des changements ciblés.
2. Lance `scripts/test-local.sh` (il couvre `./gradlew :common:test build` et les builds 1.12.2 / 1.7.10 si les JDK voulus sont installés).
3. Décris ce que tu as testé, avec quel loader et quelle version de Minecraft.

Faille de sécurité : pas d'issue publique, voir [SECURITY.md](SECURITY.md).

## Publier une version (mainteneurs)

1. Monter `mod_version` dans les trois `gradle.properties` (racine, `forge/1.12.2/`, `forge/1.7.10/`) : le workflow échoue s'ils diffèrent.
2. Écrire `release-notes/<version>.md` : l'anglais d'abord, puis le français. Le même texte part sur chaque fichier CurseForge.
3. Fusionner sur `main`, puis Actions → **Publish** → Run workflow (branche `main`), en choisissant le type de version et les jars.
4. Le secret `CURSEFORGE` (jeton d'API d'auteur CurseForge) se trouve dans l'environnement `curseforge` de ce dépôt (Settings → Environments).

Lancé sur une PR qui modifie le workflow, il construit et vérifie les jars sans rien publier.

En contribuant, tu acceptes que tes contributions soient publiées sous [licence MIT](LICENSE).
