package net.xpack.companion.mixin;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.xpack.companion.client.Gfx;
import net.xpack.companion.client.ToastHost;
import net.xpack.companion.client.XPackClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Après les toasts du jeu : les nôtres, quand le joueur les a placés dans un autre coin, et le chrono
 * du speedrun. Version 26.2 et plus : les toasts ne sont plus dessinés par {@code GameRenderer} mais par
 * {@code Gui.extractRenderState(DeltaTracker, boolean, boolean)} ; le mixin garde son nom (listé dans
 * {@code xpack.optional.mixins.json}). Voir le même fichier de shared/src/main pour la raison de se greffer
 * sur l'appelant plutôt que sur {@code ToastManager} (Toast Control).
 */
@Mixin(Gui.class)
public abstract class GameRendererToastsMixin {
    @Redirect(method = "extractRenderState(Lnet/minecraft/client/DeltaTracker;ZZ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/toasts/ToastManager;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"))
    private void xpack$renderToasts(ToastManager toasts, GuiGraphicsExtractor graphics) {
        toasts.extractRenderState(graphics);
        // Nouvelle couche de dessin : nos toasts et le chrono passent par-dessus tout ce que le jeu vient de dessiner.
        graphics.nextStratum();
        XPackClient.renderPlacedToasts(new Gfx(graphics), new ToastHost(toasts));
    }
}
