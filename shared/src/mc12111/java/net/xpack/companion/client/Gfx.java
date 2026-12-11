package net.xpack.companion.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.client.gui.components.MultiLineLabel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Dessin de l'interface, version 1.21.11 : la pile de pose est une {@code Matrix3x2fStack} (2D, sans
 * profondeur : l'ordre de dessin fait l'empilement), le texte sans canal alpha est invisible (il faut
 * l'opacifier comme le faisaient les versions précédentes) et un texte sur plusieurs lignes se dessine
 * par un collecteur de texte. Voir le {@code Gfx} de shared/src/main.
 */
public final class Gfx {
    private final GuiGraphics g;

    public Gfx(GuiGraphics g) {
        this.g = g;
    }

    /** L'objet du jeu, pour {@link XScreen} et {@link XToast} seulement. */
    GuiGraphics graphics() {
        return g;
    }

    /** Avant la 1.21.6, une couleur sans alpha était dessinée opaque ; depuis, elle est invisible. */
    private static int opaque(int argb) {
        return (argb & 0xFC000000) == 0 ? argb | 0xFF000000 : argb;
    }

    public void centered(Font font, Component text, int x, int y, int color) {
        g.drawCenteredString(font, text, x, y, opaque(color));
    }

    public void text(Font font, Component text, int x, int y, int color) {
        g.drawString(font, text, x, y, opaque(color));
    }

    public void text(Font font, String text, int x, int y, int color) {
        g.drawString(font, text, x, y, opaque(color));
    }

    public void text(Font font, String text, int x, int y, int color, boolean shadow) {
        g.drawString(font, text, x, y, opaque(color), shadow);
    }

    /** Texte sur plusieurs lignes, centré sur {@code x}. */
    public void label(MultiLineLabel label, int x, int y) {
        label.visitLines(TextAlignment.CENTER, x, y, 9, g.textRenderer());
    }

    public void fill(int x0, int y0, int x1, int y1, int argb) {
        g.fill(x0, y0, x1, y1, argb);
    }

    public void item(ItemStack stack, int x, int y) {
        g.renderItem(stack, x, y);
    }

    /** Nombre (ou texte court) par-dessus l'icône, comme la taille d'une pile. */
    public void itemDecorations(Font font, ItemStack stack, int x, int y, String text) {
        g.renderItemDecorations(font, stack, x, y, text);
    }

    public int width() {
        return g.guiWidth();
    }

    public int height() {
        return g.guiHeight();
    }

    public void push() {
        g.pose().pushMatrix();
    }

    public void pop() {
        g.pose().popMatrix();
    }

    /** {@code z} est ignoré : l'interface 2D n'a plus de profondeur (l'ordre des appels décide). */
    public void translate(float x, float y, float z) {
        g.pose().translate(x, y);
    }

    public void scale(float x, float y, float z) {
        g.pose().scale(x, y);
    }
}
