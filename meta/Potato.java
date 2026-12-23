package meta;
import java.nio.file.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.SimpleOption;

/** Lowest graphics while on. The old values are kept on disk so they survive a restart. */
final class Potato {
    private static final Path BACKUP = FabricLoader.getInstance().getConfigDir().resolve("metaclient-potato.txt");
    private static boolean applied = Files.exists(BACKUP);

    static void update(MinecraftClient mc, boolean on) {
        if (on == applied) return;
        var o = mc.options;
        try {
            if (on) {
                Files.writeString(BACKUP, String.join(",", "" + o.getViewDistance().getValue(), "" + o.getSimulationDistance().getValue(),
                    "" + o.getEntityShadows().getValue(), "" + o.getEntityDistanceScaling().getValue(), "" + o.getBiomeBlendRadius().getValue(),
                    "" + o.getParticles().getValue().ordinal(), "" + o.getCloudRenderMode().getValue().ordinal(), "" + o.getAo().getValue()));
                o.getAo().setValue(false); // smooth lighting
                o.getViewDistance().setValue(4); o.getSimulationDistance().setValue(5);
                o.getEntityShadows().setValue(false); o.getEntityDistanceScaling().setValue(0.5);
                o.getBiomeBlendRadius().setValue(0);
                pick(o.getParticles(), 2); // minimal
                pick(o.getCloudRenderMode(), 0); // off
            } else {
                String[] v = Files.readString(BACKUP).split(",");
                o.getViewDistance().setValue(Integer.parseInt(v[0])); o.getSimulationDistance().setValue(Integer.parseInt(v[1]));
                o.getEntityShadows().setValue(Boolean.parseBoolean(v[2])); o.getEntityDistanceScaling().setValue(Double.parseDouble(v[3]));
                o.getBiomeBlendRadius().setValue(Integer.parseInt(v[4]));
                pick(o.getParticles(), Integer.parseInt(v[5])); pick(o.getCloudRenderMode(), Integer.parseInt(v[6]));
                if (v.length > 7) o.getAo().setValue(Boolean.parseBoolean(v[7]));
                Files.delete(BACKUP);
            }
            PotatoPack.set(mc, on);
            o.write();
        } catch (Exception e) { MetaClient.notify("Potato mode failed: " + e.getMessage()); }
        applied = on;
    }
    private static <E extends Enum<E>> void pick(SimpleOption<E> option, int i) {
        option.setValue(option.getValue().getDeclaringClass().getEnumConstants()[i]);
    }
}
