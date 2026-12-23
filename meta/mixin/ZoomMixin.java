package meta.mixin;
import meta.MetaClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class ZoomMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void zoom(Camera camera, float tick, boolean changing, CallbackInfoReturnable<Float> cir) {
        if (!changing) return;
        MetaClient.fov = cir.getReturnValueF() * MetaClient.zoomFactor();
        cir.setReturnValue(MetaClient.fov);
    }
}
