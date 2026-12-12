package net.xpack.companion.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.xpack.companion.core.XPackCore;
import net.xpack.companion.mixin.PauseScreenAccessor;

/**
 * Appels Minecraft qui changent d'une version à l'autre — ici 1.19.2 (Forge). Proche de la 1.20.1
 * ({@code shared/src/mc1201}) ; le dessin des écrans est dans {@code Gfx} et {@code XScreen} de ce dossier.
 */
public final class Compat {
    private Compat() {}

    /** Pas de {@code ConfirmLinkScreen.confirmLinkNow} en 1.19.2 : même écran de confirmation, construit ici. */
    static void openLink(Screen parent, String url) {
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(new ConfirmLinkScreen(open -> {
            if (open) Util.getPlatform().openUri(url);
            mc.setScreen(parent);
        }, url, true));
    }

    /** Menu pause complet (pas l'écran réduit de F3+Échap) : pas de méthode publique en 1.19.2. */
    public static boolean showsPauseMenu(PauseScreen screen) {
        try {
            return ((PauseScreenAccessor) screen).xpack$showPauseMenu();
        } catch (ClassCastException | LinkageError e) {
            return false; // mixin facultatif non appliqué : ni badge ni bouton dans le menu pause, le mod fonctionne sans
        }
    }

    static String userUuid(Minecraft mc) {
        return mc.getUser().getGameProfile().getId().toString();
    }

    /**
     * Catalogue des progrès affichables (#80). Solo : l'arbre complet du serveur intégré, progrès
     * cachés compris. Multijoueur : ce que le serveur a rendu visible au client (il complète au fil du jeu).
     */
    static List<XPackCore.AdvancementInfo> advancementCatalog(Minecraft mc) {
        IntegratedServer server = mc.getSingleplayerServer();
        Iterable<Advancement> all = server != null
                ? server.getAdvancements().getAllAdvancements()
                : mc.getConnection() != null ? mc.getConnection().getAdvancements().getAdvancements().getAllAdvancements() : java.util.Collections.<Advancement>emptyList();
        List<XPackCore.AdvancementInfo> out = new ArrayList<>();
        for (Advancement a : all) {
            DisplayInfo d = a.getDisplay();
            if (d == null) continue;
            out.add(new XPackCore.AdvancementInfo(a.getId().toString(), a.getParent() == null ? null : a.getParent().getId().toString(), d.getTitle().getString(),
                    d.getDescription().getString(), d.getFrame().getName(), Registry.ITEM.getKey(d.getIcon().getItem()).toString(), d.isHidden()));
        }
        return out;
    }

    /** Pile d'un objet par son identifiant (#189) ; null si inconnu. */
    static ItemStack stackOf(String id) {
        ResourceLocation key = ResourceLocation.tryParse(id);
        return key == null ? null : Registry.ITEM.getOptional(key).map(ItemStack::new).orElse(null);
    }

    static boolean allowCommands(IntegratedServer server) {
        return server.getWorldData().getAllowCommands();
    }

    /** Durée d'affichage (pas d'option d'accessibilité de durée en 1.19.2). */
    static double toastTime(ToastComponent toasts, long ms) {
        return ms;
    }

    // Tests Docker (SmokeInputs, #54) : vraies entrées clavier et souris.

    /** Échelle de l'interface (pixels de la fenêtre par unité d'interface). */
    static double guiScale(net.minecraft.client.Minecraft mc) {
        return mc.getWindow().getGuiScale();
    }

    /** Style du texte du chat sous ce point de l'interface (chat ouvert), ou null. */
    static net.minecraft.network.chat.Style chatStyleAt(net.minecraft.client.Minecraft mc, double x, double y) {
        return mc.gui.getChat().getClickedComponentStyleAt(x, y);
    }

}
