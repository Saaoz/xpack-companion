package net.xpack.companion.client;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.StatType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/**
 * Appels du jeu hors interface, version 1.16.5 (comme la 1.18.2) : registres dans {@code Registry} (pas encore
 * {@code BuiltInRegistries}), commandes envoyées par le joueur (pas encore
 * {@code ClientPacketListener.sendCommand}). En plus pour la 1.16.5 : inventaire, capacités et objet
 * au curseur sont des champs du joueur, pas de son d'améthyste (1.17), autre signature de capture d'écran. Voir le {@code Game} de shared/src/main.
 */
public final class Game {
    /** {@code %s}, {@code %1$s}, {@code %d} et {@code %%}, comme les fichiers de langue du jeu. */
    private static final Pattern FORMAT = Pattern.compile("%(?:(\\d+)\\$)?([sd%])");

    private Game() {}

    static ResourceLocation itemId(Item item) {
        return Registry.ITEM.getKey(item);
    }

    static ResourceLocation blockId(Block block) {
        return Registry.BLOCK.getKey(block);
    }

    static ResourceLocation menuId(MenuType<?> type) {
        return Registry.MENU.getKey(type);
    }

    static ResourceLocation statTypeId(StatType<?> type) {
        return Registry.STAT_TYPE.getKey(type);
    }

    /** Commande envoyée au serveur comme si le joueur l'avait tapée (sans « / ») : par le chat, où le mod la voit aussi (LocalPlayerMixin). */
    static void sendCommand(ClientPacketListener connection, String command) {
        net.minecraft.client.player.LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) player.chat("/" + command);
    }

    /**
     * Texte traduit, avec {@code fallback} si la langue du jeu n'a pas la clé. Pas de
     * {@code translatableWithFallback} en 1.16.5 : le texte de secours est mis en forme ici.
     */
    static MutableComponent translatable(String key, String fallback, Object... args) {
        MutableComponent out = new TextComponent("");
        Matcher m = FORMAT.matcher(fallback);
        int last = 0;
        int next = 0;
        while (m.find()) {
            if (m.start() > last) out.append(fallback.substring(last, m.start()));
            last = m.end();
            if ("%".equals(m.group(2))) {
                out.append("%");
                continue;
            }
            int index = m.group(1) != null ? Integer.parseInt(m.group(1)) - 1 : next++;
            Object arg = index >= 0 && index < args.length ? args[index] : "";
            if (arg instanceof Component) out.append(((Component) arg).copy());
            else out.append(String.valueOf(arg));
        }
        if (last < fallback.length()) out.append(fallback.substring(last));
        return out;
    }

    /** Partie solo (serveur intégré), ouverte ou non au réseau local. */
    public static boolean isSingleplayer(Minecraft mc) {
        return mc.hasSingleplayerServer();
    }

    static SoundEvent noteBell() {
        return SoundEvents.NOTE_BLOCK_BELL;
    }

    static SoundEvent noteChime() {
        return SoundEvents.NOTE_BLOCK_CHIME;
    }

    /** Texte brut : {@code TextComponent} (pas de {@code Component.literal} avant la 1.19). */
    /** Écran de chargement du terrain (entrée dans le monde, changement de dimension) : le chrono du speedrun n'y avance pas. */
    static boolean isLoadingScreen(net.minecraft.client.gui.screens.Screen screen) {
        return screen instanceof net.minecraft.client.gui.screens.ReceivingLevelScreen;
    }

    public static MutableComponent literal(String text) {
        return new TextComponent(text);
    }

    /** Texte vide ({@code TextComponent}). */
    public static MutableComponent empty() {
        return new TextComponent("");
    }

    /** Texte traduit sans texte de secours ({@code Component.translatable}). */
    public static MutableComponent translatableKey(String key, Object... args) {
        return new TranslatableComponent(key, args);
    }


    /** Commande exécutée par le serveur intégré, sans afficher sa sortie (test de bout en bout seulement). */
    static void runServerCommand(net.minecraft.client.server.IntegratedServer server, String command) {
        server.getCommands().performCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
    }
    /** Pas d'améthyste en 1.16.5 (bloc ajouté en 1.17) : le carillon des blocs musicaux le remplace. */
    static SoundEvent amethystChime() {
        return SoundEvents.NOTE_BLOCK_CHIME;
    }

    static net.minecraft.world.entity.player.Inventory inventory(net.minecraft.world.entity.player.Player player) {
        return player.inventory;
    }

    static net.minecraft.world.entity.player.Abilities abilities(net.minecraft.world.entity.player.Player player) {
        return player.abilities;
    }

    /** Objet tenu au curseur dans un menu ouvert. */
    static net.minecraft.world.item.ItemStack carried(net.minecraft.world.entity.player.Player player) {
        return player.inventory.getCarried();
    }

    /** Capture d'écran dans {@code screenshots/} (test de bout en bout seulement). */
    static void screenshot(Minecraft mc, String name, java.util.function.Consumer<Component> done) {
        net.minecraft.client.Screenshot.grab(mc.gameDirectory, name, mc.getWindow().getWidth(), mc.getWindow().getHeight(),
                mc.getMainRenderTarget(), done);
    }
}
