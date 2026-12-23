package meta;
import java.io.InputStream;
import java.nio.file.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;

/** Builds a flat-color resource pack from your own game's textures, then switches it on or off. */
final class PotatoPack {
    static void set(MinecraftClient mc, boolean on) throws Exception {
        Path root = mc.getResourcePackDir().resolve("meta-potato");
        if (on && !Files.exists(root.resolve("pack.mcmeta"))) build(mc, root);
        var packs = mc.getResourcePackManager();
        packs.scanPacks();
        if (on) packs.enable("file/meta-potato"); else packs.disable("file/meta-potato");
        mc.options.refreshResourcePacks(packs);
    }
    private static void build(MinecraftClient mc, Path root) throws Exception {
        for (String folder : new String[]{"textures/block", "textures/item"}) {
            var found = mc.getResourceManager().findResources(folder,
                id -> id.getPath().endsWith(".png") || id.getPath().endsWith(".mcmeta"));
            for (var entry : found.entrySet()) {
                Path out = root.resolve("assets").resolve(entry.getKey().getNamespace()).resolve(entry.getKey().getPath());
                Files.createDirectories(out.getParent());
                try (InputStream in = entry.getValue().getInputStream()) {
                    if (out.toString().endsWith(".mcmeta")) Files.copy(in, out, StandardCopyOption.REPLACE_EXISTING);
                    else try (NativeImage img = NativeImage.read(in)) { flatten(img); img.writeTo(out); }
                }
            }
        }
        // written last, so a half-built pack is rebuilt next time
        Files.writeString(root.resolve("pack.mcmeta"),
            "{\"pack\":{\"description\":\"Meta Client potato textures\",\"min_format\":75,\"max_format\":75}}");
    }
    /** Each quarter-width square becomes one color. Transparency is kept so shapes stay readable. */
    private static void flatten(NativeImage img) {
        int cell = Math.max(1, img.getWidth() / 4);
        for (int cx = 0; cx < img.getWidth(); cx += cell) for (int cy = 0; cy < img.getHeight(); cy += cell) {
            int ex = Math.min(cx + cell, img.getWidth()), ey = Math.min(cy + cell, img.getHeight());
            long r = 0, g = 0, b = 0, n = 0;
            for (int x = cx; x < ex; x++) for (int y = cy; y < ey; y++) {
                int p = img.getColorArgb(x, y);
                if (p >>> 24 != 0) { r += p >> 16 & 255; g += p >> 8 & 255; b += p & 255; n++; }
            }
            if (n == 0) continue;
            int rgb = (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n);
            for (int x = cx; x < ex; x++) for (int y = cy; y < ey; y++)
                img.setColorArgb(x, y, img.getColorArgb(x, y) & 0xFF000000 | rgb);
        }
    }
}
