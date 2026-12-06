package net.xpack.companion.forge1165;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.ExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.network.FMLNetworkConstants;
import org.apache.commons.lang3.tuple.Pair;

/**
 * Point d'entrée Forge 1.16.5. Le mod ne fait rien sur un serveur dédié, et un serveur n'a pas
 * besoin de l'avoir pour accepter le joueur.
 */
@Mod("xpack")
public final class XPackForge {
    public XPackForge() {
        ModLoadingContext.get().registerExtensionPoint(ExtensionPoint.DISPLAYTEST,
                () -> Pair.of(() -> FMLNetworkConstants.IGNORESERVERONLY, (remote, isServer) -> true));
        // Classe à part : les classes du client ne sont jamais chargées sur un serveur dédié.
        if (FMLEnvironment.dist == Dist.CLIENT) XPackForgeClient.init();
    }
}
