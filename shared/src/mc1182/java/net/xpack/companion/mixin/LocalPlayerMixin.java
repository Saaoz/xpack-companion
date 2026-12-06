package net.xpack.companion.mixin;

import net.minecraft.client.player.LocalPlayer;
import net.xpack.companion.client.XPackClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Commandes tapées (#44), version 1.18.2. Pas de signature des messages ni de méthode séparée pour les
 * commandes : le chat, F3+F4, F3+N et les liens cliquables du chat passent tous par
 * {@code LocalPlayer.chat(String)}, et une commande y arrive avec son « / ». Même rôle que les crochets
 * {@code sendCommand} / {@code sendUnsignedCommand} de la 1.20.1 (obligatoire : anti-triche).
 */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
    @Inject(method = "chat", at = @At("HEAD"), cancellable = true)
    private void xpack$beforeChat(String message, CallbackInfo ci) {
        if (!message.startsWith("/")) return; // un message ordinaire, pas une commande
        String command = message.substring(1);
        if (XPackClient.handleLocalCommand(command)) {
            ci.cancel(); // /xpack … : traité dans le client, jamais envoyé au serveur
            return;
        }
        LocalPlayer self = (LocalPlayer) (Object) this;
        if (!XPackClient.beforeCommand(command, c -> self.chat("/" + c))) ci.cancel();
    }
}
