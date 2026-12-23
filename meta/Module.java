package meta;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** One independent feature. HUD modules supply text or override draw. */
public class Module {
    public final String name, category;
    public boolean enabled;
    public int x, y, w, h;
    private final Supplier<List<String>> text;
    public float anim;
    private List<String> cache = List.of();
    private long cachedAt;

    public Module(String name, String category, int x, int y, Supplier<List<String>> text) {
        this.name = name; this.category = category; this.x = x; this.y = y; this.text = text;
    }
    public boolean isHud() { return !category.equals("Movement") && !name.equals("Zoom") && !name.equals("Potato mode") && !name.equals("Crosshair dot") && !name.equals("Hearts above heads"); }

    private long shownAt, drawnAt, changedAt;
    private float cardW;

    public void draw(DrawContext c) {
        var font = MinecraftClient.getInstance().textRenderer;
        long now = System.currentTimeMillis();
        if (now - cachedAt >= 50) { // text and size are only worked out here
            cachedAt = now;
            List<String> next = text.get();
            if (next.isEmpty()) next = List.of(name);
            if (!next.equals(cache) && (name.equals("FPS") || name.equals("Ping") || name.equals("CPS"))) changedAt = now;
            cache = next;
            w = 0;
            for (String s : cache) w = Math.max(w, font.getWidth(s) + 18);
            h = cache.size() * 10 + 8;
        }
        float dt = Math.min(100, now - drawnAt);
        if (now - drawnAt > 150) { shownAt = now; cardW = w; } // just appeared
        drawnAt = now;
        cardW += (w - cardW) * Math.min(1, dt / 90f);
        float t = Math.min(1, (now - shownAt) / 280f), ease = 1 - (1 - t) * (1 - t) * (1 - t);
        float roll = Math.min(1, (now - changedAt) / 180f);
        int left = x - Math.round((1 - ease) * 14);
        UI.round(c, left, y, Math.round(cardW), h, (int) (ease * 170) << 24 | 0x0E0E16);
        UI.round(c, left + 5, y + 5, 3, h - 10, fade(dot(), ease));
        int color = fade(0xFFFFFF, ease * (0.4f + 0.6f * roll));
        for (int i = 0; i < cache.size(); i++)
            c.drawTextWithShadow(font, cache.get(i), left + 12, y + 5 + i * 10 + Math.round((1 - roll) * 3), color);
    }
    private static int fade(int rgb, float a) { return (int) (a * 255) << 24 | (rgb & 0xFFFFFF); }
    /** Ping turns green, yellow or red; everything else uses the accent color. */
    private int dot() {
        if (name.equals("Ping") && !cache.isEmpty() && cache.get(0).endsWith(" ms")) {
            int ms = Integer.parseInt(cache.get(0).replaceAll("\\D", ""));
            return ms < 80 ? 0x4ADE80 : ms < 160 ? 0xFACC15 : 0xF87171;
        }
        return MetaClient.accent();
    }
}
