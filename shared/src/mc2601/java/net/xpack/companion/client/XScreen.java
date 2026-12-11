package net.xpack.companion.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/**
 * Base des écrans du mod, version 26.x : {@code Screen.render} devient {@code extractRenderState}
 * ({@code GuiGraphicsExtractor}) ; le reste comme en 1.21.11 (fond dessiné par le jeu, touches en
 * {@code KeyEvent}). Voir le {@code XScreen} de shared/src/mc12111 et de shared/src/main.
 */
public abstract class XScreen extends Screen {
    protected XScreen(Component title) {
        super(title);
    }

    @Override
    public final void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        render(new Gfx(g), mouseX, mouseY, partialTick);
    }

    /** Dessin de l'écran ; par défaut ses widgets. Un écran appelle {@code super.render(g, …)} pour les dessiner. */
    public void render(Gfx g, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(g.graphics(), mouseX, mouseY, partialTick);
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
