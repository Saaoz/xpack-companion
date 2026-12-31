# XPack Companion

Le mod compagnon de **[XPack](https://xpack.saaoz.fr)** : chaque progrès que tu obtiens dans un modpack devient un succès sur ton profil XPack, avec des points, une rareté, des paliers de complétion et des classements.

**Mod client uniquement.** Les serveurs n'ont pas besoin du mod, et aucun modpack n'a à le déclarer comme dépendance : un serveur sans le mod t'accepte normalement, et un modpack sans lui fonctionne comme avant.

> Le code source du mod est ouvert, sous licence MIT. Pour le compiler ou contribuer : [CONTRIBUTING.md](CONTRIBUTING.md) ; pour comprendre comment il est organisé : [ARCHITECTURE.md](ARCHITECTURE.md). Le site et l’API XPack restent privés.

## Ce que fait le mod

- **Tes progrès deviennent des succès.** Le mod lit l'arbre des progrès de ton modpack, avec les titres et descriptions que le jeu affiche (Minecraft et mods), dans ta langue. Tu les retrouves en arbre sur le site, onglet par mod, avec les vraies icônes du jeu.
- **Des toasts en jeu** pour chaque succès (points, rareté, part des joueurs qui l'ont) et pour les paliers de complétion à 25, 50, 75 et 100 %. Tu choisis le coin de l'écran et le délai, et un bouton « Essai » montre le rendu.
- **Un son qui fait plaisir.** Le son « Gourmand » (le ping de l'orbe d'expérience) devient plus riche quand le succès est rare, et monte d'un cran si tu en enchaînes plusieurs. Carillon, cloche et fanfare restent disponibles, ou coupe le son. Volume réglable.
- **Les quêtes dans une jauge à part.** Les quêtes FTB Quests (ATM10…) et BetterQuesting (RLCraft, GT: New Horizons) comptent dans une jauge « Avancement », séparée des points de succès.
- **La difficulté compte.** Chaque succès garde le badge de difficulté de ton monde (Paisible à Hardcore), avec un multiplicateur de points. Le mod te prévient quand tu la baisses.
- **Jouer en équipe.** Invite des coéquipiers depuis le jeu (`/xpack team`) : leurs succès portent le badge « Équipe » et ont leur propre classement. `/xpack check` montre qui a XPack dans la partie.
- **Fair-play sans punition.** Une commande de triche, le mode triche de JEI, REI ou EMI, ou le mode édition de FTB Quests demandent d'abord une confirmation. Un monde où tu triches arrête simplement de compter. Les mondes en créatif ou déclarés « mondes de test » ne sont jamais suivis, et personne n'est banni.
- **Un support intégré.** Depuis le jeu, tu vois ce qui part, tu ajoutes un message, et la demande arrive à l'équipe.

## Télécharger

| Loader | Minecraft | Fichier |
|---|---|---|
| Fabric (et Quilt) | 1.21 et 1.21.1 | `xpack-companion-fabric-1.21.1-<version>.jar` |
| Fabric (et Quilt) | 1.20 et 1.20.1 | `xpack-companion-fabric-1.20.1-<version>.jar` |
| Fabric (et Quilt) | 1.19.2 | `xpack-companion-fabric-1.19.2-<version>.jar` |
| Fabric (et Quilt) | 1.20.4 | `xpack-companion-fabric-1.20.4-<version>.jar` |
| Fabric (et Quilt) | 1.18.2 | `xpack-companion-fabric-1.18.2-<version>.jar` |
| Fabric (et Quilt) | 1.21.11 | `xpack-companion-fabric-1.21.11-<version>.jar` |
| Fabric (et Quilt) | 1.21.9 à 1.21.10 (un seul jar) | `xpack-companion-fabric-1.21.10-<version>.jar` |
| Fabric (et Quilt) | 1.21.4 | `xpack-companion-fabric-1.21.4-<version>.jar` |
| Fabric (et Quilt) | 1.21.5 | `xpack-companion-fabric-1.21.5-<version>.jar` |
| Fabric (et Quilt) | 1.21.2 à 1.21.3 (un seul jar) | `xpack-companion-fabric-1.21.3-<version>.jar` |
| Fabric (et Quilt) | 1.21.6 à 1.21.8 (un seul jar) | `xpack-companion-fabric-1.21.8-<version>.jar` |
| Fabric | 26.1, 26.1.1 et 26.1.2 | `xpack-companion-fabric-26.1.2-<version>.jar` (un seul jar pour les trois ; Java 25) |
| Fabric | 26.2 | `xpack-companion-fabric-26.2-<version>.jar` (Java 25) |
| Fabric | 26.3 | `xpack-companion-fabric-26.3-<version>.jar` (Java 25) |
| NeoForge | 1.21 et 1.21.1 | `xpack-companion-neoforge-1.21.1-<version>.jar` |
| NeoForge | 1.21.11 | `xpack-companion-neoforge-1.21.11-<version>.jar` |
| NeoForge | 1.21.9 à 1.21.10 (un seul jar) | `xpack-companion-neoforge-1.21.10-<version>.jar` |
| NeoForge | 1.21.6 à 1.21.8 (un seul jar) | `xpack-companion-neoforge-1.21.8-<version>.jar` |
| NeoForge | 1.21.4 | `xpack-companion-neoforge-1.21.4-<version>.jar` |
| Forge | 1.21.1 | `xpack-companion-forge-1.21.1-<version>.jar` (NeoForge 1.21.1 a son propre jar) |
| Forge et NeoForge | 1.20.1 | `xpack-companion-forge-1.20.1-<version>.jar` (un seul jar pour les deux loaders) |
| Forge | 1.19.2 | `xpack-companion-forge-1.19.2-<version>.jar` |
| Forge | 1.18.1 et 1.18.2 | `xpack-companion-forge-1.18.2-<version>.jar` (un seul jar pour les deux) |
| Forge | 1.16.5 | `xpack-companion-forge-1.16.5-<version>.jar` |
| Forge | 1.12.2 (RLCraft…) | `xpack-companion-forge-1.12.2-<version>.jar` |
| Forge | 1.7.10 (GT: New Horizons…) | `xpack-companion-forge-1.7.10-<version>.jar` |

Les fichiers sont dans **[Releases](https://github.com/Saaoz/xpack-companion/releases)**. Fabric n'a pas besoin de Fabric API.

Le plus simple : la page **[xpack.saaoz.fr/mod](https://xpack.saaoz.fr/mod)** choisit le bon fichier selon ton loader et ta version de Minecraft, et donne la marche à suivre pour ton lanceur (CurseForge, Modrinth App, Prism, ATLauncher, lanceur officiel).

## Installer

1. Télécharge le jar qui correspond à ton modpack.
2. Copie-le dans le dossier `mods` de l'instance de ton modpack.
3. Lance le jeu. Au premier lancement, un écran de consentement s'affiche : **rien n'est envoyé tant que tu ne l'as pas accepté.**
4. Ouvre le menu pause → ⚙ → « Lier mon compte XPack » (ou tape `/xpack settings`) : le mod affiche un code.
5. Saisis ce code sur [xpack.saaoz.fr/link](https://xpack.saaoz.fr/link). Tes succès arrivent ensuite sur ton profil.

**Crée un nouveau monde** pour collectionner tes succès : en solo, un monde commencé sans le mod ne compte pas (sur un serveur, il compte toujours).

> Dans l'app CurseForge, le bouton « Ajouter à un modpack » ne propose que les profils où « Autoriser la gestion du contenu de ce profil » est activé dans les options du profil. L'app ne vérifie pas le loader : choisis un profil du même loader et de la même version que le fichier. Une fois XPack ajouté, repasse le profil en non modifiable (mêmes options, décoche la même case) : l’option de mise à jour du modpack revient. Mettre à jour ton modpack n’enlève pas XPack.

## Commandes

Elles sont traitées par le mod et jamais envoyées au serveur. Elles se complètent avec Tab pendant la saisie.

| Commande | Rôle |
|---|---|
| `/xpack` | Aide |
| `/xpack settings` | Réglages du mod : envoi, toasts, badge, son, volume, liaison du compte, monde de test, support |
| `/xpack team` | Équipe XPack : inviter, accepter, quitter |
| `/xpack check` | Qui a XPack dans la partie |
| `/xpack support` | Contacter le support |
| `/xpack diagnostic` | Copie, anonymisés, les fichiers qui décrivent ton modpack, pour aider le support |

## Tes données

Rien n'est envoyé à XPack avant que tu acceptes l'écran de consentement. Si tu refuses, rien n'est envoyé. Si tu demandes un code de liaison sans avoir accepté, l'écran de consentement s'affiche d'abord. Seule chose qui part avant, et qui ne quitte pas ton PC : au démarrage, une requête sans aucune donnée vers `http://localhost:8787` (le serveur de développement XPack, qui n'existe que si tu le lances toi-même) pour savoir s'il faut te le proposer dans les réglages.

Après ton accord :

- demander un code de liaison envoie ton UUID Minecraft et ton pseudo à l'API XPack (`api.xpack.saaoz.fr`) ;
- en multijoueur (serveur, ou monde ouvert au réseau local avec d'autres joueurs), une fois par minute et quand tu tapes `/xpack check`, des empreintes (SHA-256) des UUID des autres joueurs et du tien, pour savoir qui a XPack, jamais les UUID ni les pseudos. Cela part aussi avant la liaison de ton compte.

Une fois ton compte lié, le mod envoie en plus à l'API XPack :

- ton UUID Minecraft, à chaque ouverture de session avec l'API (quand tu rejoins un monde suivi, et après un changement de réglage) ;
- le nom, la version et la plateforme du modpack, un identifiant de monde, si le monde est solo ou multijoueur et sa date de création. L'identité du modpack est lue dans une liste blanche de champs des fichiers du lanceur (nom, version, identifiants du projet et du fichier dans `modrinth.index.json`, `minecraftinstance.json`, `manifest.json`, `instance.cfg` de Prism et `instance.json` d'ATLauncher ou de la FTB App ; la liste exacte est la constante `ModpackDetector.WHITELIST`) ; avec l'app CurseForge, c'est le nom du modpack installé qui est envoyé, pas celui que tu as donné à ton instance ; le serveur peut répondre si le modpack est reconnu, le mod l'affiche dans le badge de la pause, sans rien envoyer de plus ;
- tes progrès, tes statistiques et ton temps de jeu ;
- la liste des progrès du modpack (titres et descriptions du jeu), y compris les titres et descriptions du livre de quêtes (FTB Quests, BetterQuesting) et un marqueur indiquant quels succès sont des quêtes, et les icônes des objets de ces succès et quêtes que le site n'a pas pu lire lui-même, dessinées par le jeu, seulement quand le site les demande (un modérateur vérifie chaque image avant qu'elle soit visible) ;
- la difficulté du monde et si d'autres joueurs sont connectés (oui ou non seulement) ;
- si tu coupes l'envoi en pleine partie (le monde n'est alors plus comptabilisé, définitivement : le mod te demande de confirmer) puis le réactives : le début et la fin de la coupure, et le temps de jeu à ces deux moments ; les progrès et statistiques de la coupure partent marqués « pendant la coupure » (ils ne comptent pas), et les objets de valeur apparus dans ton inventaire pendant la coupure (objet et quantité, comparés à la reprise ; l'inventaire du début reste sur ton PC) ;
- des informations techniques : version de Minecraft, loader, version du mod, nombre de mods et empreinte de leur liste, empreintes SHA-1 des jars du dossier `mods` (les mêmes que Modrinth et CurseForge publient pour chaque fichier, jamais les noms de fichiers ni les chemins ; elles servent seulement à reconnaître le modpack et ne sont pas gardées), horloge du temps de jeu (âge du monde ou temps joué), mods d'aide au minage chargés (minage par veine, marteaux, machines) ;
- des signaux d'intégrité contre la triche : mode de jeu, triche autorisée, invulnérabilité hors créatif, nom d'une commande de triche confirmée (le mot de la commande seulement, par exemple `/give`, jamais ses arguments), identifiants des mods de triche d'une liste publique (x-ray et autres) qui sont chargés, provenance des objets de valeur reçus, packs de ressources ajoutés, compteurs de minage ;
- seulement pour les runs classées (désactivées par défaut, à activer dans les réglages) : la catégorie, le départ, chaque étape (le progrès atteint) et la fin de la run, avec le temps en jeu (IGT) et le temps réel (RTA). Rien n'est envoyé pour le chrono libre.

Si tu ouvres l'écran du speedrun, le mod lit aussi, sans rien envoyer sur toi (ni jeton), les catégories de speedrun publiques de ton modpack sur l'API XPack.

Le mod ne lit jamais le chat ni le journal du jeu. Pour expliquer d'où vient un objet, il lit aussi, **sur ton PC seulement**, les fichiers de progression des quêtes de ton monde (FTB Quests) et les fichiers de récompenses de quêtes du modpack ; seul le fait qu'un objet vient d'une quête est envoyé, pas ces fichiers. Pour reconnaître ton modpack, il lit **sur ton PC seulement** les fichiers que ton lanceur garde pour le décrire (par exemple `modrinth.index.json`, `minecraftinstance.json`, `manifest.json`, `instance.json` de la FTB App, et la base de données de la Modrinth App, jusqu'à 64 Mo). Rien de ces fichiers n'est envoyé, hormis l'identifiant du modpack (nom, version, plateforme et identifiants de projet). La liste complète des mods n'est envoyée que si tu contactes le support depuis le mod. Ton jeton de liaison et ta réponse à l'écran de consentement sont rangés dans le dossier de ton compte système (`%APPDATA%\XPack\` sous Windows), jamais dans l'instance, pour ne pas partir avec un export de modpack : un `config/xpack.json` fourni par un modpack ne peut ni accepter le consentement à ta place ni changer le serveur. L'état multijoueur (identifiant de monde, événements en attente) est rangé au même endroit, dans un sous-dossier `servers`, pour la même raison. Ta réponse garde la version de l'écran que tu as vu : quand la liste de ce qui est envoyé s'allonge, l'écran revient une fois, et d'ici ta réponse le suivi continue sans ce qui a été ajouté (aujourd'hui : les empreintes des jars).

Tu peux délier le mod, exporter tes données ou supprimer ton compte à tout moment depuis le site.

## Créateurs de modpacks

Tu peux inclure le mod dans ton pack : la page [/mod](https://xpack.saaoz.fr/mod#creators) donne un texte prêt à copier pour Modrinth et CurseForge. Le mod reste facultatif pour tes joueurs.

## Pour les développeurs de mods

Ton mod peut réagir à ce que XPack affiche déjà au joueur (succès débloqué, palier de 25, 50 ou 75 %, modpack terminé, monde suivi ou non) grâce à une API d'événements **locale** : rien ne quitte le PC et aucune donnée n'est envoyée au serveur de plus. Les événements ne contiennent ni identifiant du joueur, ni jeton, ni identifiant de monde, ni liste de mods.

```java
// Dépendance facultative : vérifie d'abord que le mod « xpack » est chargé
// (Fabric : FabricLoader.getInstance().isModLoaded("xpack") ; NeoForge/Forge : ModList.get().isLoaded("xpack")).
if (xpackLoaded) {
    XPackEvents.register(new XPackEvents.Listener() {
        @Override
        public void onAchievementUnlocked(XPackEvents.AchievementUnlocked e) {
            System.out.println(e.name + " (" + e.points + " pts, " + e.rarity + ")");
        }
    });
}
```

- Le joueur doit activer l'option `eventsApi` (`true`) dans `config/xpack.json` : elle est **désactivée par défaut**, et sans elle aucun écouteur n'est appelé.
- Déclare XPack Companion en `compileOnly` seulement, jamais en dépendance obligatoire (le mod est facultatif pour les joueurs). Les écouteurs sont appelés sur le thread du jeu.
- Détails et garanties de stabilité : [DEVELOPPEMENT.md](DEVELOPPEMENT.md).

## Code source et contributions

Le code du mod est ici, sous [licence MIT](LICENSE) : tu peux le lire, vérifier exactement ce qu’il envoie, le compiler toi-même et proposer des améliorations. Le guide est dans [CONTRIBUTING.md](CONTRIBUTING.md), la carte du code dans [ARCHITECTURE.md](ARCHITECTURE.md) et la documentation technique dans [DEVELOPPEMENT.md](DEVELOPPEMENT.md). Une faille de sécurité ? Lis [SECURITY.md](SECURITY.md) avant de publier quoi que ce soit.

## Un problème ?

Écris au support depuis [xpack.saaoz.fr](https://xpack.saaoz.fr), ou directement depuis le jeu avec `/xpack support`.

---

# English

**XPack Companion** links your Minecraft modpacks to [XPack](https://xpack.saaoz.fr): every advancement you earn becomes an achievement on your XPack profile, with points, rarity, completion tiers and rankings. It is **client-side only**: servers don't need it and no modpack has to declare it.

> The mod is open source under the MIT license. To build it or contribute: [CONTRIBUTING.md](CONTRIBUTING.md); to see how the code is organised: [ARCHITECTURE.md](ARCHITECTURE.md). The XPack website and API remain closed source.

**Features**
- Your modpack's advancements become achievements, with the texts the game shows, in your language, and the real item icons on the site.
- In-game toasts for achievements and completion tiers (25 / 50 / 75 / 100 %), with a choice of screen corner and delay.
- A satisfying "Treat" sound, richer for rarer achievements and higher when you chain them. Other sounds or silence in the settings.
- FTB Quests and BetterQuesting quests count in a separate "Progress" gauge.
- Difficulty badge (Peaceful to Hardcore) with point multipliers, and a "Team" badge when you play with teammates (`/xpack team`).
- Fair play without punishment: cheat commands and the cheat modes of JEI, REI, EMI or FTB Quests ask for confirmation first, and a world where you cheat simply stops counting. Nobody is banned.

**Supported versions:** Fabric (and Quilt) 1.21 and 1.21.1, Fabric (and Quilt) 1.20 and 1.20.1, Fabric (and Quilt) 1.19.2, Fabric (and Quilt) 1.20.4, Fabric (and Quilt) 1.18.2, Fabric (and Quilt) 1.21.11, Fabric (and Quilt) 1.21.9 and 1.21.10 (one jar), Fabric (and Quilt) 1.21.4, Fabric (and Quilt) 1.21.5, Fabric (and Quilt) 1.21.2 and 1.21.3 (one jar), Fabric (and Quilt) 1.21.6 to 1.21.8 (one jar), Fabric 26.1 to 26.1.2 (one jar), 26.2 and 26.3 (one jar each, Java 25), NeoForge 1.21 and 1.21.1 (the same 1.21.1 jar runs on both), Forge 1.21.1 (NeoForge 1.21.1 has its own jar), NeoForge 1.21.11, NeoForge 1.21.9 and 1.21.10 (one jar), NeoForge 1.21.6 to 1.21.8 (one jar), NeoForge 1.21.4, Forge 1.20.1 (the same jar also loads on NeoForge 1.20.1), Forge 1.19.2, Forge 1.18.2 (the same jar also loads on 1.18.1), Forge 1.16.5, Forge 1.12.2, Forge 1.7.10. Download from [Releases](https://github.com/Saaoz/xpack-companion/releases) or let [xpack.saaoz.fr/mod](https://xpack.saaoz.fr/mod) pick the right file.

**Install:** drop the jar into your instance's `mods` folder, accept the consent screen at first launch, open the pause menu → ⚙ → “Link my XPack account” (or `/xpack settings`), and enter the code on [xpack.saaoz.fr/link](https://xpack.saaoz.fr/link). Create a new world to collect achievements: in singleplayer, a world started without the mod doesn't count.

**Your data:** nothing is sent to XPack before you accept the consent screen, and nothing if you decline (asking for a link code without having accepted shows the consent screen first). The only thing before that stays on your PC: at startup, a request without any data to `http://localhost:8787` (the XPack development server, which only exists if you run it yourself). After you accept, asking for a link code sends your Minecraft UUID and name to `api.xpack.saaoz.fr`. In multiplayer (a server, or a LAN world with other players) the mod sends, every minute and on `/xpack check`, SHA-256 fingerprints of the players' UUIDs (never the UUIDs or names) to know who has XPack, also before you link. Once linked, it also sends your Minecraft UUID at each session opening, your progress, statistics and play time, the modpack's identity and advancement list, technical details (versions, loader, number and fingerprint of mods, SHA-1 fingerprints of the jar files in the `mods` folder, the same ones Modrinth and CurseForge publish, never file names or paths, used only to recognise the modpack and not kept, play-time clock, mining helper mods), the start and end of a break if you turn sending off mid-game and back on (the world then no longer counts, for good: the mod asks you to confirm first), with the play time at both ends (progress and statistics from the break are sent marked "during the break" and do not count, and so are the valuable items that appeared in your inventory during the break, item and quantity, compared when you turn it back on; the inventory at the start stays on your PC), and integrity signals (game mode, cheats allowed, only the name of a confirmed cheat command such as `/give` and never its arguments, loaded cheat mods from a public list, item sources, resource pack names, mining counters). Ranked speedruns only, off by default: category, start, each step and end, with in-game (IGT) and real (RTA) times. Opening the speedrun screen reads the public speedrun categories of your modpack (nothing about you is sent). Chat and game logs are never read. To explain where an item comes from, the mod also reads, on your PC only, your world's quest progress files (FTB Quests) and the modpack's quest reward files; only the fact that an item came from a quest is sent, not those files. The modpack's quest book titles and descriptions, a quest mark on achievements, the icons of achievement and quest items the website asks for (drawn by the game, checked by a moderator before they are shown), whether the world is singleplayer or multiplayer and its creation date are sent once linked. To recognise your modpack the mod reads, on your PC only, the files your launcher keeps to describe it (for example `modrinth.index.json`, `minecraftinstance.json`, `manifest.json`, the FTB App's `instance.json`, the Modrinth App database up to 64 MB); only the modpack identifier (name, version, platform, project IDs) is sent, read from a fixed whitelist of fields (see `ModpackDetector.WHITELIST`; with the CurseForge app, the installed modpack's name, not your instance's name); the server may answer whether it recognised the pack, shown in the pause badge. Your token and your consent answer are stored outside the instance (in your user account folder), so a modpack's `config/xpack.json` can neither accept consent for you nor change the server; the multiplayer state (world id, pending events) is stored alongside them, in a `servers` subfolder. Your answer keeps the version of the screen you saw: when the list of what is sent grows, the screen comes back once, and until you answer tracking goes on without what was added (currently: the jar fingerprints). You can unlink, export your data or delete your account at any time on the website.

**For mod developers:** your mod can react to what XPack already shows the player (achievement unlocked, 25 / 50 / 75 % tiers, modpack completed, world tracked or not) through a **local** events API. Nothing leaves the PC and no extra data is sent to the server. Events carry no player ID, token, world ID or mod list.

```java
// Optional dependency: first check that the "xpack" mod is loaded
// (Fabric: FabricLoader.getInstance().isModLoaded("xpack"); NeoForge/Forge: ModList.get().isLoaded("xpack")).
if (xpackLoaded) {
    XPackEvents.register(new XPackEvents.Listener() {
        @Override
        public void onAchievementUnlocked(XPackEvents.AchievementUnlocked e) {
            System.out.println(e.name + " (" + e.points + " pts, " + e.rarity + ")");
        }
    });
}
```

The player must enable `eventsApi` (`true`) in `config/xpack.json`: it is **off by default**, and nothing is called without it. Depend on XPack Companion as `compileOnly` only, never as a required dependency. Listeners run on the game thread. See [DEVELOPPEMENT.md](DEVELOPPEMENT.md) for details and stability guarantees.

**Source code:** the mod is open source under the [MIT license](LICENSE). You can read exactly what it sends, build it yourself and contribute: see [CONTRIBUTING.md](CONTRIBUTING.md), and [ARCHITECTURE.md](ARCHITECTURE.md) for a map of the code. Security issue? See [SECURITY.md](SECURITY.md). The XPack website and API remain closed source.

---

Licence : [MIT](LICENSE)
