package net.xpack.companion.mixin;

import net.minecraft.client.gui.GuiGraphics;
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
 * Badge d'état XPack dans le menu pause (#39, #44) : rien n'est affiché pendant le jeu. Dessiné depuis
 * {@code PauseScreen.render}, l'écran même du bouton ⚙ ({@code PauseScreenMixin}), et non depuis un
 * crochet général sur {@code Screen.render} qu'un autre mod peut remplacer ou annuler (ATM10, NeoForge 1.21.1).
 */
@Mixin(PauseScreen.class)
public abstract class PauseBadgeMixin {
    /** Avant le dessin : un autre mod a pu décaler nos boutons après l'ouverture du menu (Mod Menu, pour sa ligne « Mods »). */
    @Inject(method = "render", at = @At("HEAD"))
    private void xpack$keepButtons(GuiGraphics g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (Compat.showsPauseMenu((PauseScreen) (Object) this)) PauseBlock.keepInPlace();
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void xpack$badge(GuiGraphics g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (Compat.showsPauseMenu((PauseScreen) (Object) this)) StatusBadge.render(new Gfx(g));
    }
}
