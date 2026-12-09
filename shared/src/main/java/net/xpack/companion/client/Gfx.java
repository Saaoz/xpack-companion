package net.xpack.companion.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.MultiLineLabel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Dessin de l'interface, le même pour toutes les versions : les écrans et les toasts du mod ne
 * dessinent que par cette classe. Ici, Minecraft 1.20 et plus ({@code GuiGraphics}) ; les versions
 * plus anciennes ont leur propre {@code Gfx} (même chemin dans {@code shared/src/mcXXXX}, voir
 * « Portages Forge » dans DEVELOPPEMENT.md).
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

    public void centered(Font font, Component text, int x, int y, int color) {
        g.drawCenteredString(font, text, x, y, color);
    }

    public void text(Font font, Component text, int x, int y, int color) {
        g.drawString(font, text, x, y, color);
    }

    public void text(Font font, String text, int x, int y, int color) {
        g.drawString(font, text, x, y, color);
    }

    public void text(Font font, String text, int x, int y, int color, boolean shadow) {
        g.drawString(font, text, x, y, color, shadow);
    }

    /** Texte sur plusieurs lignes, centré sur {@code x}. */
    public void label(MultiLineLabel label, int x, int y) {
        label.renderCentered(g, x, y);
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
        g.pose().pushPose();
    }

    public void pop() {
        g.pose().popPose();
    }

    public void translate(float x, float y, float z) {
        g.pose().translate(x, y, z);
    }

    public void scale(float x, float y, float z) {
        g.pose().scale(x, y, z);
    }
}
