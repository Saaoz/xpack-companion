package net.xpack.companion.mixin;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.xpack.companion.client.XPackClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Commandes tapées (#44), version 1.19.2 : elles partent du joueur. {@code commandSigned} = le chat ;
 * {@code commandUnsigned} = F3+F4, F3+N et les liens cliquables du chat. Même rôle que les
 * crochets {@code sendCommand} / {@code sendUnsignedCommand} de la 1.20.1 (obligatoire : anti-triche).
 */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
    @Inject(method = "commandSigned", at = @At("HEAD"), cancellable = true)
    private void xpack$beforeCommand(String command, Component preview, CallbackInfo ci) {
        if (XPackClient.handleLocalCommand(command)) {
            ci.cancel(); // /xpack … : traité dans le client, jamais envoyé au serveur
            return;
        }
        LocalPlayer self = (LocalPlayer) (Object) this;
        if (!XPackClient.beforeCommand(command, c -> self.commandSigned(c, null))) ci.cancel();
    }

    @Inject(method = "commandUnsigned", at = @At("HEAD"), cancellable = true)
    private void xpack$beforeUnsignedCommand(String command, CallbackInfoReturnable<Boolean> cir) {
        // Aussi le chemin des liens cliquables du chat (« Contacter le support » → /xpack support).
        if (XPackClient.handleLocalCommand(command)) {
            cir.setReturnValue(true);
            return;
        }
        LocalPlayer self = (LocalPlayer) (Object) this;
        if (!XPackClient.beforeCommand(command, self::commandUnsigned)) cir.setReturnValue(false);
    }
}
