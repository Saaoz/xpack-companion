package net.xpack.companion.legacy;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.xpack.companion.core.Config;
import net.xpack.companion.core.SpeedrunHud;
import net.xpack.companion.core.XPackCore;
import org.lwjgl.input.Keyboard;

/**
 * Place et taille de l'affichage du chrono (#47), ouvert depuis l'écran du speedrun. Un exemple de chrono est dessiné
 * à l'endroit choisi, avec le même code que le vrai : ce qu'on voit ici est ce qu'on aura en jeu.
 */
public final class SpeedrunHudScreen extends LegacyGuiScreen {
    private static final int ANCHOR = 1, SCALE = 2, OFFSET_X = 3, OFFSET_Y = 4, RESET = 5, DONE = 6;
    private final GuiScreen parent;

    public SpeedrunHudScreen(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void initGui() {
        buttonList.clear();
        XPackCore core = Platform.core();
        if (core == null) {
            buttonList.add(new GuiButton(DONE, width / 2 - 100, height / 2, 200, 20, I18n.format("gui.done")));
            return;
        }
        Config c = core.config();
        int x = width / 2 - 100;
        int y = height / 2 - 30;
        buttonList.add(new GuiButton(ANCHOR, x, y, 200, 20, Lang.tr("xpack.speedrun.hud.anchor", Lang.tr("xpack.speedrun.hud.anchor." + SpeedrunHud.anchor(c).id))));
        buttonList.add(new GuiButton(SCALE, x, y + 22, 200, 20, Lang.tr("xpack.speedrun.hud.scale", SpeedrunHud.scale(c) + " %")));
        buttonList.add(new GuiButton(OFFSET_X, x, y + 44, 200, 20, Lang.tr("xpack.speedrun.hud.offsetX", SpeedrunHud.offsetX(c))));
        buttonList.add(new GuiButton(OFFSET_Y, x, y + 66, 200, 20, Lang.tr("xpack.speedrun.hud.offsetY", SpeedrunHud.offsetY(c))));
        buttonList.add(new GuiButton(RESET, x, height - 28, 98, 20, Lang.tr("xpack.speedrun.hud.reset")));
        buttonList.add(new GuiButton(DONE, x + 102, height - 28, 98, 20, I18n.format("gui.done")));
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        XPackCore core = Platform.core();
        if (core == null || button.id == DONE) {
            mc.displayGuiScreen(parent);
            return;
        }
        Config c = core.config();
        switch (button.id) {
            case ANCHOR:
                c.speedrunHudAnchor = SpeedrunHud.anchor(c).next().id;
                break;
            case SCALE:
                c.speedrunHudScale = SpeedrunHud.nextScale(SpeedrunHud.scale(c));
                break;
            case OFFSET_X:
                c.speedrunHudOffsetX = SpeedrunHud.nextOffset(SpeedrunHud.offsetX(c));
                break;
            case OFFSET_Y:
                c.speedrunHudOffsetY = SpeedrunHud.nextOffset(SpeedrunHud.offsetY(c));
                break;
            case RESET:
                SpeedrunHud.reset(c);
                break;
            default:
                return;
        }
        core.saveConfig();
        initGui();
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) mc.displayGuiScreen(parent);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        super.drawScreen(mouseX, mouseY, partialTicks);
        drawCenteredString(font(), Lang.tr("xpack.speedrun.hud.title"), width / 2, 8, 0xFFFFFF);
        XPackCore core = Platform.core();
        if (core == null) return;
        drawCenteredString(font(), Lang.tr("xpack.speedrun.hud.hint"), width / 2, height / 2 - 44, 0xAAAAAA);
        SpeedrunLegacy.renderPreview(core, font(), width, height);
    }
}
