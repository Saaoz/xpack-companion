package net.xpack.companion.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.client.renderer.GameRenderer;
import net.xpack.companion.client.Gfx;
import net.xpack.companion.client.ToastHost;
import net.xpack.companion.client.XPackClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Après les toasts du jeu : les nôtres, quand le joueur les a placés dans un autre coin, et le chrono
 * du speedrun. Version 1.19.2 et plus anciennes ({@code ToastComponent.render(PoseStack)}) ; voir le
 * même fichier de shared/src/main pour la raison de se greffer sur {@code GameRenderer} (Toast Control).
 *
 * <p>Repli : dans les modpacks 1.16–1.19, un autre mod peut rediriger le même appel (un seul
 * {@code @Redirect} gagne) et rien n'était dessiné : bouton « Position » sans effet, chrono invisible
 * (essai en jeu du 06/12/2026, Immersed With Shaders). Si la redirection n'a pas tourné pendant
 * l'image, on dessine à la fin de {@code GameRenderer.render}, encore en coordonnées d'interface.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererToastsMixin {
    @Unique
    private static boolean xpack$drawnThisFrame;

    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/toasts/ToastComponent;render(Lcom/mojang/blaze3d/vertex/PoseStack;)V"))
    private void xpack$renderToasts(ToastComponent toasts, PoseStack pose) {
        toasts.render(pose);
        xpack$drawnThisFrame = true;
        XPackClient.renderPlacedToasts(new Gfx(pose), new ToastHost(toasts));
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void xpack$renderToastsFallback(float partialTicks, long nanoTime, boolean renderLevel, CallbackInfo ci) {
        boolean drawn = xpack$drawnThisFrame;
        xpack$drawnThisFrame = false;
        Minecraft mc = Minecraft.getInstance();
        if (drawn || mc.noRender) return;
        XPackClient.renderPlacedToasts(new Gfx(new PoseStack()), ToastHost.of(mc));
    }
}
