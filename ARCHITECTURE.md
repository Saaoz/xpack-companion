<p align="center">
  <img src="shared/commun/resources/assets/xpack/icon.png" width="96" alt="XPack Companion">
</p>

<h1 align="center">XPack Companion — architecture</h1>

<p align="center">
  <img src="https://img.shields.io/badge/Fabric-1.20.1%20→%2026.x-66c0f4?style=flat-square&labelColor=1b2330" alt="Fabric 1.20.1 to 26.x">
  <img src="https://img.shields.io/badge/Forge-1.7.10%20→%201.20.1-66c0f4?style=flat-square&labelColor=1b2330" alt="Forge 1.7.10 to 1.20.1">
  <img src="https://img.shields.io/badge/NeoForge-1.21.1-66c0f4?style=flat-square&labelColor=1b2330" alt="NeoForge 1.21.1">
  <img src="https://img.shields.io/badge/jars-19-8fd3ff?style=flat-square&labelColor=1b2330" alt="19 jars">
  <img src="https://img.shields.io/badge/licence-MIT-8fd3ff?style=flat-square&labelColor=1b2330" alt="MIT licence">
</p>

<p align="center"><b>English</b> · <a href="#architecture-français">Français</a></p>

> [!TIP]
> A map of the code, to find your way before reading it. Build, test, release: [CONTRIBUTING.md](CONTRIBUTING.md). Per-port details: [DEVELOPPEMENT.md](DEVELOPPEMENT.md) (French).

## 🗺️ The big picture

The mod is client-only. It watches the game (advancements, quests, inventory, commands), turns what it sees into events and sends them to the XPack API. It shows toasts and screens in game.

```mermaid
%%{init: {"theme": "base", "themeVariables": {"fontFamily": "Segoe UI, sans-serif", "lineColor": "#66c0f4", "edgeLabelBackground": "#ddf2fd", "textColor": "#10151c"}}}%%
flowchart TB
    classDef loader fill:#222c3a,stroke:#66c0f4,color:#e6edf3
    classDef shared fill:#2a3546,stroke:#8fd3ff,color:#e6edf3
    classDef core fill:#66c0f4,stroke:#1b2330,color:#10151c,font-weight:bold
    classDef api fill:#141a23,stroke:#8fd3ff,color:#8fd3ff

    F["🧵 Fabric<br/>1.20.1 → 26.x"]:::loader
    FO["🔨 Forge<br/>1.16.5 → 1.20.1"]:::loader
    N["🦊 NeoForge<br/>1.21.1"]:::loader
    L["🕰️ Forge 1.12.2 · 1.7.10<br/>forge/legacy"]:::loader
    V["🧩 shared/&lt;version&gt;<br/>only what differs"]:::shared
    S["🎮 shared/commun<br/>XPackClient · screens · toasts · mixins"]:::shared
    C["⚙️ common/<br/>pure Java · no Minecraft"]:::core
    A[("☁️ XPack API")]:::api

    F & FO & N --> S
    V -. replaces .-> S
    S --> C
    L --> C
    C --> A
```

## 🧱 The layers

| | Layer | Folder | What lives there |
|:-:|---|---|---|
| ⚙️ | **Core** | `common/` | Pure Java 8, JUnit-tested: `XPackCore` (worlds, advancements, quests, send queue), `ApiClient`, `Config`, `ModpackDetector`, `FtbQuests` / `BetterQuesting`, anti-cheat rules, speedrun, `XPackEvents` (public API for other mods) |
| 🎮 | **Shared Minecraft code** | `shared/commun` | `XPackClient` runs everything in game; screens, toasts, sounds, mixins, translations. Drawing goes through `Gfx`, version-dependent calls through `Versioned`, `Game`, `Widgets` |
| 🧩 | **Version layers** | `shared/<version>` | Only the files that differ for one Minecraft version (often `Gfx`, `Versioned`, a mixin) |
| 🧵 | **Loaders** | `fabric/` `forge/` `neoforge/` | Entry point (`XPackFabric`, `XPackForgeClient`, `XPackNeoForge`) calling `XPackClient.init(...)`, metadata, mixin lists, `build.gradle` |
| 🕰️ | **Old versions** | `forge/1.12.2` `forge/1.7.10` `forge/legacy` | Too far from modern Minecraft for `shared/`: own client (`Client1122`, `Client1710`), screens in `forge/legacy`, still on `common/` |
| 📜 | **Shared rules** | `spec/` | `integrity-rules.json`: anti-cheat rules also read by the XPack site and API |
| 🐳 | **In-game tests** | `scripts/jeu-docker/` | Headless Minecraft in Docker, mini-modpacks, a fake API that checks every expected request |
| 🚦 | **CI** | `.github/workflows/` `scripts/ci/` | "Mod" builds only what changed, "Publish" ships to CurseForge |

> [!IMPORTANT]
> Anything that changes **what the mod sends** must also update *Your data* in the [README](README.md).

## 🥞 How version layers stack

`versions.json` is the single list of ports. For each one, `couches` lists the `shared/` layers from highest to lowest priority, and `partage` adds extra source folders. Fabric 1.21.5:

```json
"couches": ["1.21.5", "1.21.4", "1.21.1", "commun"], "partage": ["fabric/commun"]
```

`gradle/versions.gradle` (`xpackSources`) adds those folders to the jar's sources. A file in a higher layer **replaces** the file with the same path below it: `shared/1.21.5/.../Versioned.java` wins over `shared/1.21.4/.../Versioned.java`, which wins over `shared/commun/.../Versioned.java`. `settings.gradle` reads the same file to include the Gradle subprojects.

> [!NOTE]
> Layers follow the code, not the calendar: Fabric 1.21.6–1.21.8 stacks `1.21.6 > 1.21.10 > 1.21.11 > commun`, and the 26.x jars build on `1.21.11`. Ports with `"projet": null` (Forge 1.16.5, 1.12.2, 1.7.10, Fabric 26.x) are standalone Gradle projects with their own wrapper.

## 🧭 Where to change what

| You want to… | Look at |
|---|---|
| Change what is sent, or when | `common/…/core/XPackCore.java`, `ApiClient.java` |
| Recognise a new launcher or quest mod | `ModpackDetector.java`, `FtbQuests.java`, `BetterQuesting.java` |
| Change a screen, a toast, a sound | `shared/commun/…/client/`, then `forge/legacy` for 1.12.2 / 1.7.10 |
| Fix one Minecraft version only | its `shared/<version>` layer, or create one and list it in `versions.json` |
| Add a port | an entry in `versions.json`, a folder `fabric/`, `forge/` or `neoforge/<version>`, then [DEVELOPPEMENT.md](DEVELOPPEMENT.md) |
| Change the anti-cheat rules | `spec/integrity-rules.json`, `IntegrityRules.java`, `WorldIntegrity.java` |
| Add text | `shared/commun/resources/assets/xpack/lang/`, always English **and** French |

## 🚦 CI: only what changed is built

```mermaid
%%{init: {"theme": "base", "themeVariables": {"fontFamily": "Segoe UI, sans-serif", "lineColor": "#66c0f4", "edgeLabelBackground": "#ddf2fd", "textColor": "#10151c"}}}%%
flowchart LR
    classDef step fill:#222c3a,stroke:#66c0f4,color:#e6edf3
    classDef out fill:#66c0f4,stroke:#1b2330,color:#10151c

    P["📋 plan.mjs<br/>changed files × versions.json"]:::step
    P -->|"a port folder"| A1["that port"]:::out
    P -->|"a shared/&lt;version&gt; layer"| A2["every port stacking it"]:::out
    P -->|"common/ or shared/commun"| A3["all 19 jars<br/>+ in-game test, 1 per loader"]:::out
    P -->|"docs only"| A4["nothing"]:::step
```

The "Mod" workflow (`.github/workflows/mod.yml`) starts with this plan. To rebuild on purpose, use **Run workflow** with the versions and a reason.

## 📖 Reading order

1. [README.md](README.md): what the mod does for players.
2. `common/`: `XPackCore`, `ApiClient`, `Config`, then `ModpackDetector` and `FtbQuests`.
3. `shared/commun`: `XPackClient`, `Gfx`, `Versioned`, then `XToast`, `XPackToasts` and the mixins (`PauseScreenMixin`, `GameRendererToastsMixin`).
4. `versions.json`, `gradle/versions.gradle`, then one layer, for example `shared/1.21.6`.
5. One entry point: `fabric/commun/…/XPackFabric.java`.
6. Anti-cheat: `spec/integrity-rules.json`, `IntegrityRules`, `WorldIntegrity`, `CheatWarningScreen`.
7. `scripts/jeu-docker/` and `.github/workflows/mod.yml`.

<br>

---

# Architecture (français)

> [!TIP]
> Une carte du code, pour s'orienter avant de le lire. Compiler, tester, publier : [CONTRIBUTING.md](CONTRIBUTING.md). Détails de chaque port : [DEVELOPPEMENT.md](DEVELOPPEMENT.md).

## 🗺️ Vue d'ensemble

Le mod est uniquement client. Il observe le jeu (progrès, quêtes, inventaire, commandes), en tire des événements et les envoie à l'API XPack. Il affiche des toasts et des écrans en jeu.

```mermaid
%%{init: {"theme": "base", "themeVariables": {"fontFamily": "Segoe UI, sans-serif", "lineColor": "#66c0f4", "edgeLabelBackground": "#ddf2fd", "textColor": "#10151c"}}}%%
flowchart TB
    classDef loader fill:#222c3a,stroke:#66c0f4,color:#e6edf3
    classDef shared fill:#2a3546,stroke:#8fd3ff,color:#e6edf3
    classDef core fill:#66c0f4,stroke:#1b2330,color:#10151c,font-weight:bold
    classDef api fill:#141a23,stroke:#8fd3ff,color:#8fd3ff

    F["🧵 Fabric<br/>1.20.1 → 26.x"]:::loader
    FO["🔨 Forge<br/>1.16.5 → 1.20.1"]:::loader
    N["🦊 NeoForge<br/>1.21.1"]:::loader
    L["🕰️ Forge 1.12.2 · 1.7.10<br/>forge/legacy"]:::loader
    V["🧩 shared/&lt;version&gt;<br/>seulement ce qui change"]:::shared
    S["🎮 shared/commun<br/>XPackClient · écrans · toasts · mixins"]:::shared
    C["⚙️ common/<br/>Java pur · sans Minecraft"]:::core
    A[("☁️ API XPack")]:::api

    F & FO & N --> S
    V -. remplace .-> S
    S --> C
    L --> C
    C --> A
```

## 🧱 Les couches

| | Couche | Dossier | Contenu |
|:-:|---|---|---|
| ⚙️ | **Cœur** | `common/` | Java 8 pur, testé avec JUnit : `XPackCore` (mondes, progrès, quêtes, file d'envoi), `ApiClient`, `Config`, `ModpackDetector`, `FtbQuests` / `BetterQuesting`, règles anti-triche, speedrun, `XPackEvents` (API publique pour les autres mods) |
| 🎮 | **Code Minecraft partagé** | `shared/commun` | `XPackClient` fait tourner tout le mod en jeu ; écrans, toasts, sons, mixins, traductions. Le dessin passe par `Gfx`, ce qui dépend de la version par `Versioned`, `Game`, `Widgets` |
| 🧩 | **Couches par version** | `shared/<version>` | Seulement les fichiers qui changent pour une version de Minecraft (souvent `Gfx`, `Versioned`, un mixin) |
| 🧵 | **Loaders** | `fabric/` `forge/` `neoforge/` | Point d'entrée (`XPackFabric`, `XPackForgeClient`, `XPackNeoForge`) qui appelle `XPackClient.init(...)`, métadonnées, listes de mixins, `build.gradle` |
| 🕰️ | **Anciennes versions** | `forge/1.12.2` `forge/1.7.10` `forge/legacy` | Trop loin du Minecraft moderne pour `shared/` : leur propre client (`Client1122`, `Client1710`), écrans dans `forge/legacy`, toujours sur `common/` |
| 📜 | **Règles partagées** | `spec/` | `integrity-rules.json` : règles anti-triche lues aussi par le site et l'API XPack |
| 🐳 | **Tests en jeu** | `scripts/jeu-docker/` | Minecraft sans écran dans Docker, mini-modpacks, fausse API qui vérifie chaque envoi attendu |
| 🚦 | **CI** | `.github/workflows/` `scripts/ci/` | « Mod » ne construit que ce qui change, « Publish » publie sur CurseForge |

> [!IMPORTANT]
> Tout ce qui change **ce que le mod envoie** doit aussi mettre à jour « Tes données » dans le [README](README.md).

## 🥞 L'empilement des couches

`versions.json` est la liste unique des ports. Pour chacun, `couches` donne les couches de `shared/`, de la plus prioritaire à la moins prioritaire, et `partage` ajoute des dossiers de sources. Fabric 1.21.5 :

```json
"couches": ["1.21.5", "1.21.4", "1.21.1", "commun"], "partage": ["fabric/commun"]
```

`gradle/versions.gradle` (`xpackSources`) ajoute ces dossiers aux sources du jar. Un fichier d'une couche haute **remplace** celui du même chemin en dessous : `shared/1.21.5/.../Versioned.java` l'emporte sur `shared/1.21.4/.../Versioned.java`, qui l'emporte sur `shared/commun/.../Versioned.java`. `settings.gradle` lit le même fichier pour inclure les sous-projets Gradle.

> [!NOTE]
> Les couches suivent le code, pas le calendrier : Fabric 1.21.6–1.21.8 empile `1.21.6 > 1.21.10 > 1.21.11 > commun`, et les jars 26.x partent de `1.21.11`. Les ports avec `"projet": null` (Forge 1.16.5, 1.12.2, 1.7.10, Fabric 26.x) sont des projets Gradle à part, avec leur propre wrapper.

## 🧭 Où changer quoi

| Tu veux… | Regarde |
|---|---|
| Changer ce qui est envoyé, ou quand | `common/…/core/XPackCore.java`, `ApiClient.java` |
| Reconnaître un nouveau lanceur ou mod de quêtes | `ModpackDetector.java`, `FtbQuests.java`, `BetterQuesting.java` |
| Changer un écran, un toast, un son | `shared/commun/…/client/`, puis `forge/legacy` pour 1.12.2 / 1.7.10 |
| Corriger une seule version de Minecraft | sa couche `shared/<version>`, ou en créer une et l'ajouter dans `versions.json` |
| Ajouter un port | une entrée dans `versions.json`, un dossier `fabric/`, `forge/` ou `neoforge/<version>`, puis [DEVELOPPEMENT.md](DEVELOPPEMENT.md) |
| Changer les règles anti-triche | `spec/integrity-rules.json`, `IntegrityRules.java`, `WorldIntegrity.java` |
| Ajouter un texte | `shared/commun/resources/assets/xpack/lang/`, toujours anglais **et** français |

## 🚦 CI : on ne construit que ce qui change

```mermaid
%%{init: {"theme": "base", "themeVariables": {"fontFamily": "Segoe UI, sans-serif", "lineColor": "#66c0f4", "edgeLabelBackground": "#ddf2fd", "textColor": "#10151c"}}}%%
flowchart LR
    classDef step fill:#222c3a,stroke:#66c0f4,color:#e6edf3
    classDef out fill:#66c0f4,stroke:#1b2330,color:#10151c

    P["📋 plan.mjs<br/>fichiers modifiés × versions.json"]:::step
    P -->|"le dossier d'un port"| A1["ce port"]:::out
    P -->|"une couche shared/&lt;version&gt;"| A2["tous les ports qui l'empilent"]:::out
    P -->|"common/ ou shared/commun"| A3["les 19 jars<br/>+ test en jeu, 1 par loader"]:::out
    P -->|"doc seulement"| A4["rien"]:::step
```

Le workflow « Mod » (`.github/workflows/mod.yml`) commence par ce plan. Pour reconstruire exprès : **Run workflow**, avec les versions et une raison.

## 📖 Dans quel ordre lire

1. [README.md](README.md) : ce que le mod fait pour les joueurs.
2. `common/` : `XPackCore`, `ApiClient`, `Config`, puis `ModpackDetector` et `FtbQuests`.
3. `shared/commun` : `XPackClient`, `Gfx`, `Versioned`, puis `XToast`, `XPackToasts` et les mixins (`PauseScreenMixin`, `GameRendererToastsMixin`).
4. `versions.json`, `gradle/versions.gradle`, puis une couche, par exemple `shared/1.21.6`.
5. Un point d'entrée : `fabric/commun/…/XPackFabric.java`.
6. Anti-triche : `spec/integrity-rules.json`, `IntegrityRules`, `WorldIntegrity`, `CheatWarningScreen`.
7. `scripts/jeu-docker/` et `.github/workflows/mod.yml`.
