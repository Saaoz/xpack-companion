package net.xpack.companion.forge1710;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.server.integrated.IntegratedServer;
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
    private static final String[] SCREENS = {"settings", "support", "team"};

    private static boolean decided;
    private static boolean release;
    private static boolean held;
    private static boolean granted;
    private static boolean detected;
    private static boolean done;
    private static int wait;
    private static int auditIndex;
    private static boolean auditShown;
    private static int problems;

    private SmokeTest1710() {}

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

    static void tick(Minecraft mc, boolean inWorld) {
        if (!CI || done) return;
        if (!decided && Client1710.core() != null) {
            decided = true;
            release = Client1710.core().config().usesLocalServer();
            if (release) log("scénario complet (jar de release 1.7.10, API locale)");
        }
        if (!release) return;
        if (!inWorld) return;
        if (!held) {
            held = true;
            System.setProperty(HOLD, "true");
        }
        wait++;
        IntegratedServer server = mc.getIntegratedServer();
        if (!granted) {
            if (wait < 100 || server == null || mc.currentScreen != null) return; // laisse le jeu et l'écran de consentement se régler
            granted = true;
            server.getCommandManager().executeCommand(server, "achievement give " + ADVANCEMENT + " " + mc.thePlayer.getCommandSenderName());
            log("advancement grant " + ADVANCEMENT);
            wait = 0;
            return;
        }
        if (!detected) {
            if (wait > 20 * 30) fail("progrès non détecté");
            return;
        }
        // Audit des écrans, un par groupe de ticks.
        if (auditIndex < SCREENS.length) {
            if (!auditShown) {
                if (wait < 20) return;
                GuiScreen s = auditIndex == 0 ? new SettingsScreen(null) : auditIndex == 1 ? new SupportScreen(null) : new TeamScreen(null);
                mc.displayGuiScreen(s);
                auditShown = true;
                wait = 0;
            } else if (wait >= 10) {
                audit(mc, SCREENS[auditIndex]);
                mc.displayGuiScreen(null);
                auditShown = false;
                auditIndex++;
                wait = 0;
            }
            return;
        }
        // Menu pause : le badge est dessiné par le mod à l'ouverture.
        if (mc.currentScreen == null && wait == 1) {
            mc.displayGuiScreen(new GuiIngameMenu());
            return;
        }
        if (mc.currentScreen instanceof GuiIngameMenu && wait == 12) {
            log("pause screen shown");
            mc.displayGuiScreen(null);
            return;
        }
        if (wait > 14) {
            if (problems > 0) log("FAIL: " + problems + " problème(s) d'écran");
            log("scénario terminé");
            done = true;
            System.clearProperty(HOLD);
        }
    }

    private static void fail(String why) {
        log("FAIL: " + why);
        problems++;
        done = true;
        System.clearProperty(HOLD);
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
