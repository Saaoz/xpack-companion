package net.xpack.companion.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.xpack.companion.client.Compat;
import net.xpack.companion.client.Gfx;
import net.xpack.companion.client.StatusBadge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Badge d'état XPack dans le menu pause (#39), version 1.19.2 ({@code Screen.render(PoseStack, …)}). */
@Mixin(Screen.class)
public abstract class ScreenMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void xpack$badge(PoseStack pose, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if ((Object) this instanceof PauseScreen && Compat.showsPauseMenu((PauseScreen) (Object) this)) StatusBadge.render(new Gfx(pose));
    }
}
