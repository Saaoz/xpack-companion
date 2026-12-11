package net.xpack.companion.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Scénario de bout en bout exécuté dans le vrai client, uniquement avec {@code -Dxpack.smoke=true}
 * (tâche Gradle {@code runSmoke}). Il rejoue ce que ferait un joueur :
 * commande de triche → alerte → confirmation → progrès accordés → envoi au serveur, puis quitte le jeu.
 * Chaque étape écrit une ligne « [SMOKE] » dans le journal, vérifiée par le script de test.
 * Aussi sur un jar de release, avec {@code -Dxpack.smoke.ci=true} et l'API locale (voir {@link #release}, #51), sans
 * jamais accepter le consentement.
 */
final class SmokeTest {
    /**
     * Actif seulement avec {@code -Dxpack.smoke=true} <b>et</b> quand le code tourne depuis un dossier de classes (espace de
     * travail Gradle : {@code runSmoke}), jamais depuis un jar. Un jar de release (donc un profil de lanceur qui passerait
     * l'argument JVM) ne peut ainsi pas activer ce mode, le seul qui accepte le consentement tout seul.
     */
    static final boolean ENABLED = Boolean.getBoolean("xpack.smoke") && runsFromClassesDirectory();
    /**
     * Test de CI sans API ni compte ({@code -Dxpack.smoke.ci=true}, voir .github/workflows/runtime-test.yml) :
     * une fois dans le monde local, le mod accorde un progrès via le serveur intégré et écrit {@link #CI_OK}
     * quand le client le voit passer par le mixin. Sans cette ligne, le workflow échoue.
     * Pas de garde « dossier de classes » ici, contrairement à {@link #ENABLED} : le workflow installe le jar
     * construit et le lance avec cet argument. Ce mode n'accepte aucun consentement et accorde
     * {@link #CI_ADVANCEMENT} dans le monde local ; avec l'API locale, il joue aussi le scénario complet ({@link #release}).
     */
    static final boolean CI = Boolean.getBoolean("xpack.smoke.ci");
    static final String CI_OK = "XPACK SMOKE OK";
    private static final String CI_ADVANCEMENT = "minecraft:story/root";
    private static final Logger LOG = LogManager.getLogger(SmokeTest.class);

    /**
     * Propriété lue par la copie de MC-Runtime-Test modifiée par {@code scripts/jeu-docker} (son {@code tickHook} renvoie
     * {@code false} tant qu'elle vaut {@code true}) : sans elle, MC-Runtime-Test quitte le jeu 100 ticks après l'arrivée
     * dans le monde, avant la fin du scénario. Sans effet ailleurs.
     */
    private static final String MCRT_HOLD = "xpack.mcrt.hold";

    /**
     * Scénario complet sur un jar de release (#51, tests dans Docker, décision du propriétaire du 11/12/2026) :
     * {@link #CI} <b>et</b> API réglée sur le serveur local ({@code Config.LOCAL_API}), donc rien ne peut atteindre l'API
     * en ligne ni les classements. Contrairement à {@link #ENABLED}, ce mode n'accepte <b>jamais</b> le consentement : en
     * CI l'écran est refusé ({@code MinecraftUi.askConsent}) ; un test qui a besoin de l'envoi range la réponse dans le
     * dossier XPack du PC de test, comme un joueur qui a déjà dit oui. Décidé au premier tick (la config est chargée).
     */
    private static boolean release;
    private static boolean decided;

    private static int ciWait = 20;
    private static boolean ciGranted;

    private enum Step { WAIT_WORLD, SEND_CHEAT, EXPECT_WARNING, GRANT, QUESTS_WAIT, WAIT_UPLOAD, PAUSE, QUESTS_SEEN, AUDIT, QUIT, DONE }

    private static Step step = Step.WAIT_WORLD;
    private static int wait;
    private static boolean consentSeen;
    private static boolean warningSeen;
    /** Écran du mod en cours d'audit (0 à 3) ; {@link #auditShown} : il est ouvert, sa capture reste à prendre. */
    private static int auditIndex;
    private static boolean auditShown;
    private static final String[] AUDIT_SCREENS = {"settings", "support", "team", "speedrun"};
    /** Ticks passés dans l'étape courante : au-delà de {@link #STEP_DEADLINE}, le scénario est gelé. */
    private static int stepTicks;
    private static final int STEP_DEADLINE = 20 * 120; // 2 minutes par étape
    /** Attente maximale de l'écran d'alerte après la commande de triche. */
    private static final int WARNING_DEADLINE = 20 * 5;
    /** Attente avant de conclure que l'API XPack n'est pas là et de continuer hors ligne. */
    private static final int OFFLINE_GRACE = 20 * 20;
    /** Attente avant de conclure qu'aucune partie ne se chargera (laisse le temps au jeu de démarrer). */
    private static final int NO_WORLD_GRACE = 20 * 60;
    /**
     * Mini-modpack de test (#50) : {@code scripts/jeu-docker} lance le jeu avec le petit livre FTB Quests de test et cet argument.
     * Lu seulement en mode {@link #release} (jar de release gardé, API locale) : le serveur intégré donne alors les objets de
     * deux quêtes (terre, pierre taillée), jamais la troisième, puis attend la sauvegarde de l'écran pause (FTB Quests écrit alors la progression).
     * Aucun consentement n'est accepté, aucune triche n'est envoyée par le client : ce sont des commandes du serveur intégré.
     */
    private static final boolean QUESTS = Boolean.getBoolean("xpack.smoke.quests");
    private static final String QUEST_DIRT = "ftbquests:quest/1A2B3C4D5E6F0011";
    private static final String QUEST_COBBLE = "ftbquests:quest/1A2B3C4D5E6F0012";

    private SmokeTest() {}

    private static boolean runsFromClassesDirectory() {
        try {
            java.net.URL here = SmokeTest.class.getResource("SmokeTest.class");
            return here != null && "file".equals(here.getProtocol());
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** Scénario complet en cours : espace de travail Gradle ({@link #ENABLED}) ou jar de release gardé ({@link #release}). */
    static boolean active() {
        return ENABLED || release;
    }

    static void log(String message) {
        if (active()) LOG.info("[SMOKE] {}", message);
    }

    private static boolean held;

    private static void decide(boolean inWorld) {
        if (!decided && XPackClient.core() != null) {
            decided = true;
            release = CI && !ENABLED && XPackClient.core().config().usesLocalServer();
            if (release) log("scénario complet (jar de release, API locale)");
        }
        // Dans le monde seulement : MC-Runtime-Test retenu plus tôt ne créerait jamais la partie.
        if (release && inWorld && !held && step != Step.DONE) {
            held = true;
            System.setProperty(MCRT_HOLD, "true");
        }
    }

    /** Trace écrite aussi en CI : le workflow relit les lignes « xpack » du journal quand il échoue. */
    static void ciLog(String message) {
        if (ENABLED || CI) LOG.info("[SMOKE] {}", message);
    }

    private static void shot(Minecraft mc, String name) {
        Game.screenshot(mc, name, msg -> log("screenshot " + name));
    }

    /** Appelé pour chaque liste de progrès terminés reçue du serveur (CI uniquement). */
    static void onAdvancements(java.util.List<String> doneIds) {
        if (CI && doneIds.contains(CI_ADVANCEMENT)) LOG.info("{}: advancement {} detected", CI_OK, CI_ADVANCEMENT);
    }

    /**
     * Ouvre un écran du mod et vérifie que chacune de ses options est utilisable : libellé traduit
     * (une clé non traduite s'affiche telle quelle), taille non nulle, position dans l'écran, et,
     * pour les boutons à valeurs, que les presser ne lève rien. Les boutons simples ne sont pas
     * pressés : certains délient le compte ou ouvrent le navigateur.
     * Chaque problème est écrit « FAIL », ce que le script de test relit.
     */
    private static void auditScreen(Minecraft mc, String name, Screen screen) {
        try {
            Screens.set(mc, screen);
        } catch (RuntimeException | LinkageError e) {
            log("FAIL écran " + name + " : ouverture impossible (" + e + ")");
            return;
        }
        // Deux options qui se chevauchent : l'une cache l'autre et un clic peut tomber sur la mauvaise (réglages en
        // 854x480 : « Contacter le support » sous « Terminé », vu par la galerie des tests auto, #52).
        java.util.List<AbstractWidget> shown = new java.util.ArrayList<>();
        for (GuiEventListener child : screen.children()) {
            if (child instanceof AbstractWidget && Screens.isVisible((AbstractWidget) child)) shown.add((AbstractWidget) child);
        }
        for (int i = 0; i < shown.size(); i++) {
            for (int j = i + 1; j < shown.size(); j++) {
                AbstractWidget a = shown.get(i), b = shown.get(j);
                if (Widgets.x(a) < Widgets.x(b) + b.getWidth() && Widgets.x(b) < Widgets.x(a) + a.getWidth()
                        && Widgets.y(a) < Widgets.y(b) + b.getHeight() && Widgets.y(b) < Widgets.y(a) + a.getHeight()) {
                    log("FAIL écran " + name + " : « " + a.getMessage().getString() + " » et « " + b.getMessage().getString()
                            + " » se chevauchent (écran " + screen.width + "x" + screen.height + ")");
                }
            }
        }
        int widgets = 0;
        for (GuiEventListener child : screen.children()) {
            if (!(child instanceof AbstractWidget) || !Screens.isVisible((AbstractWidget) child)) continue;
            AbstractWidget w = (AbstractWidget) child;
            widgets++;
            String label = w.getMessage().getString();
            if (label.startsWith("xpack.")) {
                log("FAIL écran " + name + " : libellé non traduit « " + label + " »");
            }
            if (w.getWidth() <= 0 || w.getHeight() <= 0) {
                log("FAIL écran " + name + " : option « " + label + " » de taille nulle");
            }
            if (Widgets.x(w) < 0 || Widgets.y(w) < 0
                    || Widgets.x(w) + w.getWidth() > screen.width || Widgets.y(w) + w.getHeight() > screen.height) {
                log("FAIL écran " + name + " : option « " + label + " » hors de l'écran");
            }
            if (Widgets.isCycle(w) && w.active) {
                try {
                    Widgets.pressCycle(w);
                } catch (RuntimeException | LinkageError e) {
                    log("FAIL écran " + name + " : l'option « " + label + " » lève " + e);
                }
            }
        }
        log("audit " + name + " : " + widgets + " option(s) visibles");
        if (widgets == 0) log("FAIL écran " + name + " : aucune option affichée");
    }

    private static void ciTick(Minecraft mc, boolean inWorld) {
        if (ciGranted || !inWorld || mc.getSingleplayerServer() == null) return;
        if (ciWait-- > 0) return; // laisse le client finir de rejoindre le monde
        ciGranted = true;
        net.minecraft.client.server.IntegratedServer server = mc.getSingleplayerServer();
        LOG.info("XPACK SMOKE: mod loaded, granting {}", CI_ADVANCEMENT);
        server.execute(() -> Game.runServerCommand(server, "advancement grant @a only " + CI_ADVANCEMENT));
    }

    /** Passe à l'étape suivante et relance le chien de garde. */
    private static void go(Step next, int pause) {
        step = next;
        wait = pause;
        stepTicks = 0;
    }

    static void tick(Minecraft mc, boolean inWorld) {
        if (CI) ciTick(mc, inWorld);
        decide(inWorld);
        if (!active() || step == Step.DONE) return;
        // Chien de garde : sans lui, une étape qui n'avance jamais laisse le client tourner
        // jusqu'au délai du script, sans dire où ça a bloqué.
        if (++stepTicks > STEP_DEADLINE && step != Step.QUIT) {
            log("FAIL gel : l'étape " + step + " n'a pas abouti en " + (STEP_DEADLINE / 20) + "s");
            go(Step.QUIT, 0);
        }
        if (wait > 0) {
            wait--;
            return;
        }
        switch (step) {
            case WAIT_WORLD: {
                // Premier lancement : écran de consentement (#40), accepté comme le ferait le joueur.
                // Espace de travail Gradle seulement : un jar de release ne répond jamais à la place du joueur.
                if (ENABLED && Screens.current(mc) instanceof ConsentScreen) {
                    ConsentScreen consent = (ConsentScreen) Screens.current(mc);
                    if (!consentSeen) {
                        consentSeen = true;
                        log("consent screen shown");
                        wait = 40; // laisse l'écran s'afficher avant la capture
                        return;
                    }
                    shot(mc, "xpack-consent.png");
                    consent.acceptForTest();
                    wait = 10;
                    return;
                }
                if (inWorld && XPackClient.core().status() != net.xpack.companion.core.XPackCore.Status.OFFLINE) {
                    log("in world, status=" + XPackClient.core().status());
                    go(Step.SEND_CHEAT, 40);
                } else if (inWorld && stepTicks > OFFLINE_GRACE) {
                    // Sans l'API XPack (dépôt privé), le statut reste OFFLINE : on continue quand même.
                    // Tout ce qui ne dépend pas du serveur reste vérifié : alerte de triche, écrans,
                    // options, crash et gel. Seule la vérification de l'envoi n'a plus de sens.
                    log("hors ligne : API XPack absente, suite du scénario sans vérifier l'envoi");
                    go(Step.SEND_CHEAT, 40);
                } else if (!inWorld && stepTicks > NO_WORLD_GRACE) {
                    // Pas de monde « SmokeWorld » dans run-smoke/saves : --quickPlaySingleplayer
                    // laisse le client à l'écran titre. C'est le cas d'un poste de développement du
                    // dépôt public, le monde étant créé par le test de bout en bout privé. On fait
                    // alors ce qui ne demande pas de partie : l'audit des écrans et des options.
                    log("pas de monde SmokeWorld : audit des écrans seulement");
                    go(Step.AUDIT, 20);
                }
                break;
            }
            case SEND_CHEAT: {
                net.xpack.companion.core.XPackCore.Status status = XPackClient.core().status();
                if (release && (status == net.xpack.companion.core.XPackCore.Status.DISABLED
                        || status == net.xpack.companion.core.XPackCore.Status.UNLINKED
                        || status == net.xpack.companion.core.XPackCore.Status.OFFLINE)) {
                    // L'alerte ne s'affiche que dans un monde suivi par un compte lié : sans API (fausse API, #52),
                    // rien à vérifier ici. Dit dans le journal, relu par scripts/jeu-docker.
                    log("alerte de triche non vérifiée : monde non suivi (status=" + status + ")");
                    go(Step.GRANT, 5);
                    break;
                }
                Game.sendCommand(mc.player.connection, "give @s minecraft:diamond 64");
                go(Step.EXPECT_WARNING, 5);
                break;
            }
            case EXPECT_WARNING: {
                Screen screen = Screens.current(mc);
                if (screen instanceof CheatWarningScreen) {
                    CheatWarningScreen warning = (CheatWarningScreen) screen;
                    if (!warningSeen) {
                        warningSeen = true;
                        log("warning screen shown");
                        wait = 40; // laisse l'écran s'afficher avant la capture
                        return;
                    }
                    shot(mc, "xpack-alerte-triche.png");
                    warning.confirmForTest();
                    go(Step.GRANT, 20);
                } else if (stepTicks < WARNING_DEADLINE) {
                    // L'écran s'ouvre au tick suivant la commande (Versioned.later), parfois plus tard sous charge :
                    // vérifier une seule fois après 5 ticks échouait au hasard (Fabric 1.21.11, 11/12/2026).
                    break;
                } else {
                    log("FAIL no warning screen (screen=" + screen + ")");
                    go(Step.QUIT, 0);
                }
                break;
            }
            case GRANT: {
                log("integrity=" + XPackClient.core().integrity().status());
                net.minecraft.client.server.IntegratedServer server = mc.getSingleplayerServer();
                if (release && server != null) {
                    // Monde créé par MC-Runtime-Test, commandes de triche peut-être coupées : le serveur intégré
                    // accorde les progrès lui-même (comme ciTick).
                    server.execute(() -> Game.runServerCommand(server, "advancement grant @a only minecraft:story/mine_stone"));
                    if (QUESTS) {
                        // Livre FTB Quests de test (#50) : deux quêtes d'objet à faire réussir par le serveur intégré.
                        log("quêtes de test : terre et pierre taillée données par le serveur");
                        server.execute(() -> {
                            Game.runServerCommand(server, "give @a minecraft:dirt 4");
                            Game.runServerCommand(server, "give @a minecraft:cobblestone 4");
                        });
                        go(Step.QUESTS_WAIT, 20 * 8); // laisse FTB Quests voir l'inventaire
                        break;
                    }
                } else {
                    // Le monde est déjà signalé : plus d'alerte, la commande part directement.
                    Game.sendCommand(mc.player.connection, "advancement grant @s only minecraft:story/root");
                    Game.sendCommand(mc.player.connection, "advancement grant @s only minecraft:story/mine_stone");
                }
                go(Step.WAIT_UPLOAD, 20 * 15); // laisse passer au moins deux envois périodiques et une demande de stats
                break;
            }
            case QUESTS_WAIT: {
                // FTB Quests écrit la progression de l'équipe quand le serveur sauvegarde, ce que fait l'écran pause (« Saving and
                // pausing game ») ; /save-all demande un niveau de permission que cette commande serveur n'a pas. Le mod relit le
                // fichier toutes les 5 s : l'étape PAUSE attend donc plus longtemps quand le livre de test est là.
                log("quêtes de test : en attente de la sauvegarde");
                go(Step.WAIT_UPLOAD, 20 * 5);
                break;
            }
            case WAIT_UPLOAD: {
                log("status before quit=" + XPackClient.core().status());
                Screens.set(mc, new PauseScreen(true));
                go(Step.PAUSE, 20);
                break;
            }
            case PAUSE: {
                log("pause screen=" + (Screens.current(mc) instanceof PauseScreen) + " badge=" + XPackClient.core().config().badge);
                shot(mc, "xpack-badge.png");
                if (QUESTS) {
                    // La pause a sauvegardé : FTB Quests a écrit la progression. On reprend la partie et on attend que le mod ait lu
                    // les deux quêtes AVANT l'audit, qui coupe l'envoi (sinon elles partiraient marquées duringPause).
                    Screens.set(mc, null);
                    go(Step.QUESTS_SEEN, 20);
                } else {
                    go(Step.AUDIT, 5);
                }
                break;
            }
            case QUESTS_SEEN: {
                boolean dirt = XPackClient.core().seen(QUEST_DIRT), cobble = XPackClient.core().seen(QUEST_COBBLE);
                if (dirt && cobble) {
                    log("quêtes de test vues par le mod avant l'audit");
                    go(Step.AUDIT, 20 * 8); // laisse partir l'envoi groupé (toutes les 5 s)
                } else if (stepTicks > 20 * 45) {
                    log("FAIL quêtes de test non vues après 45 s (terre=" + dirt + ", pierre=" + cobble + ")");
                    go(Step.AUDIT, 5);
                }
                break;
            }
            case AUDIT: {
                // En dernier : l'audit presse des boutons et change donc des réglages. Un écran à la fois : on le laisse
                // s'afficher une seconde, puis on prend sa capture (galerie de scripts/jeu-docker, #52).
                if (auditShown) {
                    shot(mc, "xpack-ecran-" + AUDIT_SCREENS[auditIndex] + ".png");
                    auditShown = false;
                    auditIndex++;
                    wait = 10;
                    break;
                }
                if (auditIndex < AUDIT_SCREENS.length) {
                    String name = AUDIT_SCREENS[auditIndex];
                    Screen screen = name.equals("settings") ? new SettingsScreen(null)
                            : name.equals("support") ? new SupportScreen(null)
                            : name.equals("team") ? new TeamScreen(null) : new SpeedrunScreen(null);
                    auditScreen(mc, name, screen);
                    auditShown = true;
                    wait = 20;
                    break;
                }
                Screens.set(mc, null);
                go(Step.QUIT, 5);
                break;
            }
            case QUIT: {
                log("quitting");
                step = Step.DONE;
                System.clearProperty(MCRT_HOLD);
                mc.stop();
                break;
            }
            case DONE:
                break;
        }
    }
}
