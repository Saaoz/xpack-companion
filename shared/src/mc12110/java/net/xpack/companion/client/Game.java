package net.xpack.companion.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.StatType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/**
 * Appels du jeu hors interface qui ne s'écrivent pas pareil selon la version : registres,
 * commandes, textes. Version 1.21.11 : {@code ResourceLocation} remplace {@code ResourceLocation}, l'écran de
 * chargement du terrain est {@code LevelLoadingScreen}, {@code Screenshot.grab} prend une échelle.
 * Voir le {@code Game} de shared/src/main.
 */
public final class Game {
    private Game() {}

    static ResourceLocation itemId(Item item) {
        return BuiltInRegistries.ITEM.getKey(item);
    }

    static ResourceLocation blockId(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block);
    }

    /** Peut lever {@code UnsupportedOperationException} pour un menu sans type enregistré. */
    static ResourceLocation menuId(MenuType<?> type) {
        return BuiltInRegistries.MENU.getKey(type);
    }

    static ResourceLocation statTypeId(StatType<?> type) {
        return BuiltInRegistries.STAT_TYPE.getKey(type);
    }

    /** Commande envoyée au serveur comme si le joueur l'avait tapée (sans « / »). */
    static void sendCommand(ClientPacketListener connection, String command) {
        connection.sendCommand(command);
    }

    /** Texte traduit, avec {@code fallback} si la langue du jeu n'a pas la clé. */
    static MutableComponent translatable(String key, String fallback, Object... args) {
        return Component.translatableWithFallback(key, fallback, args);
    }

    /** Partie solo (serveur intégré), ouverte ou non au réseau local. */
    public static boolean isSingleplayer(Minecraft mc) {
        return mc.isSingleplayer();
    }

    static SoundEvent noteBell() {
        return SoundEvents.NOTE_BLOCK_BELL.value();
    }

    static SoundEvent noteChime() {
        return SoundEvents.NOTE_BLOCK_CHIME.value();
    }

    /** Texte brut. Les versions avant la 1.19 n'ont pas {@code Component.literal} : elles ont leur propre {@code Game}. */
    /** Écran de chargement du terrain (entrée dans le monde, changement de dimension) : le chrono du speedrun n'y avance pas. */
    static boolean isLoadingScreen(net.minecraft.client.gui.screens.Screen screen) {
        return screen instanceof net.minecraft.client.gui.screens.LevelLoadingScreen;
    }

    public static MutableComponent literal(String text) {
        return Component.literal(text);
    }

    /** Texte vide. */
    public static MutableComponent empty() {
        return Component.empty();
    }

    /** Texte traduit sans texte de secours ({@code Component.translatable}). */
    public static MutableComponent translatableKey(String key, Object... args) {
        return Component.translatable(key, args);
    }


    /** Commande exécutée par le serveur intégré, sans afficher sa sortie (test de bout en bout seulement). */
    static void runServerCommand(net.minecraft.client.server.IntegratedServer server, String command) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
    }
    /** Son « améthyste » des succès (bloc d'améthyste, 1.17+). */
    static SoundEvent amethystChime() {
        return SoundEvents.AMETHYST_BLOCK_CHIME;
    }

    static net.minecraft.world.entity.player.Inventory inventory(net.minecraft.world.entity.player.Player player) {
        return player.getInventory();
    }

    static net.minecraft.world.entity.player.Abilities abilities(net.minecraft.world.entity.player.Player player) {
        return player.getAbilities();
    }

    /** Objet tenu au curseur dans un menu ouvert. */
    static net.minecraft.world.item.ItemStack carried(net.minecraft.world.entity.player.Player player) {
        return player.containerMenu.getCarried();
    }

    /** Capture d'écran dans {@code screenshots/} (test de bout en bout seulement). */
    static void screenshot(Minecraft mc, String name, java.util.function.Consumer<Component> done) {
        net.minecraft.client.Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), 1, done);
    }
}
