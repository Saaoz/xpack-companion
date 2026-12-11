package net.xpack.companion.mixin;

import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundChangeGameModePacket;
import net.xpack.companion.client.XPackClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * F3+F4 et F3+N (#44), version 1.21.11 seulement : le jeu n'envoie plus {@code /gamemode …} comme commande
 * mais le paquet {@code ServerboundChangeGameModePacket}. On le présente à l'anti-triche comme la commande
 * qu'il remplace, avec la même alerte avant l'envoi ; s'il est retenu, il repart à la confirmation.
 */
@Mixin(ClientCommonPacketListenerImpl.class)
public abstract class ClientCommonPacketListenerMixin {
    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;)V", at = @At("HEAD"), cancellable = true)
    private void xpack$beforeGameModePacket(Packet<?> packet, CallbackInfo ci) {
        if (!(packet instanceof ServerboundChangeGameModePacket)) return;
        ClientCommonPacketListenerImpl self = (ClientCommonPacketListenerImpl) (Object) this;
        String command = "gamemode " + ((ServerboundChangeGameModePacket) packet).mode().getName();
        if (!XPackClient.beforeCommand(command, c -> self.send(packet))) ci.cancel();
    }
}
