package net.xpack.companion.client;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.xpack.companion.core.SpeedrunTimer;
import net.xpack.companion.core.XPackCore;

/**
 * Vraies entrées clavier et souris dans le jeu (tests Docker, #54) : {@code xdotool} envoie des événements X11 au serveur
 * d'affichage virtuel, exactement comme un joueur. Le mod ne lance jamais de programme : il dépose un ordre dans un dossier,
 * le conteneur le joue ({@code scripts/jeu-docker/relais-entrees.sh}) et rend le résultat. Couvre ce que la liste de vérification en jeu demandait à la main :
 * commandes {@code /xpack} tapées dans le chat, complétion par Tab, lien cliquable du chat, F3+F4, touches du speedrun
 * et choix d'une touche, bouton de Mod Menu.
 * Actif seulement dans le scénario complet ({@link SmokeTest}, jar de release + API locale) et si le
 * relais du conteneur écoute ({@code -Dxpack.smoke.entrees}) : sur un vrai PC, rien ne se passe.
 */
final class SmokeInputs {
    private static final String FOLDER = System.getProperty("xpack.smoke.entrees", "");
    private static int orders;

    /** Une action ; vrai quand elle est finie (sinon rappelée au tick suivant, 20 s au plus). */
    private interface Act {
        boolean run(Minecraft mc);
    }

    private static final List<Act> ACTS = new ArrayList<>();
    private static final List<String> NAMES = new ArrayList<>();
    private static String script = "";
    private static int index;
    private static int ticks;
    private static int wait;
    private static int ok;
    private static int failed;

    // État partagé entre deux actions d'un même script.
    private static long diagnosticSince;
    private static boolean speedrunEnabledBefore;
    private static String speedrunModeBefore;
    private static String speedrunStartKeyBefore;
    private static String chatBefore;

    private SmokeInputs() {}

    static boolean available() {
        return !FOLDER.isEmpty() && Files.exists(Paths.get(FOLDER, "pret"));
    }

    /**
     * Joue le script {@code name} (« principal » : avant la triche ; « lien » : après l'alerte, qui écrit le lien du support
     * dans le chat). Vrai quand il est fini.
     */
    static boolean tick(Minecraft mc, String name) {
        if (!script.equals(name)) {
            script = name;
            ACTS.clear();
            NAMES.clear();
            index = 0;
            ticks = 0;
            wait = 0;
            if (name.equals("principal")) buildMain(mc);
            else buildLink();
        }
        if (index >= ACTS.size()) return true;
        if (wait > 0) {
            wait--;
            return false;
        }
        ticks++;
        boolean done;
        try {
            done = ACTS.get(index).run(mc);
        } catch (RuntimeException | LinkageError e) {
            fail(NAMES.get(index) + " : " + e);
            done = true;
        }
        if (!done && ticks > 20 * 20) {
            fail(NAMES.get(index) + " : pas de résultat en 20 s (écran=" + name(Screens.current(mc)) + ")");
            done = true;
            xdo("keyup", "F3"); // rien ne reste enfoncé après un échec
        }
        if (done) {
            index++;
            ticks = 0;
            if (index >= ACTS.size()) SmokeTest.log("entrées réelles (" + name + ") : " + ok + " OK, " + failed + " échec(s)");
        }
        return false;
    }

    // ------------------------------------------------------------------ scripts

    private static void buildMain(Minecraft mc) {
        add("opérateur", m -> {
            net.minecraft.client.server.IntegratedServer server = m.getSingleplayerServer();
            // F3+F4 demande le niveau d'opérateur, comme dans un monde où les commandes sont permises ; retiré à la fin.
            if (server != null) server.execute(() -> SmokeCompat.setOp(server, true));
            return true;
        });
        focus();

        // Complétion : « /xpack sett » + Tab doit donner « /xpack settings », puis Entrée ouvre les réglages.
        openChat();
        add("taper /xpack sett", m -> {
            typeText("xpack sett");
            wait = 20; // suggestions calculées à chaque frappe
            return true;
        });
        press("Tab");
        add("complétion", m -> {
            String value = chatValue(m);
            if ("/xpack settings".equals(value)) pass("complétion : « /xpack sett » + Tab → « " + value + " »");
            else fail("complétion : « /xpack sett » + Tab → « " + value + " », attendu « /xpack settings »");
            return true;
        });
        press("Return");
        expectScreen("/xpack settings (complété)", SettingsScreen.class);
        closeScreen();

        typedCommand("support", SupportScreen.class);
        typedCommand("team", TeamScreen.class);

        add("avant /xpack diagnostic", m -> {
            diagnosticSince = System.currentTimeMillis() - 1000;
            return true;
        });
        typeCommand("diagnostic");
        add("/xpack diagnostic", m -> {
            java.io.File dir = XPackClient.gameDirectory().resolve("xpack-diagnostic").toFile();
            if (!dir.isDirectory() || dir.lastModified() < diagnosticSince) return false;
            pass("commande tapée /xpack diagnostic → dossier xpack-diagnostic écrit");
            return true;
        });

        typeCommand("toast");
        add("/xpack toast", m -> {
            if (!XPackToasts.showingUnlock(m)) return false;
            pass("commande tapée /xpack toast → toast d'essai affiché");
            wait = 20 * 6; // le toast repart avant la suite
            return true;
        });

        // Speedrun : option activée pour le test (désactivée par défaut), départ à la touche, choix de la touche G à l'écran.
        add("speedrun activé", m -> {
            net.xpack.companion.core.Config c = XPackClient.core().config();
            speedrunEnabledBefore = c.speedrunEnabled;
            speedrunModeBefore = c.speedrunMode;
            speedrunStartKeyBefore = c.speedrunStartKey;
            c.speedrunEnabled = true;
            c.speedrunMode = "manual";
            XPackClient.core().saveConfig();
            return true;
        });
        typeCommand("speedrun");
        expectScreen("/xpack speedrun", SpeedrunScreen.class);
        add("clic sur la touche de départ", m -> {
            Screen s = Screens.current(m);
            AbstractWidget b = s instanceof SpeedrunScreen ? ((SpeedrunScreen) s).keyButtonForTest(4) : null;
            if (b == null) {
                fail("speedrun : bouton de la touche de départ absent");
                index = indexOf("fin du speedrun") - 1;
                return true;
            }
            click(m, b);
            wait = 5;
            return true;
        });
        press("g");
        add("touche G choisie", m -> {
            String key = XPackClient.core().config().speedrunStartKey;
            if ("key.keyboard.g".equals(key)) pass("speedrun : touche de départ choisie à l'écran → G");
            else fail("speedrun : touche de départ « " + key + " » après clic puis G, attendu key.keyboard.g");
            return true;
        });
        closeScreen();
        press("g");
        expectTimer("G (départ)", SpeedrunTimer.State.RUNNING);
        press("KP_End"); // touche 1 du pavé : xdotool « KP_1 » remappe une touche libre, que l'ancien GLFW (1.16.5, 1.18.2) ignore
        expectTimer("pavé 1 (pause)", SpeedrunTimer.State.PAUSED);
        press("KP_End"); // touche 1 du pavé : xdotool « KP_1 » remappe une touche libre, que l'ancien GLFW (1.16.5, 1.18.2) ignore
        expectTimer("pavé 1 (reprise)", SpeedrunTimer.State.RUNNING);
        press("KP_Left"); // touche 4 du pavé
        expectTimer("pavé 4 (remise à zéro)", SpeedrunTimer.State.IDLE);
        add("fin du speedrun", m -> {
            net.xpack.companion.core.Config c = XPackClient.core().config();
            c.speedrunEnabled = speedrunEnabledBefore;
            c.speedrunMode = speedrunModeBefore;
            c.speedrunStartKey = speedrunStartKeyBefore;
            XPackClient.core().saveConfig();
            return true;
        });

        // Mod Menu (Fabric, s'il est dans le mini-modpack) : bouton « Mods » du menu pause, puis le bouton de réglages du mod.
        if (modMenuLoaded()) {
            add("menu pause", m -> {
                Screens.set(m, new PauseScreen(true));
                wait = 10;
                return true;
            });
            add("bouton Mods", m -> {
                AbstractWidget mods = button(Screens.current(m), Game.translatableKey("modmenu.title").getString());
                if (mods == null) {
                    fail("Mod Menu : pas de bouton « " + Game.translatableKey("modmenu.title").getString() + " » dans le menu pause");
                    Screens.set(m, null);
                    index = indexOf("fin de Mod Menu") - 1;
                    return true;
                }
                click(m, mods);
                wait = 10;
                return true;
            });
            add("liste de Mod Menu", m -> {
                Screen s = Screens.current(m);
                if (s == null || !s.getClass().getName().startsWith("com.terraformersmc.modmenu")) return false;
                Screen config = modMenuConfigScreen(s);
                if (config instanceof SettingsScreen) {
                    pass("Mod Menu : bouton Mods du menu pause → liste des mods ; réglages d'XPack fournis à Mod Menu");
                    Screens.set(m, config);
                    wait = 10;
                } else {
                    fail("Mod Menu : écran de réglages d'XPack = " + name(config));
                }
                return true;
            });
            add("fin de Mod Menu", m -> {
                Screens.set(m, null);
                wait = 10;
                return true;
            });
        }

        // F3+F4 : le sélecteur de mode de jeu envoie « gamemode creative » ; le mod doit l'arrêter par l'alerte, « Annuler » la jette.
        add("F3 enfoncé", m -> {
            xdo("keydown", "F3");
            wait = 3;
            return true;
        });
        add("F4", m -> {
            xdo("keydown", "F4");
            wait = 3;
            return true;
        });
        add("F4 relâché", m -> {
            xdo("keyup", "F4");
            wait = 5;
            return true;
        });
        add("sélecteur de mode de jeu", m -> {
            boolean shown = Screens.current(m) instanceof net.minecraft.client.gui.screens.debug.GameModeSwitcherScreen;
            if (!shown && ticks < 20 * 5) return false;
            xdo("keyup", "F3"); // toujours relâché : F3 resté enfoncé transformerait les touches suivantes en raccourcis de débogage
            if (!shown) {
                fail("F3+F4 : pas de sélecteur de mode de jeu en 5 s (écran=" + name(Screens.current(m)) + ")");
                index = indexOf("annulation") - 1;
            }
            return true;
        });
        add("alerte F3+F4", m -> {
            Screen s = Screens.current(m);
            if (!(s instanceof CheatWarningScreen)) return false;
            pass("F3+F4 : sélecteur de mode de jeu puis alerte de triche du mod");
            wait = 20;
            return true;
        });
        add("clic sur Annuler", m -> {
            AbstractWidget cancel = button(Screens.current(m), Texts.tr("xpack.warning.cancel").getString());
            if (cancel == null) {
                fail("F3+F4 : bouton Annuler absent");
                Screens.set(m, null);
                return true;
            }
            click(m, cancel);
            wait = 20;
            return true;
        });
        add("annulation", m -> {
            XPackCore.Status status = XPackClient.core().status();
            boolean survival = m.gameMode != null && m.gameMode.getPlayerMode() == net.minecraft.world.level.GameType.SURVIVAL;
            if (Screens.current(m) == null && survival && status == XPackCore.Status.COUNTED) {
                pass("F3+F4 annulé : toujours en survie, monde toujours comptabilisé");
            } else {
                fail("F3+F4 annulé : écran=" + name(Screens.current(m)) + ", survie=" + survival + ", statut=" + status);
                Screens.set(m, null);
            }
            net.minecraft.client.server.IntegratedServer server = m.getSingleplayerServer();
            if (server != null) server.execute(() -> SmokeCompat.setOp(server, false));
            wait = 20;
            return true;
        });
    }

    /** Après l'alerte de triche : le lien « [Contacter le support] » du chat, cliqué à la souris. */
    private static void buildLink() {
        focus();
        press("t");
        add("chat ouvert (T)", m -> {
            if (Screens.current(m) instanceof ChatScreen) return true;
            if (ticks < 20 * 3) return false;
            // FTB Quests (mini-modpack) prend aussi T pour son éditeur : le chat s'ouvre alors par « / ».
            SmokeTest.log("T n'ouvre pas le chat (touche prise par un autre mod ?) : ouverture par « / »");
            return true;
        });
        add("ouvrir le chat (/) si besoin", m -> {
            if (!(Screens.current(m) instanceof ChatScreen)) xdo("key", "slash");
            wait = 5;
            return true;
        });
        add("clic sur le lien du support", m -> {
            if (!(Screens.current(m) instanceof ChatScreen)) return false;
            int width = m.getWindow().getGuiScaledWidth(), height = m.getWindow().getGuiScaledHeight();
            for (int y = height - 16; y > height / 3; y -= 2) {
                for (int x = 2; x < Math.min(width, 330); x += 3) {
                    String command = Versioned.clickCommand(Compat.chatStyleAt(m, x, y));
                    if ("/xpack support".equals(command)) {
                        int[] p = windowPoint(m, x + 1, y);
                        xdo("mousemove", String.valueOf(p[0]), String.valueOf(p[1]));
                        xdo("click", "1");
                        wait = 10;
                        return true;
                    }
                }
            }
            fail("lien du chat : « [Contacter le support] » introuvable dans le chat");
            Screens.set(m, null);
            index = ACTS.size() - 1;
            return true;
        });
        expectScreen("lien « [Contacter le support] » cliqué dans le chat", SupportScreen.class);
        closeScreen();
    }

    // ------------------------------------------------------------------ briques

    /** Fenêtre du jeu au premier plan, souris au milieu (sans gestionnaire de fenêtres, le clavier suit la souris). */
    private static void focus() {
        add("focus", m -> {
            xdo("search", "--name", "Minecraft", "windowfocus");
            int[] c = windowPoint(m, m.getWindow().getGuiScaledWidth() / 2.0, m.getWindow().getGuiScaledHeight() / 2.0);
            xdo("mousemove", String.valueOf(c[0]), String.valueOf(c[1]));
            wait = 10;
            return true;
        });
        add("fenêtre active", m -> {
            SmokeTest.log("entrées : fenêtre active=" + m.isWindowActive() + ", écran=" + name(Screens.current(m)));
            return true;
        });
    }

    private static void add(String name, Act act) {
        NAMES.add(name);
        ACTS.add(act);
    }

    private static int indexOf(String name) {
        return NAMES.indexOf(name);
    }

    /**
     * Appui court, mais assez long pour les touches lues à chaque tick (speedrun) et pas seulement par événement : sur une
     * machine lente, plusieurs ticks passent dans une seule image, donc on attend (3 s au plus) que le jeu voie la touche.
     */
    private static void press(String key) {
        add("appui " + key, m -> {
            xdo("keydown", key);
            wait = 3;
            return true;
        });
        add("relâche " + key, m -> {
            com.mojang.blaze3d.platform.InputConstants.Key k = gameKey(key);
            boolean seen = k == null || Versioned.isKeyDown(m, k);
            if (!seen && ticks < 60) return false;
            lastPress = key + (k == null ? "" : " vu enfoncé par le jeu=" + seen);
            xdo("keyup", key);
            wait = 5;
            return true;
        });
    }

    /** « / » ouvre le chat avec la barre déjà tapée, comme le ferait un joueur. */
    private static void openChat() {
        add("ouvrir le chat (/)", m -> {
            xdo("key", "slash");
            wait = 5;
            return true;
        });
        add("chat ouvert", m -> Screens.current(m) instanceof ChatScreen);
    }

    private static void typeCommand(String sub) {
        openChat();
        add("taper /xpack " + sub, m -> {
            typeText("xpack " + sub);
            wait = 5;
            return true;
        });
        press("Return");
    }

    private static void typedCommand(String sub, Class<? extends Screen> expected) {
        typeCommand(sub);
        expectScreen("/xpack " + sub, expected);
        closeScreen();
    }

    private static void expectScreen(String what, Class<? extends Screen> expected) {
        add("écran après " + what, m -> {
            Screen s = Screens.current(m);
            if (!expected.isInstance(s)) return false;
            pass(what + " → écran " + expected.getSimpleName());
            wait = 10;
            return true;
        });
    }

    private static void closeScreen() {
        add("Échap", m -> {
            xdo("key", "Escape");
            wait = 5;
            return true;
        });
        add("écran fermé", m -> {
            if (Screens.current(m) == null) return true;
            if (ticks > 40) { // un écran qui ne se ferme pas à Échap : noté, puis fermé
                fail("Échap ne ferme pas " + name(Screens.current(m)));
                Screens.set(m, null);
                return true;
            }
            return false;
        });
    }

    /** Touche du jeu correspondant à une touche du speedrun, pour dire si le jeu l'a vue enfoncée quand un test échoue. */
    private static com.mojang.blaze3d.platform.InputConstants.Key gameKey(String xdotoolKey) {
        switch (xdotoolKey) {
            case "g": return com.mojang.blaze3d.platform.InputConstants.getKey("key.keyboard.g");
            case "KP_End": return Versioned.keypad(1); // pavé 1 (Verr. num. éteint, comme dans Docker)
            case "KP_Left": return Versioned.keypad(4); // pavé 4
            default: return null;
        }
    }
    private static String lastPress = "";

    private static void expectTimer(String what, SpeedrunTimer.State expected) {
        add("chrono après " + what, m -> {
            SpeedrunTimer.State state = SpeedrunClient.timer().state();
            if (state != expected && ticks == 20 * 5) {
                net.xpack.companion.core.Config c = XPackClient.core().config();
                fail("speedrun : " + what + " → chrono " + state + " (attendu " + expected + ") ; " + lastPress + ", option=" + c.speedrunEnabled
                        + ", mode=" + c.speedrunMode + ", départ=" + c.speedrunStartKey + ", pause=" + c.speedrunToggleKey + ", raz=" + c.speedrunResetKey);
                return true;
            }
            if (state != expected) return false;
            pass("speedrun : " + what + " → chrono " + state);
            return true;
        });
    }

    private static void pass(String message) {
        ok++;
        SmokeTest.log("entrée OK : " + message);
    }

    private static void fail(String message) {
        failed++;
        SmokeTest.log("FAIL entrée : " + message);
    }

    private static String name(Object o) {
        return o == null ? "aucun" : o.getClass().getName();
    }

    private static String chatValue(Minecraft mc) {
        Screen s = Screens.current(mc);
        if (!(s instanceof ChatScreen)) return "(chat fermé : " + name(s) + ")";
        for (GuiEventListener child : s.children()) {
            if (child instanceof EditBox) return ((EditBox) child).getValue();
        }
        return "(pas de champ)";
    }

    private static AbstractWidget button(Screen screen, String label) {
        if (screen == null) return null;
        for (GuiEventListener child : screen.children()) {
            if (child instanceof AbstractWidget && label.equals(((AbstractWidget) child).getMessage().getString())) return (AbstractWidget) child;
        }
        return null;
    }

    private static void click(Minecraft mc, AbstractWidget w) {
        int[] p = windowPoint(mc, Widgets.x(w) + w.getWidth() / 2.0, Widgets.y(w) + w.getHeight() / 2.0);
        xdo("mousemove", String.valueOf(p[0]), String.valueOf(p[1]));
        xdo("click", "1");
    }

    /** Point de l'interface (coordonnées mises à l'échelle) → point de l'écran X. */
    private static int[] windowPoint(Minecraft mc, double guiX, double guiY) {
        double scale = Compat.guiScale(mc);
        return new int[] {mc.getWindow().getX() + (int) Math.round(guiX * scale), mc.getWindow().getY() + (int) Math.round(guiY * scale)};
    }

    /**
     * Tape un texte touche par touche ({@code xdotool key}) : {@code xdotool type} réécrit la table du clavier X le temps de
     * taper, et la touche T ne répondait plus ensuite dans le jeu (GLFW garde sa table du démarrage).
     */
    private static void typeText(String text) {
        List<String> keys = new ArrayList<>();
        keys.add("key");
        keys.add("--delay");
        keys.add("30");
        for (char c : text.toCharArray()) keys.add(c == ' ' ? "space" : c == '/' ? "slash" : String.valueOf(c));
        xdo(keys.toArray(new String[0]));
    }

    /** Dépose un ordre pour le relais et attend son résultat (6 s au plus). Vrai si {@code xdotool} a réussi. */
    private static boolean xdo(String... args) {
        int n = ++orders;
        Path part = Paths.get(FOLDER, n + ".ordre.part");
        Path done = Paths.get(FOLDER, n + ".fait");
        try {
            Files.write(part, (String.join("\n", args) + "\n").getBytes(StandardCharsets.UTF_8));
            Files.move(part, Paths.get(FOLDER, n + ".ordre")); // d'un coup : le relais ne lit jamais un ordre incomplet
            long limit = System.currentTimeMillis() + 6000;
            while (!Files.exists(done)) {
                if (System.currentTimeMillis() > limit) {
                    fail("relais des entrées : pas de réponse");
                    return false;
                }
                Thread.sleep(5);
            }
            return "0".equals(new String(Files.readAllBytes(done), StandardCharsets.UTF_8).trim());
        } catch (IOException e) {
            fail("relais des entrées : " + e);
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private static boolean modMenuLoaded() {
        try {
            Class.forName("com.terraformersmc.modmenu.ModMenu");
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    /** Ce que Mod Menu ouvre pour le bouton de réglages d'XPack (son API publique, par réflexion : Mod Menu est facultatif). */
    private static Screen modMenuConfigScreen(Screen parent) {
        try {
            Object s = Class.forName("com.terraformersmc.modmenu.ModMenu").getMethod("getConfigScreen", String.class, Screen.class).invoke(null, "xpack", parent);
            return (Screen) s;
        } catch (ReflectiveOperationException | LinkageError | ClassCastException e) {
            fail("Mod Menu : getConfigScreen lève " + e);
            return null;
        }
    }
}
