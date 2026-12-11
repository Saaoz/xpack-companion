package net.xpack.companion.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/**
 * Base des écrans du mod, version 26.4 : {@code extractRenderState} ne reçoit plus que le
 * {@code GuiGraphicsExtractor}, qui porte la position de la souris et la fraction de tick ; touches comme
 * en 26.3 ({@code keycode} à la place du {@code scancode}). Voir le {@code XScreen} de shared/src/mc2603.
 */
public abstract class XScreen extends Screen {
    protected XScreen(Component title) {
        super(title);
    }

    @Override
    public final void extractRenderState(GuiGraphicsExtractor g) {
        render(new Gfx(g), g.mouseX(), g.mouseY(), g.partialTicks());
    }

    /** Dessin de l'écran ; par défaut ses widgets. Un écran appelle {@code super.render(g, …)} pour les dessiner. */
    public void render(Gfx g, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(g.graphics());
    }

    /** Fond de l'écran, s'il n'est pas déjà dessiné par le jeu ({@link Compat#background}). */
    protected void background(Gfx g, int mouseX, int mouseY, float partialTick) {
        Compat.background(this, g.graphics(), mouseX, mouseY, partialTick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        return keyDown(event.key(), event.keycode(), event.modifiers()) || super.keyPressed(event);
    }

    /** Touche pressée, avant le traitement du jeu ; vrai si l'écran l'a prise. */
    protected boolean keyDown(int keyCode, int scanCode, int modifiers) {
        return false;
    }
}
