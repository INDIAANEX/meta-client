package meta;
import java.util.List;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;

/** Display-only PvP readouts. Nothing here changes how you play. */
final class Pvp {
    private static int combo;
    private static double distance;
    private static long hitAt;

    static void register() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            var mc = MetaClient.mc();
            if (player == mc.player && entity instanceof LivingEntity && mc.crosshairTarget != null) {
                long now = System.currentTimeMillis();
                if (now - hitAt > 3000) combo = 0;
                if (now - hitAt > 450) combo++; // targets are briefly immune after a hit
                else return ActionResult.PASS;
                hitAt = now;
                distance = mc.crosshairTarget.getPos().distanceTo(player.getEyePos());
            }
            return ActionResult.PASS;
        });
        add("Combo counter", 6, () -> List.of("Combo " + (System.currentTimeMillis() - hitAt > 3000 ? 0 : combo)));
        add("Hit distance", 24, () -> List.of(System.currentTimeMillis() - hitAt > 3000 ? "Distance --" : String.format("Distance %.2f", distance)));
        add("Attack cooldown", 42, () -> MetaClient.mc().player == null ? List.of() :
            List.of("Attack " + (int) (MetaClient.mc().player.getAttackCooldownProgress(0) * 100) + "%"));
        add("Totem counter", 60, () -> List.of("Totems " + count(Items.TOTEM_OF_UNDYING)));
        add("Arrow counter", 78, () -> List.of("Arrows " + count(Items.ARROW)));
        add("Pearl counter", 96, () -> List.of("Pearls " + count(Items.ENDER_PEARL)));
        add("Gapple counter", 114, () -> List.of("Gapples " + count(Items.GOLDEN_APPLE)));
        add("Heart counter", 132, () -> {
            var p = MetaClient.mc().player;
            if (p == null) return List.of();
            float extra = p.getAbsorptionAmount() / 2; // golden hearts
            return List.of(String.format("Hearts %.1f / %.0f", p.getHealth() / 2, p.getMaxHealth() / 2)
                + (extra > 0 ? String.format(" +%.1f", extra) : ""));
        });
        add("Hearts above heads", 0, List::of);
        add("Crosshair dot", 0, List::of);
    }
    /** Ends the combo when you get hit. */
    static void tick() {
        var p = MetaClient.mc().player;
        if (p != null && p.hurtTime > 0) combo = 0;
    }
    private static void add(String name, int y, java.util.function.Supplier<List<String>> text) {
        MetaClient.MODULES.add(new Module(name, "PvP", 220, y, text));
    }
    private static int count(Item item) {
        var p = MetaClient.mc().player;
        int n = 0;
        if (p != null) for (int i = 0; i < p.getInventory().size(); i++)
            if (p.getInventory().getStack(i).isOf(item)) n += p.getInventory().getStack(i).getCount();
        return n;
    }
}
