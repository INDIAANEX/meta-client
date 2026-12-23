package meta;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.*;
import net.minecraft.text.Text;

public class MenuScreen extends Screen {
    private static final String[] CATS = {"All", "PvP", "Performance", "Visual", "World", "Movement", "Multiplayer"};
    private String cat = "All", search = "";
    private boolean editing;
    private Module drag;
    private int dx, dy, left, top, ph;
    private double scroll, shown;
    private float page, marker = 28;
    private final float[] lift = new float[4];
    private static final java.util.Map<String, String> ABOUT = java.util.Map.ofEntries(
        java.util.Map.entry("FPS", "Frames per second"), java.util.Map.entry("Memory", "RAM in use"),
        java.util.Map.entry("Coordinates", "Your block position"), java.util.Map.entry("Direction", "Which way you face"),
        java.util.Map.entry("Ping", "Delay to the server"), java.util.Map.entry("CPS", "Clicks per second"),
        java.util.Map.entry("Keystrokes", "Shows keys you press"), java.util.Map.entry("Potion status", "Active effects"),
        java.util.Map.entry("Armor status", "Armor durability"), java.util.Map.entry("Potato mode", "Flat textures, low detail"),
        java.util.Map.entry("Toggle sprint", "Always sprint"), java.util.Map.entry("Toggle sneak", "Always sneak"),
        java.util.Map.entry("Combo counter", "Hits in a row"), java.util.Map.entry("Hit distance", "Range of your last hit"), java.util.Map.entry("Attack cooldown", "Weapon charge"), java.util.Map.entry("Totem counter", "Totems you carry"), java.util.Map.entry("Arrow counter", "Arrows you carry"), java.util.Map.entry("Pearl counter", "Pearls you carry"), java.util.Map.entry("Gapple counter", "Golden apples you carry"), java.util.Map.entry("Crosshair dot", "Dot on your crosshair"),
        java.util.Map.entry("Heart counter", "Your health in hearts"),
        java.util.Map.entry("Hearts above heads", "Other players' health"),
        java.util.Map.entry("Zoom", "Hold C to zoom"));
    private final long opened = System.currentTimeMillis();
    private long last = System.nanoTime();

    private final Screen parent;
    public MenuScreen() { this(null); }
    public MenuScreen(Screen parent) { super(Text.literal("Meta Client")); this.parent = parent; }
    @Override public void close() { client.setScreen(parent); }
    private java.util.List<Module> list() {
        return MetaClient.MODULES.stream().filter(m -> (cat.equals("All") || m.category.equals(cat))
            && m.name.toLowerCase().contains(search.toLowerCase())).toList();
    }
    private void text(DrawContext c, String s, int x, int y, int color) { c.drawText(textRenderer, s, x, y, color, false); }

    @Override public void render(DrawContext c, int mx, int my, float delta) {
        long now = System.nanoTime();
        float step = Math.min(1, (now - last) / 8e7f); last = now;
        if (editing) {
            for (Module m : MetaClient.MODULES) if (m.enabled && m.isHud()) m.draw(c);
            c.drawCenteredTextWithShadow(textRenderer, "Drag elements. Press Esc when done.", width / 2, height - 30, -1);
            return;
        }
        float t = Math.min(1, (System.currentTimeMillis() - opened) / 220f), ease = 1 - (1 - t) * (1 - t);
        left = width / 2 - 150; ph = Math.min(230, height - 20);
        top = (height - ph) / 2 + (int) ((1 - ease) * 30);
        int bg = MetaClient.light ? 0xF5F4F4FA : 0xF513131C, fg = MetaClient.light ? 0xFF1B1B26 : 0xFFF0F0F8;
        UI.round(c, left, top, 300, ph, bg);
        text(c, "Meta Client", left + 10, top + 10, MetaClient.accent());
        text(c, search.isEmpty() ? "Type to search" : search + "_", left + 100, top + 10, search.isEmpty() ? 0xFF888899 : fg);
        page += (1 - page) * step;
        marker += (28 + java.util.Arrays.asList(CATS).indexOf(cat) * 16 - marker) * step;
        UI.round(c, left + 6, top + Math.round(marker), 82, 14, MetaClient.accent() & 0x66FFFFFF);
        for (int i = 0; i < CATS.length; i++) {
                        text(c, CATS[i], left + 12, top + 31 + i * 16, fg);
        }
        var mods = list();
        scroll = Math.max(0, Math.min(scroll, Math.max(0, mods.size() * 26 - (ph - 58))));
        shown += (scroll - shown) * step;
        c.enableScissor(left + 96, top + 26, left + 294, top + ph - 32);
        for (int i = 0; i < mods.size(); i++) {
            Module m = mods.get(i);
            int y = top + 28 + i * 26 - (int) shown;
            int sx = Math.round((1 - page) * (30 + i * 12));
            m.anim += ((m.enabled ? 1 : 0) - m.anim) * step;
            boolean hover = mx >= left + 96 && mx < left + 294 && my >= y && my < y + 24;
            UI.round(c, left + 96 + sx, y, 198, 24, hover ? 0x40808090 : 0x20808090);
            int tx = left + 104 + sx + (hover ? 2 : 0);
            text(c, m.name, tx, y + 4, fg);
            text(c, ABOUT.getOrDefault(m.name, ""), tx, y + 14, 0xFF888899);
            UI.round(c, left + 262 + sx, y + 7, 24, 10, m.enabled ? MetaClient.accent() : 0xFF555566);
            int k = left + 263 + sx + Math.round(m.anim * 14);
            UI.round(c, k, y + 8, 8, 8, -1);
        }
        c.disableScissor();
        String[] buttons = {"Edit HUD", "Accent", MetaClient.light ? "Dark" : "Light", "Profile " + MetaClient.profile};
        for (int i = 0; i < 4; i++) {
            int x = left + 6 + i * 73;
            boolean over = mx >= x && mx < x + 69 && my >= top + ph - 26 && my < top + ph - 8;
            lift[i] += ((over ? 1 : 0) - lift[i]) * step;
            int up = Math.round(lift[i] * 3);
            UI.round(c, x, top + ph - 26 - up, 69, 18, MetaClient.accent());
            c.drawCenteredTextWithShadow(textRenderer, buttons[i], x + 34, top + ph - 21 - up, -1);
        }
        MetaClient.drawToast(c);
    }

    @Override public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() != 0) return false;
        int mx = (int) click.x(), my = (int) click.y();
        if (editing) {
            for (Module m : MetaClient.MODULES)
                if (m.enabled && m.isHud() && mx >= m.x && mx < m.x + m.w && my >= m.y && my < m.y + m.h) {
                    drag = m; dx = mx - m.x; dy = my - m.y;
                }
            return true;
        }
        int rx = mx - left, ry = my - top;
        if (rx >= 6 && rx < 88 && ry >= 28 && ry < 28 + CATS.length * 16) { cat = CATS[(ry - 28) / 16]; scroll = 0; page = 0; }
        else if (rx >= 96 && rx < 294 && ry >= 26 && ry < ph - 32) {
            int y = ry - 28 + (int) shown, i = y / 26;
            var mods = list();
            if (y >= 0 && i < mods.size() && y % 26 < 24) {
                Module m = mods.get(i); m.enabled = !m.enabled;
                MetaClient.notify(m.name + (m.enabled ? " enabled" : " disabled")); MetaClient.save();
            }
        } else if (ry >= ph - 26 && ry < ph - 8 && rx >= 6 && rx < 298) {
            switch ((rx - 6) / 73) {
                case 0 -> editing = true;
                case 1 -> { MetaClient.accentIndex = (MetaClient.accentIndex + 1) % MetaClient.ACCENTS.length; MetaClient.save(); }
                case 2 -> { MetaClient.light = !MetaClient.light; MetaClient.save(); }
                default -> {
                    MetaClient.save(); MetaClient.profile = MetaClient.profile % 3 + 1; MetaClient.load(); MetaClient.save();
                    MetaClient.notify("Switched to profile " + MetaClient.profile);
                }
            }
        }
        return true;
    }
    @Override public boolean mouseDragged(Click click, double ox, double oy) {
        if (drag == null) return false;
        drag.x = Math.max(0, Math.min(width - drag.w, (int) click.x() - dx));
        drag.y = Math.max(0, Math.min(height - drag.h, (int) click.y() - dy));
        return true;
    }
    @Override public boolean mouseReleased(Click click) {
        if (drag != null) { drag = null; MetaClient.save(); MetaClient.notify("HUD layout saved"); }
        return true;
    }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { scroll -= v * 26; return true; }
    @Override public boolean keyPressed(KeyInput input) {
        if (editing && input.key() == 256) { editing = false; return true; }
        if (input.key() == 259 && !search.isEmpty()) { search = search.substring(0, search.length() - 1); return true; }
        return super.keyPressed(input);
    }
    @Override public boolean charTyped(CharInput input) {
        if (!editing && input.isValidChar() && search.length() < 24) { search += input.asString(); scroll = 0; page = 0; }
        return true;
    }
    @Override public boolean shouldPause() { return false; }
}
