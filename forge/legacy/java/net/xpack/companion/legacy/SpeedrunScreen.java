package net.xpack.companion.legacy;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.resources.I18n;
import net.xpack.companion.core.J8;
import net.xpack.companion.core.SpeedrunMode;
import net.xpack.companion.core.SpeedrunPresets;
import net.xpack.companion.core.SpeedrunTimer;
import net.xpack.companion.core.XPackCore;
import org.lwjgl.input.Keyboard;

/**
 * Écran du speedrun libre (#47), ouvert par {@code /xpack speedrun} ou « Speedrun… » des réglages : même contenu que
 * les versions récentes (activer, mode, affichage, chrono et ses boutons, touches, préréglage, étapes, export).
 * Mise en page pour la fenêtre 427x240 d'interface : colonne de gauche (activation, mode, chrono, touches), colonne de
 * droite (préréglage, 7 étapes, export), puis « Position de l'affichage » et « Terminé » sur la dernière ligne ;
 * l'astuce du bas est à {@code height - 42}. Les noms d'étapes s'enregistrent à la fermeture.
 */
public final class SpeedrunScreen extends LegacyGuiScreen {
    private static final int ENABLE = 1, MODE = 2, HUD = 3, TOGGLE = 4, SPLIT = 5, STOP = 6, RESET = 7, PRESET = 8, EXPORT = 9, HUD_OPEN = 10, DONE = 11, KEY = 20 /* 20 à 24 */;
    private static final int MAX_STEPS = 7;
    private static final String[] KEY_LABELS = {"xpack.speedrun.key.toggle", "xpack.speedrun.key.split", "xpack.speedrun.key.stop", "xpack.speedrun.key.reset", "xpack.speedrun.key.start"};

    private final GuiScreen parent;
    private final List<GuiTextField> stepBoxes = new ArrayList<>();
    private GuiButton toggleButton;
    private GuiButton exportButton;
    private GuiButton presetButton;
    private String preset = SpeedrunPresets.CUSTOM;
    /** Vrai pendant le remplissage des cases par un préréglage : ce n'est pas une saisie du joueur. */
    private boolean filling;
    /** Touche en cours de réglage (0 à 4), ou -1. */
    private int capturing = -1;

    public SpeedrunScreen(GuiScreen parent) {
        this.parent = parent;
    }

    private static String toggleLabel(SpeedrunTimer timer) {
        return Lang.tr(timer.state() == SpeedrunTimer.State.RUNNING ? "xpack.speedrun.pause.button" : timer.state() == SpeedrunTimer.State.PAUSED ? "xpack.speedrun.resume.button" : "xpack.speedrun.start.button");
    }

    private String presetLabel() {
        return fit(Lang.tr("xpack.speedrun.preset", SpeedrunLegacy.presetName(preset)), 150);
    }

    private String fit(String text, int buttonWidth) {
        return font().getStringWidth(text) <= buttonWidth - 6 ? text : font().trimStringToWidth(text, buttonWidth - 6 - font().getStringWidth("…")) + "…";
    }

    private String keyLabel(XPackCore core, int slot) {
        String key = capturing == slot ? Lang.tr("xpack.speedrun.key.press") : SpeedrunLegacy.keyName(core.config(), slot);
        return fit(Lang.tr(KEY_LABELS[slot], key), 150);
    }

    @Override
    public void initGui() {
        buttonList.clear();
        stepBoxes.clear();
        XPackCore core = Platform.core();
        if (core == null) {
            buttonList.add(new GuiButton(DONE, width / 2 - 100, height / 2, 200, 20, I18n.format("gui.done")));
            return;
        }
        SpeedrunLegacy.load(core);
        SpeedrunTimer timer = SpeedrunLegacy.timer();
        boolean enabled = core.config().speedrunEnabled;
        int left = width / 2 - 155;
        int right = width / 2 + 5;
        SpeedrunMode mode = SpeedrunMode.parse(core.config().speedrunMode);

        buttonList.add(new GuiButton(ENABLE, left, 22, 150, 18, Lang.tr(enabled ? "xpack.speedrun.enable.on" : "xpack.speedrun.enable.off")));
        buttonList.add(new GuiButton(MODE, left, 42, 100, 18, fit(Lang.tr("xpack.speedrun.mode." + mode.id), 100)));
        buttonList.add(new GuiButton(HUD, left + 104, 42, 46, 18, (core.config().speedrunHud ? "§a" : "§c") + fit(Lang.tr("xpack.speedrun.hud"), 46)));
        toggleButton = new GuiButton(TOGGLE, left, 86, 36, 18, fit(toggleLabel(timer), 36));
        buttonList.add(toggleButton);
        buttonList.add(new GuiButton(SPLIT, left + 38, 86, 36, 18, fit(Lang.tr("xpack.speedrun.split.button"), 36)));
        buttonList.add(new GuiButton(STOP, left + 76, 86, 36, 18, fit(Lang.tr("xpack.speedrun.stop.button"), 36)));
        buttonList.add(new GuiButton(RESET, left + 114, 86, 36, 18, fit(Lang.tr("xpack.speedrun.reset.button"), 36)));

        // Touches : départ seulement s'il est manuel, fin seulement si elle est manuelle ; pause, étape et remise à zéro toujours.
        int y = 108;
        for (int slot : new int[] {4, 0, 1, 2, 3}) {
            if (slot == 4 && mode.startAuto()) continue;
            if (slot == 2 && mode.endAuto()) continue;
            buttonList.add(new GuiButton(KEY + slot, left, y, 150, 16, keyLabel(core, slot)));
            y += 17;
        }

        String saved = core.config().speedrunPreset;
        preset = SpeedrunPresets.ids().contains(saved) ? saved : SpeedrunPresets.CUSTOM;
        presetButton = new GuiButton(PRESET, right, 22, 150, 18, presetLabel());
        buttonList.add(presetButton);
        List<String> steps = core.config().speedrunSteps == null ? new ArrayList<String>() : core.config().speedrunSteps;
        for (int i = 0; i < MAX_STEPS; i++) {
            GuiTextField box = Platform.newTextField(font(), right, 42 + i * 17, 150, 16);
            box.setMaxStringLength(32);
            if (i < steps.size()) box.setText(steps.get(i));
            stepBoxes.add(box);
        }
        exportButton = new GuiButton(EXPORT, right, 164, 150, 18, Lang.tr("xpack.speedrun.export.button"));
        exportButton.enabled = timer.state() == SpeedrunTimer.State.FINISHED;
        buttonList.add(exportButton);
        buttonList.add(new GuiButton(HUD_OPEN, left, height - 28, 150, 20, fit(Lang.tr("xpack.speedrun.hud.open"), 150)));
        buttonList.add(new GuiButton(DONE, right, height - 28, 150, 20, I18n.format("gui.done")));
        // Désactivé : tout est visible mais grisé, sauf le bouton d'activation et « Terminé ».
        if (!enabled) {
            for (Object o : buttonList) {
                GuiButton b = (GuiButton) o;
                if (b.id != ENABLE && b.id != DONE) b.enabled = false;
            }
        }
    }

    /** Enregistre les noms d'étapes saisis (cases vides ignorées). */
    private void collectSteps(XPackCore core) {
        List<String> steps = new ArrayList<>();
        for (GuiTextField box : stepBoxes) {
            String v = J8.strip(box.getText());
            if (!v.isEmpty()) steps.add(v);
        }
        SpeedrunLegacy.applySteps(core, steps, preset);
    }

    private void cyclePreset() {
        List<String> ids = new ArrayList<>(SpeedrunPresets.ids());
        preset = ids.get((ids.indexOf(preset) + 1) % ids.size());
        SpeedrunPresets.Preset p = SpeedrunPresets.find(preset);
        if (p != null) {
            List<String> names = new ArrayList<>();
            for (SpeedrunPresets.Step s : p.steps) names.add(Lang.tr("xpack.speedrun.step." + s.id));
            for (int i = 0; i < stepBoxes.size(); i++) stepBoxes.get(i).setText(i < names.size() ? names.get(i) : "");
        }
        presetButton.displayString = presetLabel();
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        XPackCore core = Platform.core();
        if (core == null || button.id == DONE) {
            if (core != null) collectSteps(core);
            mc.displayGuiScreen(parent);
            return;
        }
        if (button.id >= KEY && button.id < KEY + 5) {
            capturing = button.id - KEY;
            button.displayString = keyLabel(core, capturing);
            return;
        }
        switch (button.id) {
            case ENABLE:
                collectSteps(core);
                core.config().speedrunEnabled = !core.config().speedrunEnabled;
                core.saveConfig();
                // Option coupée en pleine run : le chrono s'arrête et la run est abandonnée.
                if (!core.config().speedrunEnabled) SpeedrunLegacy.abandon(core);
                initGui();
                break;
            case MODE:
                collectSteps(core);
                core.config().speedrunMode = SpeedrunMode.parse(core.config().speedrunMode).next().id;
                core.saveConfig();
                initGui();
                break;
            case HUD:
                core.config().speedrunHud = !core.config().speedrunHud;
                core.saveConfig();
                initGui();
                break;
            case TOGGLE:
                SpeedrunLegacy.toggle();
                break;
            case SPLIT:
                SpeedrunLegacy.split(core);
                break;
            case STOP:
                SpeedrunLegacy.stop(core);
                break;
            case RESET:
                SpeedrunLegacy.reset();
                break;
            case PRESET:
                cyclePreset();
                break;
            case EXPORT:
                SpeedrunLegacy.export(core);
                break;
            case HUD_OPEN:
                collectSteps(core);
                mc.displayGuiScreen(new SpeedrunHudScreen(this));
                break;
            default:
                break;
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        XPackCore core = Platform.core();
        if (capturing >= 0 && core != null) {
            if (keyCode != Keyboard.KEY_ESCAPE) SpeedrunLegacy.bindKey(core, capturing, keyCode); // Échap annule le réglage sans fermer l'écran
            capturing = -1;
            for (Object o : buttonList) {
                GuiButton b = (GuiButton) o;
                if (b.id >= KEY && b.id < KEY + 5) b.displayString = keyLabel(core, b.id - KEY);
            }
            return;
        }
        for (GuiTextField box : stepBoxes) {
            if (core != null && core.config().speedrunEnabled && box.textboxKeyTyped(typedChar, keyCode)) {
                if (!filling && !SpeedrunPresets.CUSTOM.equals(preset)) {
                    preset = SpeedrunPresets.CUSTOM; // une case modifiée à la main : plus un préréglage
                    presetButton.displayString = presetLabel();
                }
                return;
            }
        }
        if (keyCode == Keyboard.KEY_ESCAPE) {
            if (core != null) collectSteps(core);
            mc.displayGuiScreen(parent);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
        mouseClickedSuper(mouseX, mouseY, mouseButton);
        XPackCore core = Platform.core();
        if (core != null && core.config().speedrunEnabled) for (GuiTextField box : stepBoxes) box.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    public void updateScreen() {
        for (GuiTextField box : stepBoxes) box.updateCursorCounter();
        if (toggleButton != null) toggleButton.displayString = fit(toggleLabel(SpeedrunLegacy.timer()), 36);
        XPackCore core = Platform.core();
        if (exportButton != null && core != null) exportButton.enabled = core.config().speedrunEnabled && SpeedrunLegacy.timer().state() == SpeedrunTimer.State.FINISHED;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawCenteredString(font(), Lang.tr("xpack.speedrun.title"), width / 2, 8, 0xFFFFFF);
        super.drawScreen(mouseX, mouseY, partialTicks);
        XPackCore core = Platform.core();
        if (core == null) return;
        SpeedrunTimer timer = SpeedrunLegacy.timer();
        int left = width / 2 - 155;
        drawString(font(), "IGT " + SpeedrunTimer.format(timer.igtMs()), left, 64, 0xFFFFFF);
        drawString(font(), "RTA " + SpeedrunTimer.format(timer.rtaMs()), left, 74, 0xAAAAAA);
        if (timer.state() == SpeedrunTimer.State.LOST) drawString(font(), Fmt.RED + Lang.tr("xpack.speedrun.lostHud"), left + 90, 64, 0xFF5555);
        for (int i = 0; i < stepBoxes.size(); i++) {
            GuiTextField box = stepBoxes.get(i);
            box.drawTextBox();
            // Case vide : le numéro de l'étape en gris, comme l'indice des versions récentes.
            if (box.getText().isEmpty() && !box.isFocused()) drawString(font(), Lang.tr("xpack.speedrun.step", i + 1), Platform.textX(box) + 4, Platform.textY(box) + 4, 0x707070);
        }
        if (!core.config().speedrunEnabled) drawCenteredString(font(), Lang.tr("xpack.speedrun.disabledHint"), width / 2, height - 42, 0xFFAA00);
    }

    @Override
    public void onGuiClosed() {
        XPackCore core = Platform.core();
        if (core != null) collectSteps(core);
    }
}
