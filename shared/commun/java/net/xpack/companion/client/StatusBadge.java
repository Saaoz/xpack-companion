package net.xpack.companion.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.xpack.companion.core.PauseButtonLayout;
import net.xpack.companion.core.XPackCore;

/** Pastille 🟢 comptabilisé / 🟡 hors-ligne ou non lié / 🔴 non comptabilisé (#39). */
public final class StatusBadge {
    private static boolean logged;

    private StatusBadge() {}

    /** Texte du badge (pastille, « XPack · », état, reconnaissance du modpack), ou null quand il est coupé (réglage) ou sans mod. */
    static MutableComponent label() {
        XPackCore core = XPackClient.core();
        if (core == null || !core.config().badge) return null;
        XPackCore.Status status = core.status();
        // Réponse du serveur sur le modpack (#4) : rien tant qu'il ne l'a pas donnée.
        return label(status, status == XPackCore.Status.COUNTED ? core.modpackRecognized() : null);
    }

    private static MutableComponent label(XPackCore.Status status, Boolean recognized) {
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
        MutableComponent label = Game.literal("● ").withStyle(s -> s.withColor(net.minecraft.network.chat.TextColor.fromRgb(color)))
                .append(Game.literal("XPack · ").withStyle(ChatFormatting.WHITE))
                .append(Texts.tr("xpack.badge." + status.name().toLowerCase(java.util.Locale.ROOT)).withStyle(ChatFormatting.GRAY));
        if (recognized != null) {
            label = label.copy().append(Game.literal(" · ").withStyle(ChatFormatting.DARK_GRAY))
                    .append(Texts.tr(recognized ? "xpack.badge.modpack_recognized" : "xpack.badge.modpack_unrecognized").withStyle(recognized ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
        }
        return label;
    }

    /**
     * Largeur réservée au badge dans le bloc du menu pause, 0 quand il n'est pas affiché. C'est celle du plus long de
     * ses textes (tous les états, avec ou sans réponse du serveur sur le modpack) : le texte change pendant que
     * l'écran est ouvert, et le bloc ne doit pas bouger avec lui (à droite, la place du bouton ⚙ en dépend).
     */
    static int width(Minecraft mc) {
        XPackCore core = XPackClient.core();
        if (core == null || !core.config().badge) return 0;
        int max = 0;
        for (XPackCore.Status status : XPackCore.Status.values()) {
            for (Boolean recognized : new Boolean[] {null, Boolean.TRUE, Boolean.FALSE}) max = Math.max(max, mc.font.width(label(status, recognized)));
        }
        return max;
    }

    /** Dessine le badge à la place que le bloc XPack lui donne dans le menu pause ({@link PauseBlock}), à côté du bouton ⚙. */
    public static void render(Gfx g) {
        Minecraft mc = Minecraft.getInstance();
        MutableComponent label = label();
        if (label == null) return;
        PauseButtonLayout.Item at = PauseBlock.badge(mc, g.width(), g.height());
        if (at == null) return;
        // À droite du bouton, le badge est collé contre lui (texte aligné à droite de sa place) ; à gauche, contre le ⚙.
        int x = PauseBlock.rightSide() ? at.x + at.width - mc.font.width(label) : at.x;
        g.text(mc.font, label, x, at.y, 0xFFFFFF);
        if (!logged) {
            logged = true;
            SmokeTest.log("badge rendered status=" + XPackClient.core().status());
        }
    }
}
