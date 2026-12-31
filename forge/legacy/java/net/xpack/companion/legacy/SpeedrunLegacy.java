package net.xpack.companion.legacy;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.xpack.companion.core.Config;
import net.xpack.companion.core.J8;
import net.xpack.companion.core.SpeedrunExport;
import net.xpack.companion.core.SpeedrunHud;
import net.xpack.companion.core.SpeedrunMode;
import net.xpack.companion.core.SpeedrunPresets;
import net.xpack.companion.core.SpeedrunTimer;
import net.xpack.companion.core.XLog;
import net.xpack.companion.core.XPackCore;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

/**
 * Speedrun libre (#47) en 1.12.2 et 1.7.10 : touches, chrono des ticks de jeu, sauvegarde toutes les 30 s et
 * affichage à l'écran. Même rôle que {@code SpeedrunClient} des versions récentes ; la logique est dans
 * {@link SpeedrunTimer} (commune, testée sans Minecraft). Désactivé par défaut : ni chrono, ni touche, ni HUD tant que
 * le joueur n'a pas activé l'option. Export seulement : rien n'est envoyé, aucune clé speedrun.com.
 * Ce code ne touche pas à l'API du jeu : chaque port lui passe les données du tick ({@link #tick}).
 */
public final class SpeedrunLegacy {
    private static final int LINE = 10;
    private static final int GREY = 0xAAAAAA;
    private static final int WHITE = 0xFFFFFF;
    private static final int GREEN = 0x55FF55;
    private static final int RED = 0xFF5555;
    /** Intervalle de la sauvegarde périodique : une fermeture brutale du jeu ne perd que ce laps de temps. */
    public static final long SNAPSHOT_EVERY_MS = 30_000L;

    private static final SpeedrunTimer TIMER = new SpeedrunTimer(System::currentTimeMillis);

    static {
        TIMER.setStepNames(n -> Lang.tr("xpack.speedrun.step", n)); // dans la langue du jeu
    }
    /** Touches maintenues au tick précédent : une pression ne compte qu'une fois. */
    private static final boolean[] HELD = new boolean[5];
    /** Pavé numérique par défaut : 0 départ, 1 pause, 2 étape, 3 fin, 4 remise à zéro (même ordre que les versions récentes). */
    private static final int[] DEFAULT_DIGIT = {0, 1, 2, 3, 4};
    private static boolean loaded;
    private static boolean inCredits;
    private static long lastSnapshotAt = System.currentTimeMillis();
    private static final ExecutorService WRITER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "xpack-speedrun-save");
        t.setDaemon(true);
        return t;
    });
    private static volatile Future<?> pendingWrite;
    private static boolean snapshotWritten;

    private SpeedrunLegacy() {}

    public static SpeedrunTimer timer() {
        return TIMER;
    }

    static void load(XPackCore core) {
        if (loaded) return;
        loaded = true;
        TIMER.setSteps(core.config().speedrunSteps == null ? new ArrayList<String>() : core.config().speedrunSteps);
        TIMER.setBest(core.config().speedrunBest);
    }

    // ------------------------------------------------------------------ touches

    /** Code LWJGL d'une touche réglée par son nom (« key.keyboard.keypad.1 », « key.keyboard.x »), ou le pavé numérique par défaut. */
    static int keyCode(String name, int slot) {
        int fallback = Keyboard.getKeyIndex("NUMPAD" + DEFAULT_DIGIT[slot]);
        if (name == null || !name.startsWith("key.keyboard.")) return fallback;
        String rest = name.substring("key.keyboard.".length());
        String lwjgl = rest.startsWith("keypad.") ? "NUMPAD" + rest.substring("keypad.".length()) : rest.replace('.', '_').toUpperCase(Locale.ROOT);
        int code = Keyboard.getKeyIndex(lwjgl);
        return code == Keyboard.KEY_NONE ? fallback : code;
    }

    /** Nom de configuration d'une touche LWJGL, au format commun avec les versions récentes. */
    static String keyConfigName(int code) {
        String n = Keyboard.getKeyName(code);
        if (n.startsWith("NUMPAD")) return "key.keyboard.keypad." + n.substring("NUMPAD".length());
        return "key.keyboard." + n.toLowerCase(Locale.ROOT).replace('_', '.');
    }

    private static String keyOf(Config c, int slot) {
        return slot == 0 ? c.speedrunToggleKey : slot == 1 ? c.speedrunSplitKey : slot == 2 ? c.speedrunStopKey : slot == 3 ? c.speedrunResetKey : c.speedrunStartKey;
    }

    /** Nom lisible de la touche réglée pour une action (0 pause, 1 étape, 2 fin, 3 remise à zéro, 4 départ). */
    static String keyName(Config c, int slot) {
        // Les actions 0 à 3 ont par défaut les chiffres 1 à 4, le départ le 0.
        return Keyboard.getKeyName(keyCode(keyOf(c, slot), slot == 4 ? 0 : slot + 1));
    }

    private static int code(Config c, int slot) {
        return keyCode(keyOf(c, slot), slot == 4 ? 0 : slot + 1);
    }

    static void bindKey(XPackCore core, int slot, int keyCode) {
        Config c = core.config();
        String name = keyConfigName(keyCode);
        if (slot == 0) c.speedrunToggleKey = name;
        else if (slot == 1) c.speedrunSplitKey = name;
        else if (slot == 2) c.speedrunStopKey = name;
        else if (slot == 3) c.speedrunResetKey = name;
        else c.speedrunStartKey = name;
        core.saveConfig();
    }

    private static boolean pressedOnce(int slot, int keyCode) {
        boolean down = keyCode != Keyboard.KEY_NONE && Keyboard.isKeyDown(keyCode);
        boolean fresh = down && !HELD[slot];
        HELD[slot] = down;
        return fresh;
    }

    // ------------------------------------------------------------------ tick

    /**
     * Une fois par tick client. {@code loading} : écran de chargement du terrain (jamais compté) ; {@code paused} :
     * partie solo figée par un menu ; {@code screenOpen} : un écran (chat, menu, inventaire) bloque les touches ;
     * {@code credits} : écran des crédits (fin automatique). Les touches ne comptent qu'en jeu, sans écran ouvert.
     */
    public static void tick(XPackCore core, boolean inWorld, boolean paused, boolean loading, boolean screenOpen, boolean credits,
                            double x, double y, double z, String dimension) {
        if (core == null) return;
        load(core);
        if (!inWorld || !core.config().speedrunEnabled) return; // désactivé par défaut : aucune touche, aucun chrono
        if (credits && !inCredits) onCredits(core);
        inCredits = credits;
        if (!paused && !loading) {
            TIMER.gameTick();
            boolean wasExitPaused = TIMER.isExitPaused();
            if (TIMER.watchMovement(x, y, z, dimension)) LegacyUi.say(Lang.tr("xpack.speedrun.lost"));
            else if (wasExitPaused && TIMER.isRunning()) LegacyUi.say(Lang.tr("xpack.speedrun.resumed"));
        }
        saveSnapshotIfDue(core);
        Config c = core.config();
        SpeedrunMode mode = SpeedrunMode.parse(c.speedrunMode);
        // Départ automatique : l'apparition dans un monde neuf (en solo), même si un écran est ouvert.
        if (core.takeFreshSpawn() && mode.startAuto() && !TIMER.isRunning() && TIMER.state() != SpeedrunTimer.State.PAUSED) start();
        if (screenOpen) {
            Arrays.fill(HELD, true); // une touche tenue en sortant d'un écran ne déclenche rien
            return;
        }
        if (pressedOnce(0, code(c, 0))) pauseResume(x, y, z, dimension);
        if (pressedOnce(1, code(c, 1))) split(core);
        if (pressedOnce(2, code(c, 2)) && !mode.endAuto()) stop(core);
        if (pressedOnce(3, code(c, 3))) reset();
        if (pressedOnce(4, code(c, 4)) && !mode.startAuto()) start();
    }

    // ------------------------------------------------------------------ actions (touches et écran)

    static void toggle() {
        boolean wasIdle = !TIMER.isRunning() && TIMER.state() != SpeedrunTimer.State.PAUSED;
        TIMER.toggle();
        LegacyUi.say(Lang.tr(wasIdle ? "xpack.speedrun.started" : TIMER.isRunning() ? "xpack.speedrun.resumed" : "xpack.speedrun.paused"));
    }

    static void start() {
        if (TIMER.isRunning() || TIMER.state() == SpeedrunTimer.State.PAUSED) return;
        TIMER.start();
        LegacyUi.say(Lang.tr("xpack.speedrun.started"));
    }

    private static void pauseResume(double x, double y, double z, String dimension) {
        if (!TIMER.isRunning() && TIMER.state() != SpeedrunTimer.State.PAUSED) return;
        toggle();
        TIMER.watchMovement(x, y, z, dimension); // point de départ de la pause
    }

    private static void onCredits(XPackCore core) {
        if (SpeedrunMode.parse(core.config().speedrunMode).endAuto()) stop(core);
    }

    static void split(XPackCore core) {
        SpeedrunTimer.Split s = TIMER.split();
        if (s == null) return;
        LegacyUi.say(Lang.tr("xpack.speedrun.split", s.name, SpeedrunTimer.format(s.igtTicks * 50)));
        if (TIMER.state() == SpeedrunTimer.State.FINISHED) finished(core);
    }

    static void stop(XPackCore core) {
        if (!TIMER.isRunning() && TIMER.state() != SpeedrunTimer.State.PAUSED) return;
        TIMER.stop();
        finished(core);
    }

    static void reset() {
        if (!TIMER.isActive()) return;
        TIMER.reset();
        LegacyUi.say(Lang.tr("xpack.speedrun.reset"));
    }

    /** Option coupée : chrono libre remis à zéro et run classée abandonnée, avec un seul message. */
    static void abandon(XPackCore core) {
        boolean timer = TIMER.isActive();
        if (timer) TIMER.reset();
        boolean ranked = core.abandonRankedRun();
        if (timer || ranked) LegacyUi.say(Lang.tr("xpack.speedrun.abandoned"));
    }

    private static void finished(XPackCore core) {
        LegacyUi.say(Lang.tr("xpack.speedrun.finished", SpeedrunTimer.format(TIMER.igtMs()), SpeedrunTimer.format(TIMER.rtaMs())));
        List<Long> best = TIMER.newBest();
        if (best != null) {
            core.config().speedrunBest = new ArrayList<>(best);
            core.saveConfig();
            TIMER.setBest(best);
            LegacyUi.say(Lang.tr("xpack.speedrun.newBest"));
        }
    }

    /**
     * Nouvelle liste d'étapes : le meilleur temps ne se compare plus qu'à la même liste, il repart donc de zéro si
     * elle change.
     */
    static void applySteps(XPackCore core, List<String> steps, String preset) {
        Config c = core.config();
        if (steps.equals(c.speedrunSteps) && preset.equals(c.speedrunPreset)) return;
        c.speedrunPreset = preset;
        if (!steps.equals(c.speedrunSteps)) {
            c.speedrunSteps = new ArrayList<>(steps);
            c.speedrunBest = new ArrayList<>();
            TIMER.setSteps(steps);
            TIMER.setBest(c.speedrunBest);
        }
        core.saveConfig();
    }

    /** Nom d'un préréglage tel que l'écran et l'export l'affichent (les catégories de modpack ne sont pas lues ici : aucune requête). */
    static String presetName(String preset) {
        if (preset != null && SpeedrunPresets.find(preset) != null) return Lang.tr("xpack.speedrun.preset." + preset);
        return Lang.tr("xpack.speedrun.preset.custom");
    }

    /** Exporte le chrono terminé (JSON, CSV, LiveSplit, texte) dans le dossier xpack-speedrun et copie le texte pour speedrun.com. */
    static void export(XPackCore core) {
        SpeedrunExport.Run run = SpeedrunExport.from(TIMER, presetName(core.config().speedrunPreset), Platform.MC_VERSION, "forge", exportPack(), System.currentTimeMillis());
        if (run == null) {
            LegacyUi.say(Lang.tr("xpack.speedrun.export.notFinished"));
            return;
        }
        try {
            Path dir = Platform.gameDir().resolve("xpack-speedrun");
            SpeedrunExport.write(dir, run);
            GuiScreen.setClipboardString(SpeedrunExport.text(run));
            LegacyUi.say(Lang.tr("xpack.speedrun.export.done") + " " + dir.toAbsolutePath());
        } catch (IOException e) {
            XLog.warn("export du chrono non écrit", e);
            LegacyUi.say(Lang.tr("xpack.speedrun.export.failed", e.getMessage()));
        }
    }

    private static String exportPack() {
        net.xpack.companion.core.ModpackDetector.ModpackInfo m = net.xpack.companion.core.ModpackDetector.detect(Platform.gameDir(), Platform.modIds());
        return m == null || m.name() == null ? "" : m.name();
    }

    // ------------------------------------------------------------------ un chrono par monde, sauvegarde périodique

    private static Path worldFile(String worldId) {
        return Platform.gameDir().resolve("xpack-speedrun").resolve("worlds").resolve(worldId.replaceAll("[^A-Za-z0-9._-]", "_") + ".json");
    }

    /** Quitter le monde : le chrono en cours passe en pause et reste lié à ce monde. À appeler avant {@code core.onLeaveWorld()}. */
    public static void onLeaveWorld(XPackCore core) {
        String id = core.worldId();
        if (!core.config().speedrunEnabled || id == null) return;
        Path file = worldFile(id);
        try {
            if (!TIMER.isActive()) {
                awaitPendingWrite();
                Files.deleteIfExists(file); // chrono remis à zéro : pas de vieux chrono à retrouver
                return;
            }
            TIMER.pauseForExit();
            writeSnapshot(file, TIMER.toJson().toString(), true);
        } catch (IOException e) {
            XLog.warn("chrono non enregistré", e);
        }
    }

    /** Ouvrir un monde : son chrono, s'il en avait un, est retrouvé en pause ; il repart au premier déplacement (chargement jamais compté). */
    public static void onJoinWorld(XPackCore core) {
        if (!core.config().speedrunEnabled) return;
        load(core);
        TIMER.reset();
        inCredits = false;
        String id = core.worldId();
        if (id == null) return;
        try {
            Path file = worldFile(id);
            if (!Files.exists(file) || !TIMER.restore(J8.parseJson(J8.readString(file, StandardCharsets.UTF_8)).getAsJsonObject())) return;
        } catch (IOException | RuntimeException e) {
            XLog.warn("chrono sauvegardé illisible, remis à zéro", e);
            TIMER.reset();
            return;
        }
        if (TIMER.state() != SpeedrunTimer.State.PAUSED) return; // terminé ou perdu : affiché tel quel
        LegacyUi.say(Lang.tr("xpack.speedrun.rejoined"));
    }

    private static void saveSnapshotIfDue(XPackCore core) {
        long now = System.currentTimeMillis();
        if (now - lastSnapshotAt < SNAPSHOT_EVERY_MS) return;
        lastSnapshotAt = now;
        String id = core.worldId();
        if (id == null || (!TIMER.isActive() && !snapshotWritten)) return;
        Future<?> previous = pendingWrite;
        if (previous != null && !previous.isDone()) return;
        Path file = worldFile(id);
        boolean active = TIMER.isActive();
        String json = active ? TIMER.toJson().toString() : null;
        snapshotWritten = active;
        pendingWrite = WRITER.submit(() -> {
            try {
                if (json == null) Files.deleteIfExists(file);
                else writeSnapshot(file, json, false);
            } catch (IOException | RuntimeException e) {
                XLog.warn("chrono non sauvegardé (périodique)", e);
            }
        });
    }

    private static void awaitPendingWrite() {
        Future<?> f = pendingWrite;
        if (f == null) return;
        try {
            f.get(3, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (java.util.concurrent.ExecutionException | java.util.concurrent.TimeoutException e) {
            // tant pis : l'écriture finale suivra
        }
    }

    /** Écrit le fichier d'un coup (temporaire puis renommage) : une coupure en plein envoi ne laisse pas un JSON tronqué. */
    private static void writeSnapshot(Path file, String json, boolean waitForPending) throws IOException {
        if (waitForPending) awaitPendingWrite();
        synchronized (WRITER) {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            J8.writeString(tmp, json, StandardCharsets.UTF_8);
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

    // ------------------------------------------------------------------ affichage

    /** Une ligne de l'affichage : texte, position dans le cadre (à l'échelle 100 %) et couleur. */
    private static final class HudLine {
        final String text;
        final int x;
        final int y;
        final int color;

        HudLine(String text, int x, int y, int color) {
            this.text = text;
            this.x = x;
            this.y = y;
            this.color = color;
        }
    }

    private static final class HudLines {
        final List<HudLine> lines = new ArrayList<>();
        int width;
        int height;

        void add(FontRenderer font, String text, int x, int y, int color) {
            lines.add(new HudLine(text, x, y, color));
            width = Math.max(width, x + font.getStringWidth(text));
            height = Math.max(height, y + LINE);
        }
    }

    /** Chrono, puis étapes avec l'écart au meilleur temps. */
    private static HudLines liveLines(XPackCore core, FontRenderer font) {
        HudLines out = new HudLines();
        int y = 0;
        net.xpack.companion.core.RankedRun run = core.rankedRun();
        if (run != null) {
            int color = run.isActive() ? 0xFFAA00 : run.state == net.xpack.companion.core.RankedRun.State.FINISHED ? GREEN : RED;
            out.add(font, Lang.tr("xpack.speedrun.ranked.hud") + "  IGT " + SpeedrunTimer.format(core.rankedIgtTicks() * 50), 0, y, color);
            y += LINE + 4;
        }
        if (!TIMER.isActive()) return out;
        int color = TIMER.state() == SpeedrunTimer.State.PAUSED ? GREY : WHITE;
        out.add(font, "IGT " + SpeedrunTimer.format(TIMER.igtMs()), 0, y, color);
        out.add(font, "RTA " + SpeedrunTimer.format(TIMER.rtaMs()), 0, y + LINE, GREY);
        y += LINE * 2 + 2;
        if (TIMER.state() == SpeedrunTimer.State.PAUSED) {
            out.add(font, Fmt.YELLOW + Lang.tr("xpack.speedrun.pausedHud"), 0, y, WHITE);
            y += LINE;
        }
        if (TIMER.state() == SpeedrunTimer.State.LOST) {
            out.add(font, Fmt.RED + Lang.tr("xpack.speedrun.lostHud"), 0, y, WHITE);
            y += LINE;
        }
        List<SpeedrunTimer.Split> splits = TIMER.splits();
        int from = Math.max(0, splits.size() - 6); // les 6 dernières étapes suffisent à l'écran
        for (int i = from; i < splits.size(); i++) {
            SpeedrunTimer.Split s = splits.get(i);
            String line = s.name + "  " + SpeedrunTimer.format(s.igtTicks * 50);
            Long delta = TIMER.deltaTicks(i);
            out.add(font, line, 0, y, GREY);
            if (delta != null) {
                String d = (delta <= 0 ? "-" : "+") + SpeedrunTimer.format(Math.abs(delta) * 50).replaceFirst("^00:", "");
                out.add(font, d, font.getStringWidth(line) + 6, y, delta <= 0 ? GREEN : RED);
            }
            y += LINE;
        }
        String next = TIMER.nextStep();
        if (next != null && TIMER.state() != SpeedrunTimer.State.FINISHED) out.add(font, "> " + next, 0, y, WHITE);
        return out;
    }

    /** Exemple fixe pour l'écran de placement : le même dessin que le vrai chrono. */
    private static HudLines sampleLines(FontRenderer font) {
        HudLines out = new HudLines();
        out.add(font, "IGT 00:12:34.500", 0, 0, WHITE);
        out.add(font, "RTA 00:12:40.100", 0, LINE, GREY);
        int y = LINE * 2 + 2;
        out.add(font, "Nether  00:05:10.000", 0, y, GREY);
        out.add(font, "-0:03", font.getStringWidth("Nether  00:05:10.000") + 6, y, GREEN);
        out.add(font, "> " + Lang.tr("xpack.speedrun.step.end"), 0, y + LINE, WHITE);
        return out;
    }

    private static void draw(Config config, HudLines hud, FontRenderer font, int screenW, int screenH) {
        if (hud.lines.isEmpty()) return;
        int scale = SpeedrunHud.scale(config);
        int[] at = SpeedrunHud.origin(SpeedrunHud.anchor(config), screenW, screenH, hud.width, hud.height, scale, SpeedrunHud.offsetX(config), SpeedrunHud.offsetY(config));
        float s = scale / 100f;
        GL11.glPushMatrix();
        GL11.glTranslatef(at[0], at[1], 0f);
        GL11.glScalef(s, s, 1f);
        for (HudLine l : hud.lines) font.drawStringWithShadow(l.text, l.x, l.y, l.color);
        GL11.glPopMatrix();
        GL11.glColor4f(1f, 1f, 1f, 1f);
    }

    /** Dessiné sur le jeu (événement de rendu du port) ; rien sans l'option, ni avec l'interface masquée (F1). */
    public static void render(XPackCore core, FontRenderer font, int screenW, int screenH, boolean hideGui) {
        if (core == null || !core.config().speedrunEnabled || !core.config().speedrunHud || hideGui) return;
        draw(core.config(), liveLines(core, font), font, screenW, screenH);
    }

    /** Aperçu pour l'écran de placement : visible même chronomètre arrêté ou HUD coupé. */
    static void renderPreview(XPackCore core, FontRenderer font, int screenW, int screenH) {
        draw(core.config(), sampleLines(font), font, screenW, screenH);
    }
}
