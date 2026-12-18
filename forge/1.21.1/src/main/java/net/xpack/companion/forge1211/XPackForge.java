package net.xpack.companion.forge1211;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Point d'entrée Forge 1.21.1. Le mod ne fait rien sur un serveur dédié, et un serveur n'a pas
 * besoin de l'avoir pour accepter le joueur (mods.toml : displayTest IGNORE_ALL_VERSION).
 */
@Mod("xpack")
public final class XPackForge {
    public XPackForge() {
        // Classe à part : les classes du client ne sont jamais chargées sur un serveur dédié.
        if (FMLEnvironment.dist == Dist.CLIENT) XPackForgeClient.init();
    }
}
