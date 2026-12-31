package net.xpack.companion.legacy;

import net.minecraft.client.gui.Gui;

/**
 * L'engrenage du bouton XPack, dessiné en pixels et non écrit « ⚙ » : un modpack peut remplacer la police du
 * jeu (Smooth Font et « Odin Rounded » dans Sky Factory 4) par une police sans ce symbole, et le bouton restait vide.
 */
public final class GearIcon {
    private static final String[] PIXELS = {
        "....##....",
        ".##.##.##.",
        ".########.",
        "..##..##..",
        "###....###",
        "###....###",
        "..##..##..",
        ".########.",
        ".##.##.##.",
        "....##....",
    };
    private static final int SIZE = PIXELS.length;

    private GearIcon() {}

    /** Dessine l'engrenage au milieu d'un bouton, avec l'ombre et les couleurs d'un texte de bouton. */
    public static void draw(int x, int y, int width, int height, boolean hovered) {
        int left = x + (width - SIZE) / 2, top = y + (height - SIZE) / 2;
        int color = hovered ? 0xFFFFA0 : 0xE0E0E0;
        paint(left + 1, top + 1, 0xFF000000 | (color & 0xFCFCFC) >> 2);
        paint(left, top, 0xFF000000 | color);
    }

    private static void paint(int left, int top, int argb) {
        for (int row = 0; row < SIZE; row++) {
            String line = PIXELS[row];
            for (int from = line.indexOf('#'); from >= 0; ) {
                int to = from;
                while (to < SIZE && line.charAt(to) == '#') to++;
                Gui.drawRect(left + from, top + row, left + to, top + row + 1, argb);
                from = line.indexOf('#', to);
            }
        }
    }
}
