package net.xpack.companion.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/**
 * Base des écrans du mod, version 1.21.11 : le fond est dessiné par le jeu avant {@code render}, et les
 * touches arrivent en {@code KeyEvent}. Voir le {@code XScreen} de shared/src/main.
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
    public boolean keyPressed(KeyEvent event) {
        return keyDown(event.key(), event.scancode(), event.modifiers()) || super.keyPressed(event);
    }

    /** Touche pressée, avant le traitement du jeu ; vrai si l'écran l'a prise. */
    protected boolean keyDown(int keyCode, int scanCode, int modifiers) {
        return false;
    }
}
