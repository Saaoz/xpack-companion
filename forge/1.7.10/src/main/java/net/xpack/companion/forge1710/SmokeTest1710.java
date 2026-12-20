package net.xpack.companion.forge1710;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.integrated.IntegratedServer;
import net.xpack.companion.core.XPackCore;
import net.xpack.companion.legacy.PromptScreen;
import net.xpack.companion.legacy.SettingsScreen;
import net.xpack.companion.legacy.SupportScreen;
import net.xpack.companion.legacy.TeamScreen;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Scénario de test des jars de release 1.7.10 (#53, même principe que {@code SmokeTest} du code moderne, #51) :
 * actif seulement avec {@code -Dxpack.smoke.ci=true} <b>et</b> l'API réglée sur le serveur local, jamais autrement.
 * Il n'accepte aucun consentement (voir {@code LegacyUi.askConsent}, refus automatique dans ce même mode), n'envoie
 * rien : le progrès est accordé par le serveur intégré, puis les écrans du mod sont audités.
 * La propriété {@code xpack.mcrt.hold} retient MC-Runtime-Test (copie de {@code scripts/jeu-docker}) le temps du scénario.
 */
final class SmokeTest1710 {
    static final boolean CI = Boolean.getBoolean("xpack.smoke.ci");
    private static final String CI_OK = "XPACK SMOKE OK";
    private static final String ADVANCEMENT = "achievement.openInventory";
    private static final String DETECTED_ID = "achievement:openInventory";
    private static final String HOLD = "xpack.mcrt.hold";
    private static final Logger LOG = LogManager.getLogger("xpack");
    private static final String[] SCREENS = {"settings", "support", "team", "speedrun", "speedrun-hud"};
    /** Mini-modpack BetterQuesting de test (#50) : scripts/jeu-docker installe le livre et passe cette propriété. */
    private static final boolean QUESTS = Boolean.getBoolean("xpack.smoke.quests");
    private static final String QUEST_DIRT = "betterquesting:quest/11";
    private static final String QUEST_COBBLE = "betterquesting:quest/12";

    private static boolean decided;
    private static boolean release;
    private static boolean held;
    private static boolean detected;
    private static boolean done;
    private static int auditIndex;
    private static boolean auditShown;
    private static int problems;

    private SmokeTest1710() {}

    /**
     * Commandes exécutées par le fil du serveur intégré, au début d'un tick : lancées depuis le client, elles modifient les
     * entités pendant que le serveur les parcourt et le font planter (ConcurrentModificationException, vu en CI).
     */
    public static final class ServerCommands {
        private final Queue<String> commands = new ConcurrentLinkedQueue<String>();

        @SubscribeEvent
        public void onServerTick(TickEvent.ServerTickEvent e) {
            if (e.phase != TickEvent.Phase.START) return;
            MinecraftServer server = MinecraftServer.getServer();
            String command;
            while ((command = commands.poll()) != null) server.getCommandManager().executeCommand(server, command);
        }
    }

    private static ServerCommands serverCommands;

    private static void onServer(String command) {
        if (serverCommands == null) {
            serverCommands = new ServerCommands();
            FMLCommonHandler.instance().bus().register(serverCommands);
        }
        serverCommands.commands.add(command);
    }

    private static void log(String m) {
        LOG.info("[SMOKE] {}", m);
    }

    /** Appelé quand un progrès terminé arrive du serveur. */
    static void onAdvancements(List<String> doneIds) {
        if (release && doneIds.contains(DETECTED_ID) && !detected) {
            detected = true;
            LOG.info("{}: advancement {} detected", CI_OK, DETECTED_ID);
        }
    }

    private enum Step { WAIT_WORLD, SEND_CHEAT, EXPECT_WARNING, GRANT, WAIT_UPLOAD, PAUSE, QUESTS_SEEN, AUDIT, QUIT, DONE }

    private static Step step = Step.WAIT_WORLD;
    private static int stepTicks;
    private static int wait;
    private static boolean warningSeen;
    private static boolean hudShot;

    private static void go(Step next, int delay) {
        step = next;
        wait = delay;
        stepTicks = 0;
    }

    static void tick(Minecraft mc, boolean inWorld) {
        if (!CI || step == Step.DONE) return;
        if (!decided && Client1710.core() != null) {
            decided = true;
            release = Client1710.core().config().usesLocalServer();
            if (release) log("scénario complet (jar de release 1.7.10, API locale)");
        }
        if (!release) return;
        if (inWorld && !held) {
            held = true;
            System.setProperty(HOLD, "true"); // MC-Runtime-Test attend la fin du scénario
        }
        stepTicks++;
        if (wait > 0) {
            wait--;
            return;
        }
        if (stepTicks > 20 * 120 && step != Step.QUIT) {
            log("FAIL étape " + step + " gelée");
            go(Step.QUIT, 0);
            return;
        }
        switch (step) {
            case WAIT_WORLD:
                if (inWorld && mc.currentScreen == null && Client1710.core().status() != XPackCore.Status.OFFLINE) {
                    log("in world, status=" + Client1710.core().status());
                    go(Step.SEND_CHEAT, 40);
                } else if (inWorld && stepTicks > 20 * 20) {
                    log("hors ligne : API XPack absente, suite du scénario sans vérifier l'envoi");
                    go(Step.SEND_CHEAT, 40);
                }
                break;
            case SEND_CHEAT: {
                XPackCore.Status status = Client1710.core().status();
                if (status == XPackCore.Status.DISABLED || status == XPackCore.Status.UNLINKED || status == XPackCore.Status.OFFLINE) {
                    log("alerte de triche non vérifiée : monde non suivi (status=" + status + ")");
                    go(Step.GRANT, 5);
                    break;
                }
                mc.thePlayer.sendChatMessage("/give " + mc.thePlayer.getCommandSenderName() + " minecraft:diamond 64");
                go(Step.EXPECT_WARNING, 5);
                break;
            }
            case EXPECT_WARNING:
                if (mc.currentScreen instanceof PromptScreen) {
                    if (!warningSeen) {
                        warningSeen = true;
                        log("warning screen shown");
                        wait = 40;
                        break;
                    }
                    shot(mc, "xpack-alerte-triche.png");
                    ((PromptScreen) mc.currentScreen).confirmForTest();
                    go(Step.GRANT, 20);
                } else if (stepTicks > 20 * 5) {
                    log("FAIL no warning screen (screen=" + mc.currentScreen + ")");
                    problems++;
                    go(Step.QUIT, 0);
                }
                break;
            case GRANT: {
                log("integrity=" + Client1710.core().integrity().status());
                IntegratedServer server = mc.getIntegratedServer();
                if (server == null || mc.currentScreen != null) {
                    if (stepTicks > 20 * 10) fail("pas de serveur intégré pour accorder le progrès");
                    break;
                }
                onServer("achievement give " + ADVANCEMENT + " " + mc.thePlayer.getCommandSenderName());
                log("advancement grant " + ADVANCEMENT);
                if (QUESTS) {
                    // Livre BetterQuesting de test : deux quêtes d'objet à faire réussir par le serveur intégré, jamais la troisième.
                    log("quêtes de test : terre et pierre taillée données par le serveur");
                    onServer("give " + mc.thePlayer.getCommandSenderName() + " minecraft:dirt 4");
                    onServer("give " + mc.thePlayer.getCommandSenderName() + " minecraft:cobblestone 4");
                }
                go(Step.WAIT_UPLOAD, 20 * 15); // au moins deux envois périodiques
                break;
            }
            case WAIT_UPLOAD:
                if (!detected) {
                    if (stepTicks > 20 * 30) fail("progrès non détecté");
                    break;
                }
                log("status before quit=" + Client1710.core().status());
                mc.displayGuiScreen(new GuiIngameMenu());
                go(Step.PAUSE, 20);
                break;
            case PAUSE:
                log("pause screen=" + (mc.currentScreen instanceof GuiIngameMenu) + " badge=" + Client1710.core().config().badge);
                shot(mc, "xpack-badge.png");
                mc.displayGuiScreen(null);
                if (QUESTS) {
                    // La pause a sauvegardé le monde : BetterQuesting a écrit QuestProgress.json. On attend que le mod ait lu les deux
                    // quêtes AVANT l'audit, qui coupe l'envoi (sinon elles partiraient marquées duringPause).
                    log("quêtes de test : en attente de la sauvegarde");
                    go(Step.QUESTS_SEEN, 20);
                } else {
                    go(Step.AUDIT, 5);
                }
                break;
            case QUESTS_SEEN: {
                boolean dirt = Client1710.core().seen(QUEST_DIRT), cobble = Client1710.core().seen(QUEST_COBBLE);
                if (dirt && cobble) {
                    log("quêtes de test vues par le mod avant l'audit");
                    go(Step.AUDIT, 20 * 8); // laisse partir l'envoi groupé (toutes les 5 s)
                } else if (stepTicks > 20 * 45) {
                    fail("quêtes de test non vues après 45 s (terre=" + dirt + ", pierre=" + cobble + ")");
                }
                break;
            }
            case AUDIT:
                if (auditShown) {
                    shot(mc, "xpack-ecran-" + SCREENS[auditIndex] + ".png");
                    audit(mc, SCREENS[auditIndex]);
                    auditShown = false;
                    auditIndex++;
                    wait = 5;
                } else if (auditIndex < SCREENS.length) {
                    mc.displayGuiScreen(auditScreen());
                    auditShown = true;
                    wait = 20;
                } else if (!hudShot) {
                    // Le chrono sur le jeu (#47) : lancé, il doit s'afficher et compter les ticks.
                    mc.displayGuiScreen(null);
                    if (net.xpack.companion.legacy.SpeedrunLegacy.timer().state() == net.xpack.companion.core.SpeedrunTimer.State.IDLE) net.xpack.companion.legacy.SpeedrunLegacy.timer().start();
                    hudShot = true;
                    wait = 60;
                } else if (net.xpack.companion.legacy.SpeedrunLegacy.timer().igtTicks() <= 0) {
                    fail("chrono du speedrun : aucun tick compté");
                } else {
                    shot(mc, "xpack-speedrun-chrono.png");
                    log("speedrun : IGT=" + net.xpack.companion.legacy.SpeedrunLegacy.timer().igtMs() + " ms");
                    mc.displayGuiScreen(null);
                    if (problems > 0) log("FAIL: " + problems + " problème(s) d'écran");
                    go(Step.QUIT, 5);
                }
                break;
            case QUIT:
                log("quitting");
                step = Step.DONE;
                System.clearProperty(HOLD);
                mc.shutdown();
                break;
            default:
                break;
        }
    }

    /** Capture dans {@code screenshots/} : galerie de scripts/jeu-docker (#53). Une capture ratée ne fait pas échouer le scénario. */
    private static void shot(Minecraft mc, String name) {
        try {
            net.minecraft.util.ScreenShotHelper.saveScreenshot(mc.mcDataDir, name, mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
            log("screenshot " + name);
        } catch (RuntimeException e) {
            log("capture " + name + " impossible : " + e);
        }
    }

    /** Écran de l'audit en cours. Le speedrun (#47) est activé pour la vue : monde de test jetable, c'est l'état où tous les boutons sont utilisables. */
    private static GuiScreen auditScreen() {
        switch (auditIndex) {
            case 0: return new SettingsScreen(null);
            case 1: return new SupportScreen(null);
            case 2: return new TeamScreen(null);
            case 3:
                Client1710.core().config().speedrunEnabled = true;
                return new net.xpack.companion.legacy.SpeedrunScreen(null);
            default: return new net.xpack.companion.legacy.SpeedrunHudScreen(null);
        }
    }

    private static void fail(String why) {
        log("FAIL: " + why);
        problems++;
        go(Step.QUIT, 0);
    }

    private static void audit(Minecraft mc, String name) {
        GuiScreen s = mc.currentScreen;
        if (s == null) {
            log("FAIL: écran " + name + " non ouvert");
            problems++;
            return;
        }
        int n = 0;
        List<GuiButton> buttons = buttons(s);
        for (int i = 0; i < buttons.size(); i++) {
            GuiButton b = buttons.get(i);
            if (!b.visible) continue;
            n++;
            String text = b.displayString == null ? "" : b.displayString;
            if (text.contains("xpack.")) bad(name, "libellé non traduit « " + text + " »");
            if (b.width <= 0 || b.height <= 0) bad(name, "taille nulle « " + text + " »");
            if (b.xPosition < 0 || b.yPosition < 0 || b.xPosition + b.width > s.width || b.yPosition + b.height > s.height) bad(name, "hors de l'écran « " + text + " »");
            if (mc.fontRenderer.getStringWidth(text) > b.width) bad(name, "texte plus large que le bouton « " + text + " »");
            for (int j = i + 1; j < buttons.size(); j++) {
                GuiButton o = buttons.get(j);
                if (!o.visible) continue;
                if (b.xPosition < o.xPosition + o.width && o.xPosition < b.xPosition + b.width && b.yPosition < o.yPosition + o.height && o.yPosition < b.yPosition + b.height) {
                    bad(name, "chevauchement « " + text + " » / « " + o.displayString + " »");
                }
            }
        }
        log("audit " + name + ": " + n + " boutons");
    }

    /** Boutons de l'écran : {@code buttonList} est protégé et son nom change à l'exécution (obfuscation) : on repère le champ par son contenu. */
    private static List<GuiButton> buttons(GuiScreen s) {
        for (java.lang.reflect.Field f : GuiScreen.class.getDeclaredFields()) {
            if (!List.class.isAssignableFrom(f.getType())) continue;
            try {
                f.setAccessible(true);
                List<?> l = (List<?>) f.get(s);
                if (!l.isEmpty() && l.get(0) instanceof GuiButton) {
                    List<GuiButton> out = new java.util.ArrayList<>();
                    for (Object o : l) out.add((GuiButton) o);
                    return out;
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                // champ suivant
            }
        }
        return new java.util.ArrayList<>();
    }

    private static void bad(String name, String what) {
        problems++;
        log("FAIL: " + name + " : " + what);
    }
}
