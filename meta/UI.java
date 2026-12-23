package meta;
import net.minecraft.client.gui.DrawContext;

final class UI {
    /** Rounded rectangle drawn without overlaps, so translucent colors stay even. */
    static void round(DrawContext c, int x, int y, int w, int h, int color) {
        int r = Math.min(4, h / 2);
        int[] inset = {4, 2, 1, 1};
        for (int i = 0; i < r; i++) {
            c.fill(x + inset[i], y + i, x + w - inset[i], y + i + 1, color);
            c.fill(x + inset[i], y + h - i - 1, x + w - inset[i], y + h - i, color);
        }
        c.fill(x, y + r, x + w, y + h - r, color);
    }
}
