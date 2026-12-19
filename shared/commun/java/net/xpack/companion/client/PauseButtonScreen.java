package net.xpack.companion.client;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.xpack.companion.core.Config;
import net.xpack.companion.core.PauseButtonLayout;
import net.xpack.companion.core.XPackCore;

/**
 * Place du bloc XPack du menu pause (#78), ouvert depuis les réglages. Un aperçu du menu pause montre le bloc (⚙, Équipe,
 * badge) tel qu'il sera, que la souris déplace une fois le bloc déverrouillé. Verrouillé à chaque ouverture : personne
 * ne le déplace par erreur. Les quatre coins prêts à l'emploi et « Réinitialiser » sont des boutons, aussi utilisables
 * au clavier (Tab, Entrée, ou les touches 1 à 4 et R). Le calcul de place est {@link PauseButtonLayout}, le même
 * que celui du vrai menu pause.
 */
public final class PauseButtonScreen extends XScreen {
    private static final int[] KEYS = {49, 50, 51, 52}; // touches 1 à 4 (GLFW), dans l'ordre des coins de PauseButtonLayout.Corner
    private static final int KEY_RESET = 82; // R
    private final Screen parent;
    private boolean locked = true;
    private Button lockButton;
    private boolean dragging;
    private int grabX;
    private int grabY;

    public PauseButtonScreen(Screen parent) {
        super(Texts.tr("xpack.pausebutton.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        XPackCore core = XPackClient.core();
        if (core == null) {
            addRenderableWidget(Widgets.button(Game.translatableKey("gui.done"), b -> onClose(), width / 2 - 100, height / 2, 200, 20));
            return;
        }
        int x = width / 2 - 102;
        int bottom = height - 28;
        lockButton = addRenderableWidget(Widgets.button(lockLabel(), b -> {
            locked = !locked;
            dragging = false;
            b.setMessage(lockLabel());
        }, x, bottom - 72, 204, 20));
        PauseButtonLayout.Corner[] corners = PauseButtonLayout.Corner.values();
        for (int i = 0; i < corners.length; i++) {
            PauseButtonLayout.Corner corner = corners[i];
            addRenderableWidget(Widgets.button(Texts.tr("xpack.settings.position." + corner.id), b -> preset(corner), x + (i % 2) * 104, bottom - 48 + (i / 2) * 24, 100, 20));
        }
        addRenderableWidget(Widgets.button(Texts.tr("xpack.pausebutton.reset"), b -> {
            PauseButtonLayout.reset(core.config());
            core.saveConfig();
        }, x, bottom, 100, 20));
        addRenderableWidget(Widgets.button(Game.translatableKey("gui.done"), b -> onClose(), x + 104, bottom, 100, 20));
    }

    private Component lockLabel() {
        return Texts.tr(locked ? "xpack.pausebutton.locked" : "xpack.pausebutton.unlocked");
    }

    private void preset(PauseButtonLayout.Corner corner) {
        XPackCore core = XPackClient.core();
        if (core == null) return;
        PauseButtonLayout.set(core.config(), PauseButtonLayout.preset(corner));
        core.saveConfig();
    }

    /** Le bloc tel que le menu pause le montrera, avec le bouton Équipe (multijoueur) pour que l'aperçu soit le plus large. */
    private PauseButtonLayout.Layout block() {
        XPackCore core = XPackClient.core();
        Config c = core == null ? new Config() : core.config();
        return PauseButtonLayout.layout(PauseButtonLayout.position(c), width, height, true, StatusBadge.width(minecraft));
    }

    @Override
    protected boolean mouseDown(double mouseX, double mouseY, int button) {
        if (locked || button != 0) return false;
        PauseButtonLayout.Layout l = block();
        if (!l.contains(mouseX, mouseY)) return false;
        dragging = true;
        grabX = (int) mouseX - l.x;
        grabY = (int) mouseY - l.y;
        return true;
    }

    @Override
    protected boolean mouseDrag(double mouseX, double mouseY, int button, double dragX, double dragY) {
        XPackCore core = XPackClient.core();
        if (!dragging || core == null) return false;
        PauseButtonLayout.Layout l = block();
        int[] at = PauseButtonLayout.dragTo(mouseX, mouseY, grabX, grabY, l.width, width, height);
        PauseButtonLayout.set(core.config(), PauseButtonLayout.nearest(at[0], at[1], l.width, width, height));
        return true;
    }

    @Override
    protected boolean mouseUp(double mouseX, double mouseY, int button) {
        XPackCore core = XPackClient.core();
        if (!dragging) return false;
        dragging = false;
        if (core != null) core.saveConfig();
        return true;
    }

    @Override
    protected boolean keyDown(int keyCode, int scanCode, int modifiers) {
        XPackCore core = XPackClient.core();
        if (core == null) return false;
        for (int i = 0; i < KEYS.length; i++) {
            if (keyCode == KEYS[i]) {
                preset(PauseButtonLayout.Corner.values()[i]);
                return true;
            }
        }
        if (keyCode == KEY_RESET) {
            PauseButtonLayout.reset(core.config());
            core.saveConfig();
            return true;
        }
        return false;
    }

    /**
     * Test en jeu (SmokeTest, #78) : déverrouille, glisse le bloc jusqu'en bas à droite par les mêmes méthodes que la
     * souris, vérifie le coin et la position dans l'écran, puis le verrou et les touches, et remet le réglage d'avant.
     * Renvoie le défaut vu, ou null. (La souris réelle n'est pas simulée : seule la logique de l'écran est vérifiée.)
     */
    String selfCheck() {
        XPackCore core = XPackClient.core();
        if (core == null) return null;
        Config c = core.config();
        PauseButtonLayout.Position before = PauseButtonLayout.position(c);
        try {
            PauseButtonLayout.reset(c);
            if (mouseDown(10, 10, 0)) return "verrouillé : le clic prend le bloc";
            locked = false;
            PauseButtonLayout.Layout l = block();
            if (!mouseDown(l.x + 2, l.y + 2, 0)) return "déverrouillé : le clic sur le bloc ne le prend pas";
            mouseDrag(width + 50, height + 50, 0, 0, 0);
            mouseUp(width + 50, height + 50, 0);
            PauseButtonLayout.Position p = PauseButtonLayout.position(c);
            PauseButtonLayout.Layout m = block();
            if (p.corner != PauseButtonLayout.Corner.BOTTOM_RIGHT || m.x + m.width > width || m.y + 20 > height || m.x < 0 || m.y < 0) return "glissé en bas à droite : " + p + " bloc " + m.x + "," + m.y + " dans " + width + "x" + height;
            if (!keyDown(50, 0, 0) || PauseButtonLayout.position(c).corner != PauseButtonLayout.Corner.TOP_RIGHT) return "touche 2 : pas le coin haut droit";
            if (!keyDown(82, 0, 0) || !PauseButtonLayout.defaultPosition().equals(PauseButtonLayout.position(c))) return "touche R : pas la place d'origine";
            return null;
        } finally {
            locked = true;
            dragging = false;
            PauseButtonLayout.set(c, before);
            core.saveConfig();
        }
    }

    /** Bouton du jeu dessiné à la main (aperçu : rien ne s'y clique). */
    private void fakeButton(Gfx g, int x, int y, int w, Component label, boolean active) {
        g.fill(x, y, x + w, y + 20, 0xFF000000);
        g.fill(x + 1, y + 1, x + w - 1, y + 19, active ? 0xFF6F6F6F : 0xFF4A4A4A);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, 0xFF9A9A9A);
        g.centered(font, label, x + w / 2, y + 6, 0xFFFFFF);
    }

    @Override
    public void render(Gfx g, int mouseX, int mouseY, float partialTick) {
        background(g, mouseX, mouseY, partialTick);
        super.render(g, mouseX, mouseY, partialTick);
        // Faux menu pause, pour situer le bloc : le titre et trois de ses boutons. Dessiné après le fond : depuis la 1.21
        // le jeu floute ce qui est dessiné avant lui.
        g.centered(font, Game.translatableKey("menu.game"), width / 2, 22, 0xFFFFFF);
        int mx = width / 2 - 102;
        fakeButton(g, mx, 34, 204, Game.translatableKey("menu.returnToGame"), false);
        fakeButton(g, mx, 56, 204, Game.translatableKey("menu.options"), false);
        fakeButton(g, mx, 78, 204, Game.translatableKey("menu.returnToMenu"), false);
        g.centered(font, title, width / 2, 8, 0xFFFFFF);
        XPackCore core = XPackClient.core();
        if (core == null) return;
        g.centered(font, Texts.tr("xpack.pausebutton.hint"), width / 2, height - 124, 0xAAAAAA);
        g.centered(font, Texts.tr("xpack.pausebutton.hint2"), width / 2, height - 113, 0xAAAAAA);
        // Le bloc, dessiné par-dessus l'aperçu à la place que le menu pause lui donnera.
        PauseButtonLayout.Layout l = block();
        boolean hover = !locked && l.contains(mouseX, mouseY);
        if (!locked) {
            int color = dragging || hover ? 0xFFFFFF55 : 0xFFAAAAAA;
            g.fill(l.x - 2, l.y - 2, l.x + l.width + 2, l.y - 1, color);
            g.fill(l.x - 2, l.y + 21, l.x + l.width + 2, l.y + 22, color);
            g.fill(l.x - 2, l.y - 2, l.x - 1, l.y + 22, color);
            g.fill(l.x + l.width + 1, l.y - 2, l.x + l.width + 2, l.y + 22, color);
        }
        fakeButton(g, l.gear.x, l.gear.y, l.gear.width, Game.literal("⚙"), true);
        fakeButton(g, l.team.x, l.team.y, l.team.width, Texts.tr("xpack.team.button"), true);
        Component badge = StatusBadge.label();
        if (badge != null && l.badge != null) {
            int bx = PauseBlock.cornerIsRight(PauseButtonLayout.position(core.config())) ? l.badge.x + l.badge.width - font.width(badge) : l.badge.x;
            g.text(font, badge, bx, l.badge.y, 0xFFFFFF);
        }
    }

    @Override
    public void onClose() {
        Screens.set(minecraft, parent);
    }
}
