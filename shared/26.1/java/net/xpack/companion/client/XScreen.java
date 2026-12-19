package net.xpack.companion.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Base des écrans du mod, version 26.x : {@code Screen.render} devient {@code extractRenderState}
 * ({@code GuiGraphicsExtractor}) ; le reste comme en 1.21.11 (fond dessiné par le jeu, touches en
 * {@code KeyEvent}). Voir le {@code XScreen} de shared/1.21.11 et de shared/commun.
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

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return super.mouseClicked(event, doubleClick) || mouseDown(event.x(), event.y(), event.button());
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        return mouseDrag(event.x(), event.y(), event.button(), dragX, dragY) || super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        return mouseUp(event.x(), event.y(), event.button()) || super.mouseReleased(event);
    }

    /** Clic de souris que aucun widget n'a pris ; vrai si l'écran l'a pris. Depuis la 1.21.9 le jeu envoie un {@code MouseButtonEvent} ; l'écran reçoit ici ses valeurs (#78). */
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
