package net.xpack.companion.mixin;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundAwardStatsPacket;
import net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket;
import net.minecraft.stats.Stat;
import net.xpack.companion.client.XPackClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Statistiques (#36) et ramassages (#128), version 1.19.2. Les commandes tapées ne passent pas
 * encore par {@code ClientPacketListener} en 1.19.2 : elles sont dans {@link LocalPlayerMixin}.
 */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
    // Utiles aux succès, pas à l'anti-triche (require = 0 : si le point d'injection a changé, le jeu démarre quand même).
    /** Atteint uniquement sur le thread client (le premier passage relance la méthode sur ce thread). */
    @Inject(method = "handleAwardStats", at = @At("TAIL"), require = 0)
    private void xpack$afterStats(ClientboundAwardStatsPacket packet, CallbackInfo ci) {
        Map<Stat<?>, Integer> stats = new HashMap<>();
        packet.getStats().forEach(stats::put);
        XPackClient.onStats(stats);
    }

    /** Ramassage d'un objet (#128). Au premier passage (thread réseau), la méthode se relance sur le thread client : on attend celui-là. */
    @Inject(method = "handleTakeItemEntity", at = @At("HEAD"), require = 0)
    private void xpack$beforeTakeItem(ClientboundTakeItemEntityPacket packet, CallbackInfo ci) {
        if (Minecraft.getInstance().isSameThread()) XPackClient.onTakeItem(packet.getItemId(), packet.getPlayerId(), packet.getAmount());
    }
}
