package dev.visualclient.mixin;

import dev.visualclient.Config;
import dev.visualclient.Module;
import dev.visualclient.Binds;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Unique
    private float visualclient$zoom = 1f;
    @Unique
    private long visualclient$lastFrame = System.nanoTime();

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void visualclient$applyZoom(Camera camera, float tickProgress, boolean changingFov,
                                        CallbackInfoReturnable<Float> cir) {
        if (!changingFov) return;
        float target = Module.ZOOM.enabled && Binds.held(Module.ZOOM) ? Config.zoom : 1f;
        long now = System.nanoTime();
        float seconds = Math.min((now - visualclient$lastFrame) / 1.0e9f, 0.1f);
        visualclient$lastFrame = now;
        visualclient$zoom += (target - visualclient$zoom) * Math.min(1f, seconds * 14f);
        float fov = cir.getReturnValueF() / visualclient$zoom;
        dev.visualclient.Trajectory.fov = fov;
        cir.setReturnValue(fov);
    }

    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true)
    private void visualclient$noHurtCam(MatrixStack matrices, float tickProgress, CallbackInfo ci) {
        if (Module.NO_HURT_CAM.enabled) ci.cancel();
    }
}
