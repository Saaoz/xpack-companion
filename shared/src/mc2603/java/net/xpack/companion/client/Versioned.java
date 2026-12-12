package net.xpack.companion.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.level.Level;

/**
 * Version 26.3 et plus de {@code Versioned} : comme en 26.2 (shared/src/mc2602), mais la fenêtre passe de GLFW à SDL3 :
 * les touches du clavier sont des codes SDL ({@code InputConstants.KEY_*}, type {@code KEYBOARD} au lieu de
 * {@code KEYSYM}), {@code KeyEvent} porte un {@code keycode} au lieu du {@code scancode} et
 * {@code InputConstants.isKeyDown} lit l'état du clavier sans la fenêtre. Les noms des touches
 * ({@code key.keyboard.keypad.1}…) ne changent pas : les réglages déjà enregistrés restent valables.
 */
final class Versioned {
    private Versioned() {}

    static String gameVersion() {
        return net.minecraft.SharedConstants.getCurrentVersion().name();
    }

    static String dimensionName(Level level) {
        return level.dimension().identifier().toString();
    }

    /**
     * Nom d'une touche, d'après son premier code ({@code KeyEvent.key()}), comme {@code InputConstants.getKey(KeyEvent)}.
     * Sans construire de {@code KeyEvent}, dont le constructeur change en 26.4 : ce fichier sert aussi à la 26.4.
     */
    static String keyName(int key, int keycode) {
        return InputConstants.Type.KEYBOARD.getOrCreate(key).getName();
    }

    /** Les codes SDL du pavé numérique ne se suivent pas (0 est après 9). */
    private static final int[] KEYPAD = {InputConstants.KEY_NUMPAD0, InputConstants.KEY_NUMPAD1, InputConstants.KEY_NUMPAD2,
            InputConstants.KEY_NUMPAD3, InputConstants.KEY_NUMPAD4, InputConstants.KEY_NUMPAD5, InputConstants.KEY_NUMPAD6,
            InputConstants.KEY_NUMPAD7, InputConstants.KEY_NUMPAD8, InputConstants.KEY_NUMPAD9};

    /** Touche {@code digit} (0 à 9) du pavé numérique : touches du chrono par défaut. */
    static InputConstants.Key keypad(int digit) {
        return InputConstants.Type.KEYBOARD.getOrCreate(KEYPAD[digit]);
    }

    /** Échap (code de touche reçu par un écran). */
    static boolean isEscape(int keyCode) {
        return keyCode == InputConstants.KEY_ESCAPE;
    }

    static boolean isKeyDown(Minecraft mc, InputConstants.Key key) {
        return key.getType() == InputConstants.Type.KEYBOARD && InputConstants.isKeyDown(key.getValue());
    }

    static boolean canUseCommands(Minecraft mc) {
        return mc.player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }

    static String playerName(Minecraft mc) {
        return mc.player.getGameProfile().name();
    }

    static Map<String, String> otherPlayers(Minecraft mc) {
        Map<String, String> others = new HashMap<>();
        for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
            com.mojang.authlib.GameProfile profile = info.getProfile();
            if (!profile.id().equals(mc.player.getUUID())) others.put(profile.id().toString(), profile.name());
        }
        return others;
    }

    static void later(Minecraft mc, Runnable task) {
        mc.schedule(task);
    }

    /** Ligne ajoutée au chat par le client (pas un message du serveur). */
    static void chat(Minecraft mc, Component message) {
        mc.gui.hud.getChat().addClientSystemMessage(message);
    }

    /** Nom de la difficulté, ex. « normal » (badge de difficulté, #116). */
    static String difficultyName(net.minecraft.world.Difficulty difficulty) {
        return difficulty.getSerializedName();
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

    /** Style du texte du chat sous ce point (chat ouvert), comme ChatScreen.mouseClicked (tests Docker, SmokeInputs). */
    static net.minecraft.network.chat.Style chatStyleAt(net.minecraft.client.Minecraft mc, double x, double y) {
        net.minecraft.client.gui.ActiveTextCollector.ClickableStyleFinder finder = new net.minecraft.client.gui.ActiveTextCollector.ClickableStyleFinder(mc.font, (int) x, (int) y);
        mc.gui.hud.getChat().captureClickableText(finder, mc.getWindow().getGuiScaledHeight(), mc.gui.hud.getGuiTicks(),
                net.minecraft.client.gui.components.ChatComponent.DisplayMode.FOREGROUND);
        return finder.result();
    }
}
