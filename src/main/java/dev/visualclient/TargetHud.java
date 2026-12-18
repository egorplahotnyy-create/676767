package dev.visualclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.EntityHitResult;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import java.util.Locale;

/** Карточка цели под прицелом. Три стиля: Card, Slim, Ring. Меняются ПКМ по карточке в меню. */
public final class TargetHud {
    private static final int BG = 0xD0101018;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int GREY = 0xFFB4B4C0;
    private static final long HOLD_MS = 2500;

    private static LivingEntity target;
    private static long lastSeen;
    private static float appear, hp, trail;
    private static long lastFrame = System.nanoTime();

    public static void render(DrawContext ctx, MinecraftClient mc, Module m, boolean preview) {
        switch (Config.targetStyle) {
            case 1 -> { m.width = 124; m.height = 26; }
            case 2 -> { m.width = 150; m.height = 58; }
            default -> { m.width = 152; m.height = 44; }
        }

        long now = System.nanoTime();
        float dt = Math.min((now - lastFrame) / 1.0e9f, 0.1f);
        lastFrame = now;

        LivingEntity cur = null;
        if (preview) {
            cur = mc.player;
        } else if (mc.currentScreen == null && mc.crosshairTarget instanceof EntityHitResult hit
                && hit.getEntity() instanceof LivingEntity le && le != mc.player) {
            cur = le;
        }
        long ms = System.currentTimeMillis();
        if (cur != null) {
            if (cur != target) {
                target = cur;
                hp = trail = value(cur);
            }
            lastSeen = ms;
        }
        boolean show = target != null && !target.isRemoved() && ms - lastSeen < HOLD_MS;
        appear += ((show ? 1f : 0f) - appear) * Math.min(1f, dt * 10f);
        if (!show && appear < 0.02f) {
            target = null;
            return;
        }
        if (target == null) return;

        float max = Math.max(1f, target.getMaxHealth() + target.getAbsorptionAmount());
        float now_hp = value(target);
        hp += (now_hp - hp) * Math.min(1f, dt * 14f);
        trail += (now_hp - trail) * Math.min(1f, dt * 3.5f);
        if (trail < hp) trail = hp;

        float a = appear;
        int x = Math.max(0, Math.min(m.x, Hud.vw(ctx.getScaledWindowWidth()) - m.width));
        int y = Math.max(0, Math.min(m.y, Hud.vh(ctx.getScaledWindowHeight()) - m.height)) + (int) ((1f - a) * 8);

        switch (Config.targetStyle) {
            case 1 -> slim(ctx, mc, x, y, m.width, m.height, a, max);
            case 2 -> ring(ctx, mc, x, y, m.width, m.height, a, max);
            default -> card(ctx, mc, x, y, m.width, m.height, a, max);
        }
    }

    private static float value(LivingEntity e) {
        return e.getHealth() + e.getAbsorptionAmount();
    }

    private static String name(MinecraftClient mc, LivingEntity t, int maxW) {
        return mc.textRenderer.trimToWidth(t.getName().getString(), maxW);
    }

    private static String hpText(float max) {
        return String.format(Locale.ROOT, "%.1f", Math.max(0f, hp)) + "/" + String.format(Locale.ROOT, "%.0f", max);
    }

    private static String dist(MinecraftClient mc) {
        return mc.player == null || target == mc.player ? "0.0m"
                : String.format(Locale.ROOT, "%.1fm", mc.player.distanceTo(target));
    }

    private static void frame(DrawContext ctx, int x, int y, int w, int h, float a) {
        Ui.glow(ctx, x, y, w, h, 4, Ui.fade(Config.accent(), a));
        Ui.rrect(ctx, x, y, w, h, 4, Ui.fade(BG, a));
        ctx.fill(x + 4, y + 1, x + w - 4, y + 2, Ui.fade(0x22FFFFFF, a));
    }

    /** Полоса здоровья: тёмная подложка, белый «хвост» урона и градиентная заливка. */
    private static void bar(DrawContext ctx, int x, int y, int w, int h, float max, float a) {
        Ui.rrect(ctx, x, y, w, h, 2, Ui.fade(0x50FFFFFF, a * 0.6f));
        int tw = (int) (w * Math.min(1f, trail / max));
        int hw = (int) (w * Math.min(1f, hp / max));
        if (tw > hw) ctx.fill(x + hw, y, x + tw, y + h, Ui.fade(0xFFFF6677, a * 0.8f));
        if (hw > 0) {
            float ratio = Math.min(1f, hp / max);
            int c1 = Config.grad(0f), c2 = Config.grad(1f);
            if (ratio < 0.35f) {
                float k = (0.35f - ratio) / 0.35f;
                c1 = Ui.mix(c1, 0xFFFF4455, k);
                c2 = Ui.mix(c2, 0xFFFF4455, k);
            }
            Ui.hgrad(ctx, x, y, hw, h, c1, c2, a);
        }
    }

    private static Method skinDraw, skinGetter;
    private static boolean skinResolved;

    /**
     * Голова игрока. Имена методов скина меняются между версиями, поэтому ищем их по типам:
     * статический PlayerSkinDrawer.draw(DrawContext, <скин>, int, int, int) и геттер игрока, возвращающий этот <скин>.
     */
    private static boolean drawSkin(DrawContext ctx, AbstractClientPlayerEntity pl, int x, int y, int size) {
        if (!skinResolved) {
            skinResolved = true;
            for (Method m : PlayerSkinDrawer.class.getMethods()) {
                if (!Modifier.isStatic(m.getModifiers())) continue;
                Class<?>[] p = m.getParameterTypes();
                if (p.length != 5 || p[0] != DrawContext.class || p[2] != int.class || p[3] != int.class
                        || p[4] != int.class || p[1].isPrimitive() || p[1] == Identifier.class) continue;
                for (Method g : pl.getClass().getMethods()) {
                    if (g.getParameterCount() == 0 && g.getReturnType() == p[1]) {
                        skinDraw = m;
                        skinGetter = g;
                        break;
                    }
                }
                if (skinDraw != null) break;
            }
            if (skinDraw == null) VisualClient.LOGGER.warn("Не найден способ нарисовать скин, вместо головы буква");
        }
        if (skinDraw == null) return false;
        try {
            skinDraw.invoke(null, ctx, skinGetter.invoke(pl), x, y, size);
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            skinDraw = null;
            return false;
        }
    }

    private static void face(DrawContext ctx, MinecraftClient mc, int x, int y, int size, float a) {
        boolean drawn = false;
        if (target instanceof AbstractClientPlayerEntity pl && a > 0.5f) drawn = drawSkin(ctx, pl, x, y, size);
        if (!drawn) {
            Ui.rrect(ctx, x, y, size, size, 3, Ui.fade(0xFF2A2A36, a));
            String s = target.getName().getString();
            String letter = s.isEmpty() ? "?" : s.substring(0, 1).toUpperCase();
            ctx.drawCenteredTextWithShadow(mc.textRenderer, letter, x + size / 2, y + size / 2 - 4, Ui.fade(WHITE, a));
        }
        if (target.hurtTime > 0) ctx.fill(x, y, x + size, y + size, Ui.fade(0x66FF2020, a));
    }

    /** Стиль 0: голова, имя, полоса, HP и дистанция. */
    private static void card(DrawContext ctx, MinecraftClient mc, int x, int y, int w, int h, float a, float max) {
        frame(ctx, x, y, w, h, a);
        face(ctx, mc, x + 6, y + 6, 32, a);
        ctx.drawTextWithShadow(mc.textRenderer, name(mc, target, w - 52), x + 44, y + 6, Ui.fade(WHITE, a));
        bar(ctx, x + 44, y + 19, w - 52, 7, max, a);
        ctx.drawTextWithShadow(mc.textRenderer, hpText(max) + "  " + dist(mc), x + 44, y + 30, Ui.fade(GREY, a));
        Ui.hline(ctx, x + 4, y + h - 1, w - 8, 1, a);
    }

    /** Стиль 1: узкая плашка с именем, числом HP и тонкой полосой. */
    private static void slim(DrawContext ctx, MinecraftClient mc, int x, int y, int w, int h, float a, float max) {
        frame(ctx, x, y, w, h, a);
        String hpStr = String.format(Locale.ROOT, "%.1f", Math.max(0f, hp));
        int hw = mc.textRenderer.getWidth(hpStr);
        ctx.drawTextWithShadow(mc.textRenderer, name(mc, target, w - hw - 20), x + 6, y + 5, Ui.fade(WHITE, a));
        ctx.drawTextWithShadow(mc.textRenderer, hpStr, x + w - hw - 6, y + 5, Ui.fade(Config.accent(), a));
        bar(ctx, x + 5, y + 17, w - 10, 4, max, a);
    }

    /** Стиль 2: круговая шкала здоровья вокруг головы, справа имя, HP и броня. */
    private static void ring(DrawContext ctx, MinecraftClient mc, int x, int y, int w, int h, float a, float max) {
        frame(ctx, x, y, w, h, a);
        int cx = x + 30, cy = y + 29, r = 23;
        Ui.ring(ctx, cx, cy, r, 1f, Ui.fade(0x40FFFFFF, a), 3);
        float ratio = Math.min(1f, hp / max);
        Ui.ring(ctx, cx, cy, r, Math.min(1f, trail / max), Ui.fade(0xFFFF6677, a * 0.7f), 3);
        Ui.ring(ctx, cx, cy, r, ratio, Ui.fade(Ui.mix(Config.grad(0.5f), 0xFFFF4455, ratio < 0.35f ? 0.6f : 0f), a), 3);
        face(ctx, mc, cx - 15, cy - 15, 30, a);

        ctx.drawTextWithShadow(mc.textRenderer, name(mc, target, w - 68), x + 62, y + 9, Ui.fade(WHITE, a));
        ctx.drawTextWithShadow(mc.textRenderer, String.format(Locale.ROOT, "%.1f HP", Math.max(0f, hp)),
                x + 62, y + 21, Ui.fade(Config.accent(), a));
        ctx.drawTextWithShadow(mc.textRenderer, dist(mc), x + w - 6 - mc.textRenderer.getWidth(dist(mc)),
                y + 21, Ui.fade(GREY, a));
        if (a > 0.9f) {
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
                    EquipmentSlot.FEET, EquipmentSlot.MAINHAND};
            for (int i = 0; i < slots.length; i++) {
                ItemStack st = target.getEquippedStack(slots[i]);
                if (!st.isEmpty()) ctx.drawItem(st, x + 62 + i * 16, y + 35);
            }
        }
    }
}
