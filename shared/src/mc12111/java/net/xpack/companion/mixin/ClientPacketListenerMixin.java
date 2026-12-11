package net.xpack.companion.mixin;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundAwardStatsPacket;
import net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket;
import net.minecraft.stats.Stat;
import net.xpack.companion.client.XPackClient;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Commandes tapées (#44) et statistiques (#36), version 1.21.11. {@code sendUnsignedCommand} n'existe plus :
 * les commandes sans signature venues d'un clic dans le chat passent par {@code sendUnattendedCommand}
 * (le jeu peut demander confirmation avant de l'envoyer). Pas de F3+F4 ici : il n'envoie pas de commande.
 */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
    @Inject(method = "sendCommand", at = @At("HEAD"), cancellable = true)
    private void xpack$beforeCommand(String command, CallbackInfo ci) {
        if (XPackClient.handleLocalCommand(command)) {
            ci.cancel(); // /xpack … : traité dans le client, jamais envoyé au serveur
            return;
        }
        ClientPacketListener self = (ClientPacketListener) (Object) this;
        if (!XPackClient.beforeCommand(command, self::sendCommand)) ci.cancel();
    }

    @Inject(method = "sendUnattendedCommand", at = @At("HEAD"), cancellable = true)
    private void xpack$beforeUnattendedCommand(String command, @Nullable Screen screen, CallbackInfo ci) {
        // Le chemin des liens cliquables du chat (« Contacter le support » → /xpack support).
        if (XPackClient.handleLocalCommand(command)) {
            ci.cancel();
            return;
        }
        ClientPacketListener self = (ClientPacketListener) (Object) this;
        if (!XPackClient.beforeCommand(command, c -> self.sendUnattendedCommand(c, screen))) ci.cancel();
    }

    // Statistiques et ramassages : utiles aux succès, pas à l'anti-triche (require = 0 : si le point d'injection a changé, le jeu démarre quand même).
    /** Atteint uniquement sur le thread client (le premier passage relance la méthode sur ce thread). */
    @Inject(method = "handleAwardStats", at = @At("TAIL"), require = 0)
    private void xpack$afterStats(ClientboundAwardStatsPacket packet, CallbackInfo ci) {
        Map<Stat<?>, Integer> stats = new HashMap<>();
        packet.stats().forEach(stats::put);
        XPackClient.onStats(stats);
    }

    /** Ramassage d'un objet (#128). Au premier passage (thread réseau), la méthode se relance sur le thread client : on attend celui-là. */
    @Inject(method = "handleTakeItemEntity", at = @At("HEAD"), require = 0)
    private void xpack$beforeTakeItem(ClientboundTakeItemEntityPacket packet, CallbackInfo ci) {
        if (Minecraft.getInstance().isSameThread()) XPackClient.onTakeItem(packet.getItemId(), packet.getPlayerId(), packet.getAmount());
    }
}
