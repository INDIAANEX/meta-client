package meta;
import java.util.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.Vec3d;

/** Health above players you can actually see: not through walls, not sneaking or invisible players. */
final class HeadHearts {
    private static final Map<UUID, Long> since = new HashMap<>();

    static void draw(DrawContext c, float tick) {
        var mc = MetaClient.mc();
        if (mc.player == null || mc.world == null || !mc.options.getPerspective().isFirstPerson()) return;
        Vec3d eye = mc.player.getCameraPosVec(tick), forward = mc.player.getRotationVec(tick);
        Vec3d right = forward.crossProduct(new Vec3d(0, 1, 0)).normalize(), up = right.crossProduct(forward);
        double scale = c.getScaledWindowHeight() / 2.0 / Math.tan(Math.toRadians(MetaClient.fov) / 2);
        long now = System.currentTimeMillis();
        var seen = new HashSet<UUID>();
        for (var p : mc.world.getPlayers()) {
            if (p == mc.player || p.isInvisible() || p.isSneaking() || p.isSpectator()
                || p.squaredDistanceTo(mc.player) > 32 * 32 || !mc.player.canSee(p)) continue;
            Vec3d rel = p.getLerpedPos(tick).add(0, p.getHeight() + 0.8, 0).subtract(eye);
            double depth = rel.dotProduct(forward);
            if (depth < 0.1) continue;
            seen.add(p.getUuid());
            float t = Math.min(1, (now - since.computeIfAbsent(p.getUuid(), k -> now)) / 250f);
            float pop = 1 + 2.7f * (t - 1) * (t - 1) * (t - 1) + 1.7f * (t - 1) * (t - 1); // slight overshoot
            String s = String.format("%.1f ❤", (p.getHealth() + p.getAbsorptionAmount()) / 2);
            int w = mc.textRenderer.getWidth(s) + 8;
            var m = c.getMatrices();
            m.pushMatrix();
            m.translate((float) (c.getScaledWindowWidth() / 2.0 + rel.dotProduct(right) / depth * scale),
                (float) (c.getScaledWindowHeight() / 2.0 - rel.dotProduct(up) / depth * scale));
            m.scale(pop, pop);
            UI.round(c, -w / 2, -7, w, 14, 0xA00E0E16);
            c.drawCenteredTextWithShadow(mc.textRenderer, s, 0, -4, 0xFFFF5566);
            m.popMatrix();
        }
        since.keySet().retainAll(seen); // pops again next time they come into view
    }
}
