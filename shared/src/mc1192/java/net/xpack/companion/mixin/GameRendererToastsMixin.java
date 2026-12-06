package net.xpack.companion.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.client.renderer.GameRenderer;
import net.xpack.companion.client.Gfx;
import net.xpack.companion.client.XPackClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Après les toasts du jeu : les nôtres, quand le joueur les a placés dans un autre coin. Version
 * 1.19.2 ({@code ToastComponent.render(PoseStack)}) ; voir le même fichier de shared/src/main pour
 * la raison de se greffer sur {@code GameRenderer} (Toast Control).
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererToastsMixin {
    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/toasts/ToastComponent;render(Lcom/mojang/blaze3d/vertex/PoseStack;)V"))
    private void xpack$renderToasts(ToastComponent toasts, PoseStack pose) {
        toasts.render(pose);
        XPackClient.renderPlacedToasts(new Gfx(pose), toasts);
    }
}
