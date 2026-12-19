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
     * Test de CI des jars ({@code -Dxpack.smoke.ci=true}, tests en jeu de {@code scripts/jeu-docker}) : une fois dans le
     * monde local, le mod accorde un progrès via le serveur intégré et écrit {@link #CI_OK} quand le client le voit passer
     * par le mixin. Pas de garde « dossier de classes » ici, contrairement à {@link #ENABLED} : les tests lancent le jar
     * construit avec cet argument. Ce mode n'accepte aucun consentement, et rien n'y est fait sans l'API locale
     * ({@code Config.LOCAL_API}, écrite par {@code entree.sh}) : un profil de lanceur ou un modpack qui passerait l'argument
     * à un joueur ne fait rien, et un progrès accordé ne peut atteindre que l'API locale, jamais l'API en ligne (#13).
     * Avec l'API locale, il joue aussi le scénario complet ({@link #release}).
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
    /** {@link #CI} et API réglée sur le serveur local : seule condition du progrès accordé par {@link #ciTick} (#13). */
    private static boolean grantCi;
    private static boolean decided;

    private static int ciWait = 20;
    private static boolean ciGranted;

    private enum Step { WAIT_WORLD, SEND_CHEAT, EXPECT_WARNING, GRANT, QUESTS_WAIT, WAIT_UPLOAD, PAUSE, QUESTS_SEEN, TOASTS, INPUTS, SUPPORT, ALERT, CHAT_LINK, AUDIT,
        STOP_OPEN, STOP_CONFIRM, STOP_DURING, STOP_RESUME, STOP_REJOIN, QUIT, DONE }

    private static Step step = Step.WAIT_WORLD;
    private static int wait;
    private static boolean consentSeen;
    private static boolean warningSeen;
    /** Écran du mod en cours d'audit (0 à 3) ; {@link #auditShown} : il est ouvert, sa capture reste à prendre. */
    private static int auditIndex;
    private static boolean auditShown;
    private static final String[] AUDIT_SCREENS = {"settings", "support", "team", "speedrun", "pausebutton"};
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

    /**
     * Variante du scénario complet ({@code -Dxpack.smoke.cas=…}, passée par {@code scripts/jeu-docker} avec {@code --cas}, #54).
     * « pause » : dans un monde comptabilisé et sans triche, l'envoi est coupé (écran de confirmation), un progrès et des objets
     * arrivent pendant la coupure, l'envoi est rétabli, puis le mod quitte et retrouve le monde : il doit rester arrêté.
     * Lue seulement en mode {@link #release}. Rien n'est envoyé ailleurs qu'à la fausse API locale.
     */
    private static final String CAS = System.getProperty("xpack.smoke.cas", "");
    private static final boolean CAS_PAUSE = "pause".equals(CAS);
    /**
     * « alerte » : monde propre que le serveur intégré passe en créatif ; le mod le détecte seul (premier signalement), affiche
     * l'alerte et écrit dans le chat le lien « [Contacter le support] », que {@link SmokeInputs} clique à la souris.
     */
    private static final boolean CAS_ALERTE = "alerte".equals(CAS);
    private static boolean alertAsked;

    /** Toasts de succès (#54) : un progrès accordé par coin, la fausse API répond « unlocked » pour chacun. */
    private static final String[] TOAST_CORNERS = {"top_right", "top_left", "bottom_right", "bottom_left"};
    private static final String[] TOAST_ADVANCEMENTS = {"minecraft:story/upgrade_tools", "minecraft:story/smelt_iron",
            "minecraft:story/obtain_armor", "minecraft:story/lava_bucket"};
    private static int toastIndex;
    private static boolean toastGranted;
    private static String toastCornerBefore;
    private static boolean toastSeen;

    /** Limite du support (#54) : 3 demandes, la fausse API répond 200, puis 429 avec délai, puis 429 sans délai. */
    private static final String[] SUPPORT_EXPECTED = {"xpack.support.sent", "xpack.support.limited", "xpack.support.limitedNoTime"};
    private static int supportIndex;
    private static SupportScreen supportScreen;
    private static boolean supportSent;
    private static boolean supportResultSeen;

    /** Coupure de l'envoi (cas « pause »). */
    private static SettingsScreen stopSettings;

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
            grantCi = localCi();
            // Cas « config-… » (#54) : config/xpack.json forgée, on regarde seulement ce que fait le mod au démarrage.
            release = CI && !ENABLED && XPackClient.core().config().usesLocalServer() && !CAS.startsWith("config");
            if (release) log("scénario complet (jar de release, API locale)");
        }
        // Dans le monde seulement : MC-Runtime-Test retenu plus tôt ne créerait jamais la partie.
        if (release && inWorld && !held && step != Step.DONE) {
            held = true;
            System.setProperty(MCRT_HOLD, "true");
        }
    }

    /** {@link #CI} et API réglée sur le serveur local (#13) : sans l'API locale, l'argument JVM seul ne change rien. */
    static boolean localCi() {
        return CI && XPackClient.core() != null && XPackClient.core().config().usesLocalServer();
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
        if (grantCi && doneIds.contains(CI_ADVANCEMENT)) LOG.info("{}: advancement {} detected", CI_OK, CI_ADVANCEMENT);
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
        decide(inWorld);
        if (grantCi) ciTick(mc, inWorld);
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
                    // Cas « pause » (#54) : monde propre, sans triche, pour la coupure de l'envoi. Sinon : toasts, puis la triche.
                    go(release && CAS_PAUSE ? Step.STOP_OPEN : release && CAS_ALERTE ? Step.ALERT : release ? Step.TOASTS : Step.SEND_CHEAT, 40);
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
                String misplaced = PauseBlock.misplaced();
                if (misplaced != null) log("FAIL menu pause : ⚙ " + misplaced);
                shot(mc, "xpack-badge.png");
                if (QUESTS) {
                    // La pause a sauvegardé : FTB Quests a écrit la progression. On reprend la partie et on attend que le mod ait lu
                    // les deux quêtes AVANT l'audit, qui coupe l'envoi (sinon elles partiraient marquées duringPause).
                    Screens.set(mc, null);
                    go(Step.QUESTS_SEEN, 20);
                } else {
                    go(release ? Step.SUPPORT : Step.AUDIT, 5);
                }
                break;
            }
            case QUESTS_SEEN: {
                boolean dirt = XPackClient.core().seen(QUEST_DIRT), cobble = XPackClient.core().seen(QUEST_COBBLE);
                if (dirt && cobble) {
                    log("quêtes de test vues par le mod avant l'audit");
                    go(Step.SUPPORT, 20 * 8); // laisse partir l'envoi groupé (toutes les 5 s)
                } else if (stepTicks > 20 * 45) {
                    log("FAIL quêtes de test non vues après 45 s (terre=" + dirt + ", pierre=" + cobble + ")");
                    go(Step.SUPPORT, 5);
                }
                break;
            }
            case TOASTS: {
                // Toasts de succès (#54), avant la triche (monde comptabilisé, comme pour un joueur) : un progrès par coin, la
                // fausse API répond « unlocked », le toast doit apparaître ; capture pour la galerie.
                net.xpack.companion.core.Config config = XPackClient.core().config();
                net.minecraft.client.server.IntegratedServer server = mc.getSingleplayerServer();
                if (toastIndex >= TOAST_CORNERS.length || server == null) {
                    if (server == null) log("FAIL toasts : pas de serveur intégré");
                    config.toastPosition = toastCornerBefore;
                    XPackClient.core().saveConfig();
                    go(SmokeInputs.available() ? Step.INPUTS : Step.SEND_CHEAT, 20 * 6); // le dernier toast repart avant la suite
                    break;
                }
                String corner = TOAST_CORNERS[toastIndex];
                if (!toastGranted) {
                    if (toastIndex == 0) toastCornerBefore = config.toastPosition;
                    if (XPackToasts.showingUnlock(mc) && stepTicks < 20 * 15) break; // le toast d'avant n'est pas encore parti
                    config.toastPosition = corner;
                    XPackClient.core().saveConfig();
                    String adv = TOAST_ADVANCEMENTS[toastIndex];
                    server.execute(() -> Game.runServerCommand(server, "advancement grant @a only " + adv));
                    toastGranted = true;
                    stepTicks = 0;
                    break;
                }
                if (toastSeen) {
                    shot(mc, "xpack-toast-" + corner.replace('_', '-') + ".png");
                    toastSeen = false;
                    toastIndex++;
                    toastGranted = false;
                    stepTicks = 0;
                } else if (XPackToasts.showingUnlock(mc)) {
                    boolean own = !"top_right".equals(corner) && XPackClient.placedToastsRender();
                    if (own || "top_right".equals(corner)) log("toast affiché, coin=" + corner + (own ? "" : " (file du jeu)"));
                    else log("FAIL toast demandé en " + corner + " mais dessiné en haut à droite : mixin de dessin des coins inactif");
                    toastSeen = true;
                    wait = 15; // fin du glissement d'entrée, puis capture
                } else if (stepTicks > 20 * 20) {
                    log("FAIL toast non affiché en 20 s (coin=" + corner + ")");
                    toastIndex++;
                    toastGranted = false;
                    stepTicks = 0;
                }
                break;
            }
            case SUPPORT: {
                // Limite du support (#54) : la fausse API accepte la 1re demande, puis répond 429 avec puis sans délai.
                if (supportIndex >= SUPPORT_EXPECTED.length) {
                    Screens.set(mc, null);
                    go(Step.AUDIT, 5);
                    break;
                }
                if (supportScreen == null) {
                    supportScreen = new SupportScreen(null);
                    Screens.set(mc, supportScreen);
                    wait = 10;
                    break;
                }
                if (supportScreen.resultForTest() == null) {
                    if (!supportSent) {
                        supportSent = true;
                        stepTicks = 0;
                        if (!supportScreen.sendForTest("XPack test " + (supportIndex + 1))) {
                            log("FAIL support : envoi impossible (bouton inactif ou compte non lié)");
                            supportIndex = SUPPORT_EXPECTED.length;
                        }
                    } else if (stepTicks > 20 * 15) {
                        log("FAIL support : pas de réponse en 15 s (demande " + (supportIndex + 1) + ")");
                        supportIndex = SUPPORT_EXPECTED.length;
                    }
                    break;
                }
                if (!supportResultSeen) {
                    supportResultSeen = true;
                    wait = 10; // le message s'affiche avant la capture
                    break;
                }
                supportResultSeen = false;
                supportSent = false;
                String result = supportScreen.resultForTest();
                log("support " + (supportIndex + 1) + " : " + result + " (réessai dans " + supportScreen.retryMinutesForTest() + " min)");
                if (!result.equals(SUPPORT_EXPECTED[supportIndex])) {
                    log("FAIL support " + (supportIndex + 1) + " : attendu " + SUPPORT_EXPECTED[supportIndex] + ", reçu " + result);
                }
                shot(mc, "xpack-support-" + (supportIndex + 1) + ".png");
                supportIndex++;
                supportScreen = null;
                go(Step.SUPPORT, 10);
                break;
            }
            case INPUTS: {
                // Vraies entrées clavier et souris (xdotool, image Docker seulement) : commandes tapées, complétion, touches,
                // Mod Menu, F3+F4 annulé. Avant la triche : F3+F4 doit encore déclencher l'alerte.
                stepTicks = 0; // chaque action a sa propre limite (20 s)
                if (SmokeInputs.tick(mc, "principal")) go(Step.SEND_CHEAT, 10);
                break;
            }
            case ALERT: {
                net.minecraft.client.server.IntegratedServer server = mc.getSingleplayerServer();
                if (!alertAsked) {
                    alertAsked = true;
                    if (server == null) {
                        log("FAIL alerte : pas de serveur intégré");
                        go(Step.QUIT, 0);
                        break;
                    }
                    server.execute(() -> Game.runServerCommand(server, "gamemode creative @a"));
                    log("alerte : mode créatif donné par le serveur");
                    break;
                }
                String integrity = String.valueOf(XPackClient.core().integrity().status());
                if (!integrity.equals("SIGNALE")) {
                    if (stepTicks > 20 * 15) {
                        log("FAIL alerte : créatif non détecté en 15 s (integrity=" + integrity + ")");
                        go(Step.QUIT, 0);
                    }
                    break;
                }
                if (wait == 0 && stepTicks < 1000) {
                    log("alerte automatique : integrity=" + integrity + ", raisons=" + XPackClient.core().integrity().reasons());
                    stepTicks = 1000;
                    wait = 20; // toast d'alerte affiché, puis capture
                    break;
                }
                shot(mc, "xpack-alerte-auto.png");
                if (server != null) server.execute(() -> Game.runServerCommand(server, "gamemode survival @a"));
                go(SmokeInputs.available() ? Step.CHAT_LINK : Step.QUIT, 20);
                break;
            }
            case CHAT_LINK: {
                // Cas « alerte » : le lien « [Contacter le support] » du chat, cliqué à la souris.
                stepTicks = 0;
                if (SmokeInputs.tick(mc, "lien")) go(Step.QUIT, 20 * 3);
                break;
            }
            case STOP_OPEN: {
                // Cas « pause » (#54) : l'envoi est coupé depuis les réglages, dans un monde comptabilisé.
                stopSettings = new SettingsScreen(null);
                Screens.set(mc, stopSettings);
                log("coupure : sendingOffStopsWorld=" + XPackClient.core().sendingOffStopsWorld());
                stopSettings.sendingForTest(false);
                go(Step.STOP_CONFIRM, 20);
                break;
            }
            case STOP_CONFIRM: {
                Screen screen = Screens.current(mc);
                if (!(screen instanceof net.minecraft.client.gui.screens.ConfirmScreen)) {
                    log("FAIL coupure : pas d'écran de confirmation (écran=" + screen + ")");
                    go(Step.QUIT, 0);
                    break;
                }
                log("stop confirmation shown");
                shot(mc, "xpack-confirmation-coupure.png");
                wait = 5;
                stopSettings.confirmStopForTest(true);
                log("coupure confirmée : enabled=" + XPackClient.core().config().enabled + ", status=" + XPackClient.core().status());
                Screens.set(mc, null);
                go(Step.STOP_DURING, 40); // le mod relève l'inventaire du début de la coupure
                break;
            }
            case STOP_DURING: {
                net.minecraft.client.server.IntegratedServer server = mc.getSingleplayerServer();
                if (server == null) {
                    log("FAIL coupure : pas de serveur intégré");
                    go(Step.QUIT, 0);
                    break;
                }
                server.execute(() -> {
                    Game.runServerCommand(server, "advancement grant @a only minecraft:story/mine_stone");
                    Game.runServerCommand(server, "give @a minecraft:diamond_block 3");
                });
                log("pendant la coupure : progrès mine_stone et 3 blocs de diamant (objet de valeur, spec/integrity-rules.json) donnés par le serveur");
                go(Step.STOP_RESUME, 20 * 8);
                break;
            }
            case STOP_RESUME: {
                stopSettings = new SettingsScreen(null);
                Screens.set(mc, stopSettings);
                stopSettings.sendingForTest(true);
                log("envoi rétabli : enabled=" + XPackClient.core().config().enabled + ", status=" + XPackClient.core().status());
                Screens.set(mc, null);
                go(Step.STOP_REJOIN, 20 * 10); // tracking_paused, objets apparus (via « pause ») et progrès partent
                break;
            }
            case STOP_REJOIN: {
                if (stepTicks < 1000) {
                    XPackClient.rejoinForTest(mc);
                    stepTicks = 1000;
                    wait = 40;
                    break;
                }
                net.xpack.companion.core.XPackCore.Status status = XPackClient.core().status();
                log("after rejoin status=" + status);
                if (status != net.xpack.companion.core.XPackCore.Status.TRACKING_STOPPED) {
                    log("FAIL coupure : après sortie et retour, le monde devrait rester arrêté (TRACKING_STOPPED), statut " + status);
                }
                go(Step.QUIT, 20 * 8); // laisse partir l'envoi groupé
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
                            : name.equals("team") ? new TeamScreen(null) : name.equals("pausebutton") ? new PauseButtonScreen(null) : new SpeedrunScreen(null);
                    auditScreen(mc, name, screen);
                    if (screen instanceof PauseButtonScreen) {
                        String problem = ((PauseButtonScreen) screen).selfCheck();
                        log(problem == null ? "pausebutton : glissement, verrou et touches vérifiés" : "FAIL écran pausebutton : " + problem);
                    }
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
