package net.xpack.companion.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.xpack.companion.core.XPackCore;

/** Pastille 🟢 comptabilisé / 🟡 hors-ligne ou non lié / 🔴 non comptabilisé (#39). */
public final class StatusBadge {
    private static boolean logged;

    private StatusBadge() {}

    public static void render(Gfx g) {
        XPackCore core = XPackClient.core();
        if (core == null || !core.config().badge) return;
        XPackCore.Status status = core.status();
        final int color;
        switch (status) {
            case COUNTED:
                color = 0x55FF55;
                break;
            case OFFLINE:
            case UNLINKED:
                color = 0xFFD24A;
                break;
            case NOT_COUNTED:
                color = 0xFF5555;
                break;
            case DISABLED:
            case PRACTICE:
                color = 0x888888;
                break;
            case STARTED_LATE:
            case TRACKING_STOPPED:
                color = 0xFF5555;
                break;
            default:
                throw new IllegalStateException(String.valueOf(status));
        }
        Minecraft mc = Minecraft.getInstance();
        MutableComponent label = Game.literal("● ").withStyle(s -> s.withColor(net.minecraft.network.chat.TextColor.fromRgb(color)))
                .append(Game.literal("XPack · ").withStyle(ChatFormatting.WHITE))
                .append(Texts.tr("xpack.badge." + status.name().toLowerCase(java.util.Locale.ROOT)).withStyle(ChatFormatting.GRAY));
        // Réponse du serveur sur le modpack (#4) : rien tant qu'il ne l'a pas donnée.
        Boolean recognized = status == XPackCore.Status.COUNTED ? core.modpackRecognized() : null;
        if (recognized != null) {
            label = label.copy().append(Game.literal(" · ").withStyle(ChatFormatting.DARK_GRAY))
                    .append(Texts.tr(recognized ? "xpack.badge.modpack_recognized" : "xpack.badge.modpack_unrecognized").withStyle(recognized ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
        }
        // À droite du bouton ⚙ (PauseScreenMixin).
        g.text(mc.font, label, 28, 10, 0xFFFFFF);
        if (!logged) {
            logged = true;
            SmokeTest.log("badge rendered status=" + status);
        }
    }
}
