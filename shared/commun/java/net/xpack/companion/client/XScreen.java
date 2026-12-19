package net.xpack.companion.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Base des écrans du mod : ils dessinent dans {@link #render(Gfx, int, int, float)}, qui ne dépend
 * pas de la version du jeu. Ici, Minecraft 1.20 et plus ; les versions plus anciennes ont leur
 * propre {@code XScreen} (même chemin dans {@code shared/<version>}).
 */
public abstract class XScreen extends Screen {
    protected XScreen(Component title) {
        super(title);
    }

    @Override
    public final void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        render(new Gfx(g), mouseX, mouseY, partialTick);
    }

    /** Dessin de l'écran ; par défaut ses widgets. Un écran appelle {@code super.render(g, …)} pour les dessiner. */
    public void render(Gfx g, int mouseX, int mouseY, float partialTick) {
        super.render(g.graphics(), mouseX, mouseY, partialTick);
    }

    /** Fond de l'écran, s'il n'est pas déjà dessiné par le jeu ({@link Compat#background}). */
    protected void background(Gfx g, int mouseX, int mouseY, float partialTick) {
        Compat.background(this, g.graphics(), mouseX, mouseY, partialTick);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return keyDown(keyCode, scanCode, modifiers) || super.keyPressed(keyCode, scanCode, modifiers);
    }

    /** Touche pressée, avant le traitement du jeu ; vrai si l'écran l'a prise. La signature de {@code keyPressed} change selon la version : un écran redéfinit celle-ci. */
    protected boolean keyDown(int keyCode, int scanCode, int modifiers) {
        return false;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return super.mouseClicked(mouseX, mouseY, button) || mouseDown(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return mouseDrag(mouseX, mouseY, button, dragX, dragY) || super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        return mouseUp(mouseX, mouseY, button) || super.mouseReleased(mouseX, mouseY, button);
    }

    /** Clic de souris que aucun widget n'a pris ; vrai si l'écran l'a pris. La signature de {@code mouseClicked} change selon la version : un écran redéfinit celle-ci (#78). */
    protected boolean mouseDown(double mouseX, double mouseY, int button) {
        return false;
    }

    /** Glissement avec un bouton enfoncé, avant le traitement du jeu ; vrai si l'écran l'a pris. */
    protected boolean mouseDrag(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return false;
    }

    /** Bouton relâché, avant le traitement du jeu ; vrai si l'écran l'a pris. */
    protected boolean mouseUp(double mouseX, double mouseY, int button) {
        return false;
    }
}
