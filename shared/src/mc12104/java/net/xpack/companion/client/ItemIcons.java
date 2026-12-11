package net.xpack.companion.client;

import net.minecraft.client.Minecraft;
import net.xpack.companion.core.XPackCore;

/**
 * Icônes d'objets (#189), version 1.21.11 : <b>pas de rendu hors écran pour l'instant</b>. Depuis la
 * 1.21.6 le jeu dessine l'interface en deux temps (état de rendu, puis {@code GuiRenderer} qui ne cible que
 * la cible principale) et il n'existe plus d'équivalent simple du rendu d'un objet dans une image : le code
 * des versions précédentes (cible de rendu, matrice de projection, {@code GuiGraphics} privé) n'a plus de
 * sens ici. Le client ne répond donc à aucune demande d'icône : le serveur garde les icônes qu'il lit
 * lui-même dans les fichiers du modpack, les autres restent le losange du site. Voir le {@code ItemIcons}
 * de shared/src/main pour le comportement des autres versions.
 */
final class ItemIcons {
    private ItemIcons() {}

    static void tick(Minecraft mc, XPackCore core) {}
}
