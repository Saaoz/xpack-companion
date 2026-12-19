package net.xpack.companion.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.screens.PauseScreen;
import net.xpack.companion.client.Compat;
import net.xpack.companion.client.Gfx;
import net.xpack.companion.client.PauseBlock;
import net.xpack.companion.client.StatusBadge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Badge d'état XPack dans le menu pause (#39, #44), version 1.16.5 à 1.19.2 ({@code PauseScreen.render(PoseStack, …)}).
 * Voir le {@code PauseBadgeMixin} de shared/commun.
 */
@Mixin(PauseScreen.class)
public abstract class PauseBadgeMixin {
    /** Avant le dessin : un autre mod a pu décaler nos boutons après l'ouverture du menu (Mod Menu, pour sa ligne « Mods »). */
    @Inject(method = "render", at = @At("HEAD"))
    private void xpack$keepButtons(PoseStack pose, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (Compat.showsPauseMenu((PauseScreen) (Object) this)) PauseBlock.keepInPlace();
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void xpack$badge(PoseStack pose, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (Compat.showsPauseMenu((PauseScreen) (Object) this)) StatusBadge.render(new Gfx(pose));
    }
}
