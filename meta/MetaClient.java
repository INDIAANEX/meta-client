package meta;
import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class MetaClient implements ClientModInitializer {
    public static final List<Module> MODULES = new ArrayList<>();
    static final int[] ACCENTS = {0xFF7C6CFF, 0xFF22C7A9, 0xFFFF6B8A, 0xFFFFB020};
    public static int accentIndex, profile = 1;
    public static float fov = 70;
    public static boolean light;
    static String toast = ""; static long toastAt;
    private static KeyBinding menuKey, zoomKey;
    private static final Deque<Long> clicks = new ArrayDeque<>();
    private static boolean mouseWas, sprintHeld, sneakHeld;
    private static Module zoomModule;
    private static float zoom = 1; private static long lastFrame;

    public static int accent() { return ACCENTS[accentIndex]; }
    static MinecraftClient mc() { return MinecraftClient.getInstance(); }
    static Module get(String n) { return MODULES.stream().filter(m -> m.name.equals(n)).findFirst().orElseThrow(); }
    public static float zoomFactor() {
        long now = System.nanoTime();
        float step = Math.min(1, (now - lastFrame) / 6e7f); lastFrame = now;
        float target = zoomModule.enabled && zoomKey.isPressed() ? 0.3f : 1;
        return zoom += (target - zoom) * step;
    }
    private static void add(String n, String cat, int x, int y, java.util.function.Supplier<List<String>> s) {
        MODULES.add(new Module(n, cat, x, y, s));
    }

    @Override public void onInitializeClient() {
        add("FPS", "Performance", 6, 6, () -> List.of(mc().getCurrentFps() + " FPS"));
        add("Memory", "Performance", 6, 24, () -> {
            Runtime r = Runtime.getRuntime();
            return List.of("RAM " + (r.totalMemory() - r.freeMemory()) / 1048576 + " / " + r.maxMemory() / 1048576 + " MB");
        });
        add("Coordinates", "World", 6, 42, () -> mc().player == null ? List.of() : List.of(String.format("XYZ %d %d %d",
            mc().player.getBlockX(), mc().player.getBlockY(), mc().player.getBlockZ())));
        add("Direction", "World", 6, 60, () -> mc().player == null ? List.of() :
            List.of("Facing " + mc().player.getHorizontalFacing().asString()));
        add("Ping", "Multiplayer", 6, 78, () -> {
            var net = mc().getNetworkHandler();
            var e = net == null || mc().player == null ? null : net.getPlayerListEntry(mc().player.getUuid());
            return List.of(e == null ? "Ping --" : "Ping " + e.getLatency() + " ms");
        });
        add("CPS", "Visual", 6, 96, () -> List.of(clicks.size() + " CPS"));
        add("Keystrokes", "Visual", 6, 114, () -> {
            var o = mc().options;
            return List.of("      " + key(o.forwardKey, "W"), key(o.leftKey, "A") + " " + key(o.backKey, "S") + " " + key(o.rightKey, "D"),
                key(o.jumpKey, "SPACE"));
        });
        add("Potion status", "Visual", 6, 152, () -> mc().player == null ? List.of() : mc().player.getStatusEffects().stream()
            .map(e -> e.getEffectType().value().getName().getString() + " " + (e.getAmplifier() + 1) + "  "
                + (e.isInfinite() ? "∞" : e.getDuration() / 20 + "s")).toList());
        add("Armor status", "Visual", 110, 6, () -> {
            var out = new ArrayList<String>();
            if (mc().player != null) for (var slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                var s = mc().player.getEquippedStack(slot);
                if (!s.isEmpty()) out.add(s.getName().getString() + (s.isDamageable() ? " " + (s.getMaxDamage() - s.getDamage()) : ""));
            }
            return out;
        });
        add("Potato mode", "Performance", 0, 0, List::of);
        add("Toggle sprint", "Movement", 0, 0, List::of);
        add("Toggle sneak", "Movement", 0, 0, List::of);
        add("Zoom", "Visual", 0, 0, List::of);
        Pvp.register();
        Module dot = get("Crosshair dot"), hearts = get("Hearts above heads");
        zoomModule = get("Zoom");
        Module sprintModule = get("Toggle sprint"), sneakModule = get("Toggle sneak"), cps = get("CPS"), potato = get("Potato mode");
        load();

        var cat = KeyBinding.Category.create(Identifier.of("metaclient", "main"));
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.metaclient.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, cat));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.metaclient.zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, cat));

        ClientTickEvents.END_CLIENT_TICK.register(c -> {
            if (c.currentScreen instanceof net.minecraft.client.gui.screen.TitleScreen && !MainMenuScreen.classic)
                c.setScreen(new MainMenuScreen());
            Potato.update(c, potato.enabled);
            Pvp.tick();
            while (menuKey.wasPressed()) c.setScreen(new MenuScreen());
            boolean sprint = sprintModule.enabled, sneak = sneakModule.enabled;
            if (sprint || sprintHeld) c.options.sprintKey.setPressed(sprint);
            if (sneak || sneakHeld) c.options.sneakKey.setPressed(sneak);
            sprintHeld = sprint; sneakHeld = sneak;
        });
        HudElementRegistry.addLast(Identifier.of("metaclient", "hud"), (ctx, t) -> {
            boolean down = cps.enabled && GLFW.glfwGetMouseButton(mc().getWindow().getHandle(), 0) == 1;
            long now = System.currentTimeMillis();
            if (down && !mouseWas && mc().currentScreen == null) clicks.add(now);
            mouseWas = down;
            while (!clicks.isEmpty() && now - clicks.peek() > 1000) clicks.poll();
            if (!(mc().currentScreen instanceof MenuScreen) && !mc().options.hudHidden) {
                for (Module m : MODULES) if (m.enabled && m.isHud()) m.draw(ctx);
                if (hearts.enabled && mc().currentScreen == null) HeadHearts.draw(ctx, t.getTickProgress(false));
                if (dot.enabled && mc().currentScreen == null) UI.round(ctx, ctx.getScaledWindowWidth() / 2 - 2,
                    ctx.getScaledWindowHeight() / 2 - 2, 4, 4, accent());
                drawToast(ctx);
            }
        });
    }
    private static String key(KeyBinding k, String label) { return k.isPressed() ? "[" + label + "]" : " " + label + " "; }

    static void notify(String s) { toast = s; toastAt = System.currentTimeMillis(); }
    static void drawToast(DrawContext c) {
        long age = System.currentTimeMillis() - toastAt;
        if (age > 2000) return;
        float in = Math.min(1, Math.min(age, 2000 - age) / 200f);
        int w = mc().textRenderer.getWidth(toast) + 16;
        int x = c.getScaledWindowWidth() - (int) ((w + 6) * in * (2 - in));
        c.fill(x, 6, x + w, 26, 0xE0181822);
        c.fill(x, 24, x + w, 26, accent());
        c.drawTextWithShadow(mc().textRenderer, toast, x + 8, 12, -1);
    }

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("metaclient-" + profile + ".json"); }
    static void save() {
        JsonObject root = new JsonObject();
        root.addProperty("accent", accentIndex); root.addProperty("light", light);
        for (Module m : MODULES) {
            JsonArray a = new JsonArray(); a.add(m.enabled); a.add(m.x); a.add(m.y);
            root.add(m.name, a);
        }
        try { Files.writeString(file(), root.toString()); }
        catch (Exception e) { notify("Could not save settings: " + e.getMessage()); }
    }
    static void load() {
        if (!Files.exists(file())) return; // a new profile starts as a copy of the current one
        try {
            JsonObject root = JsonParser.parseString(Files.readString(file())).getAsJsonObject();
            accentIndex = Math.floorMod(root.get("accent").getAsInt(), ACCENTS.length);
            light = root.get("light").getAsBoolean();
            for (Module m : MODULES) if (root.has(m.name)) {
                JsonArray a = root.getAsJsonArray(m.name);
                m.enabled = a.get(0).getAsBoolean(); m.x = a.get(1).getAsInt(); m.y = a.get(2).getAsInt();
            }
        } catch (Exception e) { notify("Settings file is damaged; keeping current settings"); }
    }
}
