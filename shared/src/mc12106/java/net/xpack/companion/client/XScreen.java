package net.xpack.companion.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Base des écrans du mod : ils dessinent dans {@link #render(Gfx, int, int, float)}, qui ne dépend
 * pas de la version du jeu. Ici, Minecraft 1.20 et plus ; les versions plus anciennes ont leur
 * propre {@code XScreen} (même chemin dans {@code shared/src/mcXXXX}).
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
}
