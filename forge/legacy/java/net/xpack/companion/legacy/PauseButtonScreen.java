package net.xpack.companion.legacy;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.xpack.companion.core.PauseButtonLayout;
import net.xpack.companion.core.XPackCore;
import org.lwjgl.input.Keyboard;

/**
 * Place du bloc XPack du menu pause (#78), ouvert depuis les réglages : même écran que celui des autres versions. Un
 * aperçu du menu pause montre le bloc (⚙ et badge), que la souris déplace une fois le bloc déverrouillé. Verrouillé à
 * chaque ouverture. Quatre coins prêts à l'emploi et « Réinitialiser » : boutons, ou touches 1 à 4 et R.
 */
public final class PauseButtonScreen extends LegacyGuiScreen {
    private static final int LOCK = 1, CORNER = 2 /* 2 à 5 */, RESET = 6, DONE = 7;
    private final GuiScreen parent;
    private boolean locked = true;
    private boolean dragging;
    private int grabX;
    private int grabY;
    private GuiButton lockButton;

    public PauseButtonScreen(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void initGui() {
        buttonList.clear();
        if (Platform.core() == null) {
            buttonList.add(new GuiButton(DONE, width / 2 - 100, height / 2, 200, 20, I18n.format("gui.done")));
            return;
        }
        int x = width / 2 - 102;
        int bottom = height - 28;
        lockButton = new GuiButton(LOCK, x, bottom - 72, 204, 20, lockLabel());
        buttonList.add(lockButton);
        PauseButtonLayout.Corner[] corners = PauseButtonLayout.Corner.values();
        for (int i = 0; i < corners.length; i++) {
            buttonList.add(new GuiButton(CORNER + i, x + (i % 2) * 104, bottom - 48 + (i / 2) * 24, 100, 20, Lang.tr("xpack.settings.position." + corners[i].id)));
        }
        buttonList.add(new GuiButton(RESET, x, bottom, 100, 20, Lang.tr("xpack.pausebutton.reset")));
        buttonList.add(new GuiButton(DONE, x + 104, bottom, 100, 20, I18n.format("gui.done")));
    }

    private String lockLabel() {
        return Lang.tr(locked ? "xpack.pausebutton.locked" : "xpack.pausebutton.unlocked");
    }

    private void preset(PauseButtonLayout.Corner corner) {
        XPackCore core = Platform.core();
        if (core == null) return;
        PauseButtonLayout.set(core.config(), PauseButtonLayout.preset(corner));
        core.saveConfig();
    }

    private void reset() {
        XPackCore core = Platform.core();
        if (core == null) return;
        PauseButtonLayout.reset(core.config());
        core.saveConfig();
    }

    /** Le bloc tel que le menu pause le montrera (sans bouton Équipe dans ces versions). */
    private PauseButtonLayout.Layout block() {
        XPackCore core = Platform.core();
        return PauseBlock.layout(core == null ? PauseButtonLayout.defaultPosition() : PauseButtonLayout.position(core.config()), width, height, false);
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == DONE) {
            mc.displayGuiScreen(parent);
        } else if (button.id == LOCK) {
            locked = !locked;
            dragging = false;
            lockButton.displayString = lockLabel();
        } else if (button.id == RESET) {
            reset();
        } else if (button.id >= CORNER && button.id < CORNER + 4) {
            preset(PauseButtonLayout.Corner.values()[button.id - CORNER]);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
        mouseClickedSuper(mouseX, mouseY, mouseButton);
        if (locked || mouseButton != 0 || Platform.core() == null) return;
        PauseButtonLayout.Layout l = block();
        if (!l.contains(mouseX, mouseY)) return;
        dragging = true;
        grabX = mouseX - l.x;
        grabY = mouseY - l.y;
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        XPackCore core = Platform.core();
        if (!dragging || core == null) return;
        PauseButtonLayout.Layout l = block();
        int[] at = PauseButtonLayout.dragTo(mouseX, mouseY, grabX, grabY, l.width, width, height);
        PauseButtonLayout.set(core.config(), PauseButtonLayout.nearest(at[0], at[1], l.width, width, height));
    }

    @Override
    protected void mouseUp(int mouseX, int mouseY, int button) {
        XPackCore core = Platform.core();
        if (!dragging) return;
        dragging = false;
        if (core != null) core.saveConfig();
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            mc.displayGuiScreen(parent);
        } else if (keyCode >= Keyboard.KEY_1 && keyCode <= Keyboard.KEY_4) {
            preset(PauseButtonLayout.Corner.values()[keyCode - Keyboard.KEY_1]);
        } else if (keyCode == Keyboard.KEY_R) {
            reset();
        }
    }

    /** Bouton du jeu dessiné à la main (aperçu : rien ne s'y clique). */
    private void fakeButton(int x, int y, int w, String label, boolean active) {
        Gui.drawRect(x, y, x + w, y + 20, 0xFF000000);
        Gui.drawRect(x + 1, y + 1, x + w - 1, y + 19, active ? 0xFF6F6F6F : 0xFF4A4A4A);
        Gui.drawRect(x + 1, y + 1, x + w - 1, y + 2, 0xFF9A9A9A);
        drawCenteredString(font(), label, x + w / 2, y + 6, 0xFFFFFF);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        // Faux menu pause, pour situer le bloc : le titre et trois de ses boutons.
        drawCenteredString(font(), I18n.format("menu.game"), width / 2, 22, 0xFFFFFF);
        int mx = width / 2 - 102;
        fakeButton(mx, 34, 204, I18n.format("menu.returnToGame"), false);
        fakeButton(mx, 56, 204, I18n.format("menu.options"), false);
        fakeButton(mx, 78, 204, I18n.format("menu.returnToMenu"), false);
        super.drawScreen(mouseX, mouseY, partialTicks);
        drawCenteredString(font(), Lang.tr("xpack.pausebutton.title"), width / 2, 8, 0xFFFFFF);
        XPackCore core = Platform.core();
        if (core == null) return;
        drawCenteredString(font(), Lang.tr("xpack.pausebutton.hint"), width / 2, height - 124, 0xAAAAAA);
        drawCenteredString(font(), Lang.tr("xpack.pausebutton.hint2"), width / 2, height - 113, 0xAAAAAA);
        PauseButtonLayout.Layout l = block();
        if (!locked) {
            int color = dragging || l.contains(mouseX, mouseY) ? 0xFFFFFF55 : 0xFFAAAAAA;
            Gui.drawRect(l.x - 2, l.y - 2, l.x + l.width + 2, l.y - 1, color);
            Gui.drawRect(l.x - 2, l.y + 21, l.x + l.width + 2, l.y + 22, color);
            Gui.drawRect(l.x - 2, l.y - 2, l.x - 1, l.y + 22, color);
            Gui.drawRect(l.x + l.width + 1, l.y - 2, l.x + l.width + 2, l.y + 22, color);
        }
        fakeButton(l.gear.x, l.gear.y, l.gear.width, "", true);
        GearIcon.draw(l.gear.x, l.gear.y, l.gear.width, 20, false);
        if (core.config().badge && l.badge != null) PauseBlock.draw(l.badge, PauseButtonLayout.position(core.config()).corner.right(), core.status());
    }
}
