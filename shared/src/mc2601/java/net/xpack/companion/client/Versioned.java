package net.xpack.companion.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.level.Level;

/**
 * Version 26.x de {@code Versioned} : comme en 1.21.11 (shared/src/mc12111), sauf le chat
 * ({@code ChatComponent.addClientSystemMessage}) et le nom de la difficulté ({@code getSerializedName}).
 */
final class Versioned {
    private Versioned() {}

    static String gameVersion() {
        return net.minecraft.SharedConstants.getCurrentVersion().name();
    }

    static String dimensionName(Level level) {
        return level.dimension().identifier().toString();
    }

    static String keyName(int keyCode, int scanCode) {
        return InputConstants.getKey(new KeyEvent(keyCode, scanCode, 0)).getName();
    }

    /** Touche {@code digit} (0 à 9) du pavé numérique : touches du chrono par défaut. */
    static InputConstants.Key keypad(int digit) {
        return InputConstants.Type.KEYSYM.getOrCreate(org.lwjgl.glfw.GLFW.GLFW_KEY_KP_0 + digit);
    }

    /** Échap (code de touche reçu par un écran). */
    static boolean isEscape(int keyCode) {
        return keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE;
    }

    static boolean isKeyDown(Minecraft mc, InputConstants.Key key) {
        return key.getType() == InputConstants.Type.KEYSYM && InputConstants.isKeyDown(mc.getWindow(), key.getValue());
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
        mc.gui.getChat().addClientSystemMessage(message);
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
        mc.gui.getChat().captureClickableText(finder, mc.getWindow().getGuiScaledHeight(), mc.gui.getGuiTicks(),
                net.minecraft.client.gui.components.ChatComponent.DisplayMode.FOREGROUND);
        return finder.result();
    }
}
