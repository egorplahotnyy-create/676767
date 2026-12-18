package dev.visualclient.mixin;

import dev.visualclient.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameOverlayRenderer.class)
public class InGameOverlayRendererMixin {
    // require = 0: если в другой сборке метод называется иначе, игра не упадёт, просто функция не сработает.
    @Inject(method = "renderFireOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private static void visualclient$noFire(MatrixStack matrices, VertexConsumerProvider vertexConsumers,
                                            Sprite sprite, CallbackInfo ci) {
        if (Module.NO_FIRE.enabled) ci.cancel();
    }

    @Inject(method = "renderUnderwaterOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private static void visualclient$noWater(MinecraftClient client, MatrixStack matrices,
                                             VertexConsumerProvider vertexConsumers, CallbackInfo ci) {
        if (Module.NO_WATER.enabled) ci.cancel();
    }
}
