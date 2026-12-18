package dev.visualclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerAbilities;

/**
 * gm1: визуальный креатив. Включает клиентскую возможность полёта (двойной прыжок, как в креативе)
 * и показывает панель с режимом и скоростью. Сервер о режиме не знает: в выживании на сервере
 * с античитом полёт может быть отменён или наказан.
 */
public final class Gm1 {
    public static final float[] SPEEDS = {0.05f, 0.1f, 0.2f, 0.4f, 0.7f, 1.0f};
    private static boolean wasOn;

    public static void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null) {
            wasOn = false;
            return;
        }
        PlayerAbilities ab = p.getAbilities();
        if (Module.GM1.enabled) {
            ab.allowFlying = true;
            ab.setFlySpeed(Config.gm1Speed);
            wasOn = true;
        } else if (wasOn) {
            wasOn = false;
            ab.setFlySpeed(0.05f);
            if (!p.isCreative() && !p.isSpectator()) {
                ab.allowFlying = false;
                ab.flying = false;
            }
        }
    }

    public static void nextSpeed() {
        int i = 0;
        while (i < SPEEDS.length && SPEEDS[i] <= Config.gm1Speed + 0.001f) i++;
        Config.setGm1Speed(SPEEDS[i % SPEEDS.length]);
    }

    /** Панель сверху по центру: режим, состояние полёта и скорость. */
    public static void render(DrawContext ctx, MinecraftClient mc) {
        if (!Module.GM1.enabled || mc.player == null) return;
        String title = "GM1  CREATIVE";
        boolean flying = mc.player.getAbilities().flying;
        String state = flying ? "Полёт: ON" : "Полёт: двойной прыжок";
        String speed = String.format(java.util.Locale.ROOT, "Скорость x%.1f", Config.gm1Speed / 0.05f);
        int w = Math.max(mc.textRenderer.getWidth(title), Math.max(mc.textRenderer.getWidth(state),
                mc.textRenderer.getWidth(speed))) + 20;
        int h = 44;
        int x = (ctx.getScaledWindowWidth() - w) / 2, y = 4;
        Ui.panel(ctx, x, y, w, h);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, title, x + w / 2, y + 6, Config.accent());
        ctx.drawCenteredTextWithShadow(mc.textRenderer, state, x + w / 2, y + 18, flying ? 0xFF55E080 : 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, speed, x + w / 2, y + 29, 0xFFB4B4C0);
    }
}
