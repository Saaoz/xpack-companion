# XPack Companion — architecture

*Français plus bas : [Architecture (français)](#architecture-français).*

A map of the code, to find your way before reading it. How to build, test and release is in [CONTRIBUTING.md](CONTRIBUTING.md); per-port details are in [DEVELOPPEMENT.md](DEVELOPPEMENT.md) (French).

## The big picture

The mod is client-only. It watches the game (advancements, quests, inventory, commands), turns what it sees into events, and sends them to the XPack API. It shows toasts and screens in game. One code base produces 19 jars: Fabric 1.20.1 to 26.x, Forge 1.7.10 to 1.20.1, NeoForge 1.21.1.

```mermaid
flowchart TB
    subgraph loaders["Loaders: thin entry points"]
        fabric["fabric/&lt;version&gt;<br/>+ fabric/commun"]
        forge["forge/1.16.5 … 1.20.1"]
        neo["neoforge/1.21.1"]
        legacy["forge/1.12.2 · forge/1.7.10<br/>+ forge/legacy"]
    end
    subgraph shared["shared/: Minecraft code"]
        couches["shared/&lt;version&gt;<br/>only what differs"]
        commun["shared/commun<br/>XPackClient, screens, toasts, mixins"]
    end
    core["common/: pure Java, no Minecraft<br/>XPackCore, ApiClient, Config, quests, anti-cheat"]
    api[("XPack API")]

    fabric --> commun
    forge --> commun
    neo --> commun
    couches -. replaces files of .-> commun
    commun --> core
    legacy --> core
    core --> api
```

| Layer | Folder | What lives there |
|---|---|---|
| Core | `common/` | Logic with no Minecraft dependency, compiled for Java 8 and tested with JUnit: `XPackCore` (worlds, advancements, quests, send queue), `ApiClient`, `Config`, `ModpackDetector`, `FtbQuests` / `BetterQuesting` / `QuestWatcher`, anti-cheat rules (`IntegrityRules`, `WorldIntegrity`), speedrun timer, `XPackEvents` (public API for other mods). |
| Shared Minecraft code | `shared/commun` | `XPackClient` (ticks, `/xpack` commands, advancements, stats, quests, anti-cheat), screens, toasts, sounds, mixins, translations (`lang/en_us.json`, `fr_fr.json`). Screens and toasts only draw through the `Gfx` facade; version-dependent calls go through `Versioned`, `Game`, `Widgets`. |
| Version layers | `shared/<version>` | Only the files that differ for a Minecraft version (often `Gfx`, `Versioned`, a mixin). |
| Loaders | `fabric/`, `forge/`, `neoforge/` | Entry point (`XPackFabric`, `XPackForgeClient`, `XPackNeoForge`) that calls `XPackClient.init(...)`, plus metadata (`fabric.mod.json`, `mods.toml`), mixin lists and `build.gradle`. |
| Old versions | `forge/1.12.2`, `forge/1.7.10`, `forge/legacy` | Too far from modern Minecraft for `shared/`: their own client (`Client1122`, `Client1710`), with screens and texts shared in `forge/legacy`. They still use `common/` and the translations. |
| Shared rules | `spec/` | `integrity-rules.json`: anti-cheat rules also read by the XPack site and API. |
| In-game tests | `scripts/jeu-docker/` | A headless Minecraft client in Docker, mini-modpacks and a fake API that checks every expected request. |
| CI | `.github/workflows/`, `scripts/ci/` | The "Mod" workflow and the "Publish" workflow (CurseForge). |

## How version layers stack

`versions.json` is the single list of ports. For each one, `couches` gives the `shared/` layers from highest to lowest priority, and `partage` gives extra source folders. Example, Fabric 1.21.5:

```json
"couches": ["1.21.5", "1.21.4", "1.21.1", "commun"], "partage": ["fabric/commun"]
```

`gradle/versions.gradle` (`xpackSources`) adds those folders to the jar's sources. A file in a higher layer **replaces** the file with the same path in the lower ones: `shared/1.21.5/.../Versioned.java` wins over `shared/1.21.4/.../Versioned.java`, which wins over `shared/commun/.../Versioned.java`. Layers follow the code, not the calendar: Fabric 1.21.6–1.21.8 stacks `1.21.6 > 1.21.10 > 1.21.11 > commun`, and the 26.x jars build on `1.21.11`.

`settings.gradle` reads the same file to include the Gradle subprojects. Ports with `"projet": null` (Forge 1.16.5, 1.12.2, 1.7.10, Fabric 26.x) are standalone Gradle projects with their own wrapper.

## Where to change what

| You want to… | Look at |
|---|---|
| Change what is sent, or when | `common/…/core/XPackCore.java`, `ApiClient.java` (and update "Your data" in the README) |
| Recognise a new launcher or quest mod | `ModpackDetector.java`, `FtbQuests.java`, `BetterQuesting.java` |
| Change a screen, a toast, a sound | `shared/commun/…/client/`, then `forge/legacy` for 1.12.2 / 1.7.10 |
| Fix one Minecraft version only | the matching `shared/<version>` layer, or create one and list it in `versions.json` |
| Add a port | an entry in `versions.json`, a folder `fabric/`, `forge/` or `neoforge/<version>`, then the steps in [DEVELOPPEMENT.md](DEVELOPPEMENT.md) |
| Change the anti-cheat rules | `spec/integrity-rules.json`, `IntegrityRules.java`, `WorldIntegrity.java` |
| Add text | `shared/commun/resources/assets/xpack/lang/` (always English **and** French) |

## CI: only what changed is built

The "Mod" workflow (`.github/workflows/mod.yml`) starts with a plan: `scripts/ci/plan.mjs` compares the changed files with `versions.json` and keeps only the touched versions. A change in a port folder builds that port; a change in a `shared/<version>` layer builds every port that stacks it; a change in `common/` or `shared/commun` builds every jar and runs the in-game test on one version per loader. A pull request that only touches documentation builds nothing. To rebuild on purpose, use "Run workflow" with the versions and a reason.

## Reading order

1. [README.md](README.md): what the mod does for players.
2. `common/`: `XPackCore`, `ApiClient`, `Config`, then `ModpackDetector` and `FtbQuests`.
3. `shared/commun`: `XPackClient`, `Gfx`, `Versioned`, then `XToast`, `XPackToasts` and the mixins (`PauseScreenMixin`, `GameRendererToastsMixin`).
4. `versions.json`, `gradle/versions.gradle`, then one layer, for example `shared/1.21.6`.
5. One entry point: `fabric/commun/…/XPackFabric.java`.
6. Anti-cheat: `spec/integrity-rules.json`, `IntegrityRules`, `WorldIntegrity`, `CheatWarningScreen`.
7. `scripts/jeu-docker/` and `.github/workflows/mod.yml`.

---

# Architecture (français)

Une carte du code, pour s'orienter avant de le lire. Compiler, tester et publier : [CONTRIBUTING.md](CONTRIBUTING.md) ; détails de chaque port : [DEVELOPPEMENT.md](DEVELOPPEMENT.md).

## Vue d'ensemble

Le mod est uniquement client. Il observe le jeu (progrès, quêtes, inventaire, commandes), en tire des événements et les envoie à l'API XPack ; il affiche des toasts et des écrans en jeu. Un seul code produit 19 jars : Fabric 1.20.1 à 26.x, Forge 1.7.10 à 1.20.1, NeoForge 1.21.1. Le schéma ci-dessus vaut pour les deux langues.

| Couche | Dossier | Contenu |
|---|---|---|
| Cœur | `common/` | Logique sans Minecraft, compilée pour Java 8 et testée avec JUnit : `XPackCore` (mondes, progrès, quêtes, file d'envoi), `ApiClient`, `Config`, `ModpackDetector`, `FtbQuests` / `BetterQuesting` / `QuestWatcher`, règles anti-triche (`IntegrityRules`, `WorldIntegrity`), chrono speedrun, `XPackEvents` (API publique pour les autres mods). |
| Code Minecraft partagé | `shared/commun` | `XPackClient` (ticks, commandes `/xpack`, progrès, stats, quêtes, anti-triche), écrans, toasts, sons, mixins, traductions (`lang/en_us.json`, `fr_fr.json`). Écrans et toasts ne dessinent que par la façade `Gfx` ; ce qui dépend de la version passe par `Versioned`, `Game`, `Widgets`. |
| Couches par version | `shared/<version>` | Seulement les fichiers qui changent pour une version de Minecraft (souvent `Gfx`, `Versioned`, un mixin). |
| Loaders | `fabric/`, `forge/`, `neoforge/` | Point d'entrée (`XPackFabric`, `XPackForgeClient`, `XPackNeoForge`) qui appelle `XPackClient.init(...)`, métadonnées (`fabric.mod.json`, `mods.toml`), listes de mixins et `build.gradle`. |
| Anciennes versions | `forge/1.12.2`, `forge/1.7.10`, `forge/legacy` | Trop loin du Minecraft moderne pour `shared/` : leur propre client (`Client1122`, `Client1710`), écrans et textes communs dans `forge/legacy`. Elles utilisent quand même `common/` et les traductions. |
| Règles partagées | `spec/` | `integrity-rules.json` : règles anti-triche lues aussi par le site et l'API XPack. |
| Tests en jeu | `scripts/jeu-docker/` | Un client Minecraft sans écran dans Docker, des mini-modpacks et une fausse API qui vérifie chaque envoi attendu. |
| CI | `.github/workflows/`, `scripts/ci/` | Le workflow « Mod » et le workflow « Publish » (CurseForge). |

## L'empilement des couches

`versions.json` est la liste unique des ports. Pour chacun, `couches` donne les couches de `shared/`, de la plus prioritaire à la moins prioritaire, et `partage` des dossiers de sources en plus. Exemple, Fabric 1.21.5 :

```json
"couches": ["1.21.5", "1.21.4", "1.21.1", "commun"], "partage": ["fabric/commun"]
```

`gradle/versions.gradle` (`xpackSources`) ajoute ces dossiers aux sources du jar. Un fichier d'une couche haute **remplace** celui du même chemin dans les couches basses : `shared/1.21.5/.../Versioned.java` l'emporte sur `shared/1.21.4/.../Versioned.java`, qui l'emporte sur `shared/commun/.../Versioned.java`. Les couches suivent le code, pas le calendrier : Fabric 1.21.6–1.21.8 empile `1.21.6 > 1.21.10 > 1.21.11 > commun`, et les jars 26.x partent de `1.21.11`.

`settings.gradle` lit le même fichier pour inclure les sous-projets Gradle. Les ports avec `"projet": null` (Forge 1.16.5, 1.12.2, 1.7.10, Fabric 26.x) sont des projets Gradle à part, avec leur propre wrapper.

## Où changer quoi

| Tu veux… | Regarde |
|---|---|
| Changer ce qui est envoyé, ou quand | `common/…/core/XPackCore.java`, `ApiClient.java` (et mettre à jour « Tes données » du README) |
| Reconnaître un nouveau lanceur ou mod de quêtes | `ModpackDetector.java`, `FtbQuests.java`, `BetterQuesting.java` |
| Changer un écran, un toast, un son | `shared/commun/…/client/`, puis `forge/legacy` pour 1.12.2 / 1.7.10 |
| Corriger une seule version de Minecraft | la couche `shared/<version>` correspondante, ou en créer une et l'ajouter dans `versions.json` |
| Ajouter un port | une entrée dans `versions.json`, un dossier `fabric/`, `forge/` ou `neoforge/<version>`, puis les étapes de [DEVELOPPEMENT.md](DEVELOPPEMENT.md) |
| Changer les règles anti-triche | `spec/integrity-rules.json`, `IntegrityRules.java`, `WorldIntegrity.java` |
| Ajouter un texte | `shared/commun/resources/assets/xpack/lang/` (toujours anglais **et** français) |

## CI : on ne construit que ce qui change

Le workflow « Mod » (`.github/workflows/mod.yml`) commence par un plan : `scripts/ci/plan.mjs` compare les fichiers modifiés avec `versions.json` et ne garde que les versions touchées. Un changement dans le dossier d'un port construit ce port ; dans une couche `shared/<version>`, tous les ports qui l'empilent ; dans `common/` ou `shared/commun`, tous les jars, avec le test en jeu sur une version par loader. Une PR qui ne touche que la documentation ne construit rien. Pour reconstruire exprès : « Run workflow », avec les versions et une raison.

## Dans quel ordre lire

1. [README.md](README.md) : ce que le mod fait pour les joueurs.
2. `common/` : `XPackCore`, `ApiClient`, `Config`, puis `ModpackDetector` et `FtbQuests`.
3. `shared/commun` : `XPackClient`, `Gfx`, `Versioned`, puis `XToast`, `XPackToasts` et les mixins (`PauseScreenMixin`, `GameRendererToastsMixin`).
4. `versions.json`, `gradle/versions.gradle`, puis une couche, par exemple `shared/1.21.6`.
5. Un point d'entrée : `fabric/commun/…/XPackFabric.java`.
6. Anti-triche : `spec/integrity-rules.json`, `IntegrityRules`, `WorldIntegrity`, `CheatWarningScreen`.
7. `scripts/jeu-docker/` et `.github/workflows/mod.yml`.
