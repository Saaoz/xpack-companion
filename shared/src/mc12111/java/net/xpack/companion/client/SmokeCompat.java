package net.xpack.companion.client;

/** Appels du test Docker ({@link SmokeInputs}) qui changent selon la version : ici 1.21.11 et 26.x (NameAndId). */
final class SmokeCompat {
    private SmokeCompat() {}

    /** Opérateur ou non (F3+F4 le demande) : la commande /op n'existe pas sur le serveur intégré. À appeler sur le thread du serveur. */
    static void setOp(net.minecraft.client.server.IntegratedServer server, boolean op) {
        for (net.minecraft.server.level.ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (op) server.getPlayerList().op(new net.minecraft.server.players.NameAndId(p.getGameProfile()));
            else server.getPlayerList().deop(new net.minecraft.server.players.NameAndId(p.getGameProfile()));
        }
    }
}
