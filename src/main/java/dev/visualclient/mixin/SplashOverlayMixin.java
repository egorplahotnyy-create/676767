package dev.visualclient.mixin;

import dev.visualclient.LoadingScreen;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.SplashOverlay;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Поверх стандартной загрузки (красный фон и логотип Mojang) рисуется свой экран. Логику загрузки не трогаем. */
@Mixin(SplashOverlay.class)
public abstract class SplashOverlayMixin {
    @Shadow
    private float progress;
    @Shadow
    private long reloadCompleteTime;

    @Inject(method = "render", at = @At("TAIL"))
    private void visualclient$customLoading(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        float alpha = 1f;
        if (reloadCompleteTime > -1L) {
            // Та же кривая затухания, что у ванильного экрана: секунда полностью, потом секунда плавно.
            float since = (Util.getMeasuringTimeMs() - reloadCompleteTime) / 1000f;
            alpha = 1f - MathHelper.clamp(since - 1f, 0f, 1f);
        }
        LoadingScreen.render(context, progress, alpha, dev.visualclient.Welcome.active());
    }
}
