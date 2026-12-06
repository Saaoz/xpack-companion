package net.xpack.companion.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.xpack.companion.core.XPackCore;
import org.lwjgl.opengl.GL11;

/**
 * Icônes d'objets (#189), version 1.16.5 : même rôle et même image que le {@code ItemIcons} de
 * shared/src/main, avec le rendu de la 1.16.5 (pile de matrices OpenGL de {@code RenderSystem}, pas encore
 * de {@code TextureTarget} ni de matrice de projection, repère de l'interface à -2000 comme {@code GameRenderer}).
 */
final class ItemIcons {
    /** Taille de l'image envoyée (le serveur accepte de 16 à 128 px). */
    private static final int SIZE = 64;
    /** Objets dessinés par tick : assez peu pour ne jamais se voir. */
    private static final int PER_TICK = 2;

    private ItemIcons() {}

    static void tick(Minecraft mc, XPackCore core) {
        if (mc.level == null || mc.player == null) return;
        for (int i = 0; i < PER_TICK; i++) {
            String item = core.nextIconToDraw();
            if (item == null) return;
            try {
                byte[] png = draw(mc, item);
                if (png != null) core.submitIcon(item, png);
            } catch (Throwable t) {
                // Un objet qui ne se dessine pas est simplement ignoré : il garde le losange sur le site.
                SmokeTest.log("icon failed " + item + ": " + t);
            }
        }
    }

    /** Rend l'objet dans une image transparente de {@link #SIZE} px ; null si l'objet n'existe pas. */
    private static byte[] draw(Minecraft mc, String itemId) throws java.io.IOException {
        ItemStack stack = Compat.stackOf(itemId);
        if (stack == null || stack.isEmpty()) return null;

        RenderTarget target = new RenderTarget(SIZE, SIZE, true, Minecraft.ON_OSX);
        RenderSystem.matrixMode(GL11.GL_PROJECTION);
        RenderSystem.pushMatrix();
        RenderSystem.matrixMode(GL11.GL_MODELVIEW);
        RenderSystem.pushMatrix();
        try {
            target.setClearColor(0f, 0f, 0f, 0f);
            target.clear(Minecraft.ON_OSX);
            target.bindWrite(true);
            // Même repère que l'interface du jeu, sur 16 × 16 unités : l'objet remplit l'image.
            RenderSystem.matrixMode(GL11.GL_PROJECTION);
            RenderSystem.loadIdentity();
            RenderSystem.ortho(0.0D, 16.0D, 16.0D, 0.0D, 1000.0D, 3000.0D);
            RenderSystem.matrixMode(GL11.GL_MODELVIEW);
            RenderSystem.loadIdentity();
            RenderSystem.translatef(0f, 0f, -2000f);

            mc.getItemRenderer().renderAndDecorateFakeItem(stack, 0, 0); // dessine et vide son tampon

            // Lecture sans forcer l'opacité : le fond reste transparent.
            NativeImage image = new NativeImage(SIZE, SIZE, false);
            try {
                target.bindRead();
                image.downloadTexture(0, false);
                image.flipY();
                return image.asByteArray();
            } finally {
                image.close();
            }
        } finally {
            RenderSystem.matrixMode(GL11.GL_PROJECTION);
            RenderSystem.popMatrix();
            RenderSystem.matrixMode(GL11.GL_MODELVIEW);
            RenderSystem.popMatrix();
            target.unbindRead();
            target.destroyBuffers();
            mc.getMainRenderTarget().bindWrite(true);
        }
    }
}
