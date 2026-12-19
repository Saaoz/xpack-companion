package net.xpack.companion.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.xpack.companion.client.Gfx;
import net.xpack.companion.client.ToastHost;
import net.xpack.companion.client.XPackClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Après les toasts du jeu : les nôtres, quand le joueur les a placés dans un autre coin.
 *
 * <p>On se greffe sur l'appel du jeu ({@code GameRenderer.render} → {@code ToastComponent.render}),
 * pas sur {@code ToastComponent.render} lui-même : Toast Control (ATM10…) remplace le gestionnaire de
 * toasts par une sous-classe qui réécrit {@code render} sans appeler l'original, et nos toasts
 * n'étaient alors jamais dessinés (le son, lui, partait).
 *
 * <p>{@code @Inject} juste après l'appel, et non {@code @Redirect} : un seul {@code @Redirect} gagne par appel, et Fancy
 * Toasts redirige le même (Better OneBlock, 19/12/2026) : le bouton « Position » était sans effet et le chrono invisible.
 * Le dessin du jeu n'est pas transmis à un {@code @Inject} : on en ouvre un sur les mêmes tampons, comme le fait le jeu.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererToastsMixin {
    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/toasts/ToastComponent;render(Lnet/minecraft/client/gui/GuiGraphics;)V", shift = At.Shift.AFTER))
    private void xpack$renderToasts(CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        GuiGraphics graphics = new GuiGraphics(mc, mc.renderBuffers().bufferSource());
        XPackClient.renderPlacedToasts(new Gfx(graphics), ToastHost.of(mc));
        graphics.flush();
    }
}
