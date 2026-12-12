package net.xpack.companion.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.components.MultiLineLabel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Dessin de l'interface, version 1.16.5 : comme la 1.19.2 (textes et rectangles par {@code GuiComponent}
 * et la {@code PoseStack} du jeu, objets par l'{@code ItemRenderer}), mais les déplacements ({@link #translate},
 * {@link #scale}) passent par la pile de matrices OpenGL de {@code RenderSystem} (pas encore de pile
 * « model-view »), comme les toasts du jeu en 1.16.5 : ils s'appliquent aux textes comme aux objets.
 */
public final class Gfx {
    private final PoseStack pose;

    public Gfx(PoseStack pose) {
        this.pose = pose;
    }

    /** L'objet du jeu, pour {@link XScreen} et {@link XToast} seulement. */
    PoseStack pose() {
        return pose;
    }

    public void centered(Font font, Component text, int x, int y, int color) {
        GuiComponent.drawCenteredString(pose, font, text, x, y, color);
    }

    public void text(Font font, Component text, int x, int y, int color) {
        GuiComponent.drawString(pose, font, text, x, y, color);
    }

    public void text(Font font, String text, int x, int y, int color) {
        GuiComponent.drawString(pose, font, text, x, y, color);
    }

    public void text(Font font, String text, int x, int y, int color, boolean shadow) {
        if (shadow) font.drawShadow(pose, text, x, y, color);
        else font.draw(pose, text, x, y, color);
    }

    /** Texte sur plusieurs lignes, centré sur {@code x}. */
    public void label(MultiLineLabel label, int x, int y) {
        label.renderCentered(pose, x, y);
    }

    public void fill(int x0, int y0, int x1, int y1, int argb) {
        GuiComponent.fill(pose, x0, y0, x1, y1, argb);
    }

    public void item(ItemStack stack, int x, int y) {
        Minecraft.getInstance().getItemRenderer().renderAndDecorateFakeItem(stack, x, y);
    }

    /** Nombre (ou texte court) par-dessus l'icône, comme la taille d'une pile. */
    public void itemDecorations(Font font, ItemStack stack, int x, int y, String text) {
        Minecraft.getInstance().getItemRenderer().renderGuiItemDecorations(font, stack, x, y, text);
    }

    public int width() {
        return Minecraft.getInstance().getWindow().getGuiScaledWidth();
    }

    public int height() {
        return Minecraft.getInstance().getWindow().getGuiScaledHeight();
    }

    public void push() {
        RenderSystem.pushMatrix();
    }

    public void pop() {
        RenderSystem.popMatrix();
    }

    public void translate(float x, float y, float z) {
        RenderSystem.translatef(x, y, z);
    }

    public void scale(float x, float y, float z) {
        RenderSystem.scalef(x, y, z);
    }
}
