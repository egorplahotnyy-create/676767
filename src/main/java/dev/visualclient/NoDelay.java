package dev.visualclient;

import dev.visualclient.mixin.ClientPlayerInteractionManagerAccessor;
import dev.visualclient.mixin.LivingEntityAccessor;
import dev.visualclient.mixin.MinecraftClientAccessor;
import net.minecraft.client.MinecraftClient;

/**
 * Nodelay: убирает клиентские задержки между действиями.
 * Прыжок (можно зажать пробел), установка блоков и использование предмета (общая задержка правой кнопки),
 * ломание блоков. Серверные ограничения и перезарядка оружия не затрагиваются.
 */
public final class NoDelay {
    public static void tick(MinecraftClient mc) {
        if (!Module.NO_DELAY.enabled || mc.player == null || mc.interactionManager == null) return;
        ((LivingEntityAccessor) mc.player).visualclient$setJumpingCooldown(0);
        ((MinecraftClientAccessor) mc).visualclient$setItemUseCooldown(0);
        ((ClientPlayerInteractionManagerAccessor) mc.interactionManager).visualclient$setBlockBreakingCooldown(0);
    }
}
