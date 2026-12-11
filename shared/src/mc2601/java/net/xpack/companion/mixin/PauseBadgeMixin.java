package net.xpack.companion.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.PauseScreen;
import net.xpack.companion.client.Compat;
import net.xpack.companion.client.Gfx;
import net.xpack.companion.client.StatusBadge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Badge d'état XPack dans le menu pause (#39, #44), version 26.x : {@code PauseScreen.render} devient
 * {@code extractRenderState(GuiGraphicsExtractor, …)}. Voir le même fichier de shared/src/main.
 */
@Mixin(PauseScreen.class)
public abstract class PauseBadgeMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void xpack$badge(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (Compat.showsPauseMenu((PauseScreen) (Object) this)) StatusBadge.render(new Gfx(g));
    }
}
