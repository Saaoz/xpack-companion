package net.xpack.companion.mixin;

import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.xpack.companion.client.Compat;
import net.xpack.companion.client.Game;
import net.xpack.companion.client.PauseBlock;
import net.xpack.companion.client.SettingsScreen;
import net.xpack.companion.client.TeamScreen;
import net.xpack.companion.client.Widgets;
import net.xpack.companion.client.Texts;
import net.xpack.companion.client.XPackClient;
import net.xpack.companion.core.PauseButtonLayout;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Bouton ⚙ du menu pause (en haut à gauche, ou où le joueur l'a mis, #78) : réglages XPack sans passer par la liste des mods. En
 * multijoueur (serveur ou LAN), bouton Équipe XPack à côté (#145). Version 1.16.5 : {@code addButton}
 * (pas encore d'{@code addRenderableWidget}). Voir le {@code PauseScreenMixin} de shared/commun.
 */
@Mixin(PauseScreen.class)
public abstract class PauseScreenMixin extends Screen {
    protected PauseScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void xpack$settingsButton(CallbackInfo ci) {
        PauseScreen self = (PauseScreen) (Object) this;
        if (!Compat.showsPauseMenu(self) || XPackClient.core() == null) return;
        XPackClient.core().onPauseMenu();
        // Un seul bloc (⚙, Équipe, badge), à la place choisie par le joueur dans les réglages (#78) ; par défaut en haut à gauche.
        boolean team = !(Game.isSingleplayer(minecraft) && (minecraft.getSingleplayerServer() == null || !minecraft.getSingleplayerServer().isPublished()));
        PauseButtonLayout.Layout block = PauseBlock.place(minecraft, width, height, team);
        PauseBlock.gear(addButton(Widgets.button(Game.literal("⚙"), b -> minecraft.setScreen(new SettingsScreen(self)), block.gear.x, block.gear.y, block.gear.width, 20, Texts.tr("xpack.settings.open"))));
        if (!team) return;
        PauseBlock.team(addButton(Widgets.button(Texts.tr("xpack.team.button"), b -> minecraft.setScreen(new TeamScreen(self)), block.team.x, block.team.y, block.team.width, 20, Texts.tr("xpack.team.title"))));
    }
}
