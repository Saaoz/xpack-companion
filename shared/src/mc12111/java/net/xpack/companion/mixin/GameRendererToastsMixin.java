package net.xpack.companion.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.renderer.GameRenderer;
import net.xpack.companion.client.Gfx;
import net.xpack.companion.client.ToastHost;
import net.xpack.companion.client.XPackClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Après les toasts du jeu : les nôtres, quand le joueur les a placés dans un autre coin, et le chrono
 * du speedrun. Version 1.21.11 ({@code ToastManager.render(GuiGraphics)}) ; voir le même fichier de
 * shared/src/main pour la raison de se greffer sur {@code GameRenderer} (Toast Control).
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererToastsMixin {
    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/toasts/ToastManager;render(Lnet/minecraft/client/gui/GuiGraphics;)V"))
    private void xpack$renderToasts(ToastManager toasts, GuiGraphics graphics) {
        toasts.render(graphics);
        // Nouvelle couche de dessin : nos toasts et le chrono passent par-dessus tout ce que le jeu vient de dessiner.
        graphics.nextStratum();
        XPackClient.renderPlacedToasts(new Gfx(graphics), new ToastHost(toasts));
    }
}
