package net.xpack.companion.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.level.Level;

/**
 * Quelques appels du jeu dont la forme change dans les versions récentes (événements de clic, touches,
 * profil du joueur, permissions) : regroupés ici pour que le reste du code reste commun. Ici,
 * Minecraft 1.21.4 (celle de mc12104) ; en 1.21.5 les événements de clic et de survol deviennent des {@code record} (seule différence : mc12105) ; la 1.21.11 a son propre {@code Versioned} (même chemin dans
 * {@code shared/src/mc12111}). Charnière facultative : une couche qui n'en a pas besoin ne la remplace pas.
 */
final class Versioned {
    private Versioned() {}

    /** Nom de la version du jeu, ex. « 1.21.1 ». */
    static String gameVersion() {
        return SharedConstants.getCurrentVersion().getName();
    }

    /** Identifiant de la dimension du joueur, ex. « minecraft:overworld ». */
    static String dimensionName(Level level) {
        return level.dimension().location().toString();
    }

    /** Nom d'une touche (« key.keyboard.f6 »), comme dans {@code options.txt}. */
    static String keyName(int keyCode, int scanCode) {
        return InputConstants.getKey(keyCode, scanCode).getName();
    }

    /** Touche {@code digit} (0 à 9) du pavé numérique : touches du chrono par défaut. */
    static InputConstants.Key keypad(int digit) {
        return InputConstants.Type.KEYSYM.getOrCreate(org.lwjgl.glfw.GLFW.GLFW_KEY_KP_0 + digit);
    }

    /** Échap (code de touche reçu par un écran). */
    static boolean isEscape(int keyCode) {
        return keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE;
    }

    /** Touche du clavier maintenue enfoncée à cet instant. */
    static boolean isKeyDown(Minecraft mc, InputConstants.Key key) {
        return key.getType() == InputConstants.Type.KEYSYM && InputConstants.isKeyDown(mc.getWindow().getWindow(), key.getValue());
    }

    /** Le joueur peut-il taper des commandes d'opérateur (niveau 2) ? Sur un serveur distant, d'après le niveau reçu. */
    static boolean canUseCommands(Minecraft mc) {
        return mc.player.hasPermissions(2);
    }

    /** Nom du joueur connecté (profil de la partie). */
    static String playerName(Minecraft mc) {
        return mc.player.getGameProfile().getName();
    }

    /** Les autres joueurs de la liste du client (Tab) : identifiant, nom. */
    static Map<String, String> otherPlayers(Minecraft mc) {
        Map<String, String> others = new HashMap<>();
        for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
            com.mojang.authlib.GameProfile profile = info.getProfile();
            if (!profile.getId().equals(mc.player.getUUID())) others.put(profile.getId().toString(), profile.getName());
        }
        return others;
    }

    /** Exécute plus tard sur le thread client (toujours mis en file : l'écran de chat se ferme d'abord). */
    static void later(Minecraft mc, Runnable task) {
        // schedule, pas execute : sur le thread du jeu, execute lance la tâche tout de suite, et l'écran ouvert était aussitôt
        // refermé par le chat (commande /xpack tapée) ou le sélecteur de F3+F4 (vu par les tests Docker, #54).
        mc.schedule(task);
    }

    /** Ligne ajoutée au chat par le client (pas un message du serveur). */
    static void chat(Minecraft mc, Component message) {
        mc.gui.getChat().addMessage(message);
    }

    /** Nom de la difficulté, ex. « normal » (badge de difficulté, #116). */
    static String difficultyName(net.minecraft.world.Difficulty difficulty) {
        return difficulty.getKey();
    }

    static Style clickRunCommand(Style style, String command) {
        return style.withClickEvent(new ClickEvent.RunCommand(command));
    }

    static Style clickSuggestCommand(Style style, String command) {
        return style.withClickEvent(new ClickEvent.SuggestCommand(command));
    }

    static Style clickOpenFile(Style style, String path) {
        return style.withClickEvent(new ClickEvent.OpenFile(path));
    }

    static Style hoverText(Style style, Component text) {
        return style.withHoverEvent(new HoverEvent.ShowText(text));
    }

    /** Commande lancée par un clic sur ce style, ou null (tests Docker, SmokeInputs). */
    static String clickCommand(net.minecraft.network.chat.Style style) {
        ClickEvent e = style == null ? null : style.getClickEvent();
        return e instanceof ClickEvent.RunCommand ? ((ClickEvent.RunCommand) e).command() : null;
    }
}
