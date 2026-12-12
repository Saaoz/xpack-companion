package net.xpack.companion.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.xpack.companion.core.XPackCore;

/**
 * Appels Minecraft qui changent d'une version à l'autre — ici 26.3 et plus (Fabric) : comme en 26.1
 * (shared/src/mc2601), avec {@code DisplayInfo} et {@code ClientAdvancements} en accesseurs de {@code record}
 * ({@code title()}, {@code tree()}…) et les liens en {@code URI}. Tout le reste du code est commun.
 */
public final class Compat {
    private Compat() {}

    /** Fond des écrans : depuis la 1.21.11, le jeu le dessine avant {@code Screen.render}. */
    static void background(Screen screen, GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {}

    static void openLink(Screen parent, String url) {
        ConfirmLinkScreen.confirmLinkNow(parent, java.net.URI.create(url));
    }

    /** Menu pause complet (pas l'écran réduit de F3+Échap). */
    public static boolean showsPauseMenu(PauseScreen screen) {
        return screen.showsPauseMenu();
    }

    static String userUuid(Minecraft mc) {
        return mc.getUser().getProfileId().toString();
    }

    /**
     * Catalogue des progrès affichables (#80). Solo : l'arbre complet du serveur intégré, progrès
     * cachés compris. Multijoueur : ce que le serveur a rendu visible au client (il complète au fil du jeu).
     */
    static List<XPackCore.AdvancementInfo> advancementCatalog(Minecraft mc) {
        List<XPackCore.AdvancementInfo> out = new ArrayList<>();
        IntegratedServer server = mc.getSingleplayerServer();
        if (server != null) {
            for (AdvancementHolder h : server.getAdvancements().getAllAdvancements()) {
                h.value().display().ifPresent(d -> out.add(info(h.id().toString(), h.value().parent().map(Object::toString).orElse(null), d)));
            }
        } else if (mc.getConnection() != null) {
            for (AdvancementNode node : mc.getConnection().getAdvancements().tree().nodes()) {
                AdvancementHolder h = node.holder();
                String parent = node.parent() == null ? null : node.parent().holder().id().toString();
                h.value().display().ifPresent(d -> out.add(info(h.id().toString(), parent, d)));
            }
        }
        return out;
    }

    private static XPackCore.AdvancementInfo info(String id, String parent, DisplayInfo d) {
        return new XPackCore.AdvancementInfo(id, parent, d.title().getString(), d.description().getString(), d.type().getSerializedName(),
                BuiltInRegistries.ITEM.getKey(d.icon().item().value()).toString(), d.hidden());
    }

    /** Pile d'un objet par son identifiant (#189) ; null si inconnu. */
    static ItemStack stackOf(String id) {
        Identifier key = Identifier.tryParse(id);
        return key == null ? null : BuiltInRegistries.ITEM.getOptional(key).map(ItemStack::new).orElse(null);
    }

    static boolean allowCommands(IntegratedServer server) {
        return server.getWorldData().isAllowCommands();
    }

    // Tests Docker (SmokeInputs, #54) : vraies entrées clavier et souris.

    /** Échelle de l'interface (pixels de la fenêtre par unité d'interface). */
    static double guiScale(net.minecraft.client.Minecraft mc) {
        return mc.getWindow().getGuiScale();
    }

    /** Style du texte du chat sous ce point de l'interface (chat ouvert), ou null. */
    static net.minecraft.network.chat.Style chatStyleAt(net.minecraft.client.Minecraft mc, double x, double y) {
        return Versioned.chatStyleAt(mc, x, y); // le chat a changé de place en 26.2 (gui.hud)
    }

}
