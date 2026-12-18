package dev.visualclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.Locale;

/**
 * ESP: над каждым игроком плашка с ником и донатом (префикс команды или таба, с цветами сервера),
 * здоровьем и бронёй. Размер меток задаёт Config.espScale (ПКМ/СКМ по карточке, колесо, .esp).
 * Рисуется в экранных координатах так же, как траектории.
 */
public final class Esp {
    private static final double MAX_DIST = 96.0;
    private static final int MAX_PLAYERS = 40;

    public static void render(DrawContext ctx, MinecraftClient mc, RenderTickCounter counter) {
        if (!Module.ESP.enabled || mc.player == null || mc.world == null) return;
        if (!mc.options.getPerspective().isFirstPerson()) return;
        float tp = counter.getTickProgress(true);
        Trajectory.Cam cam = new Trajectory.Cam(mc, ctx, tp);
        ClientPlayerEntity me = mc.player;

        int count = 0;
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == me || !p.isAlive() || p.isSpectator()) continue;
            if (count >= MAX_PLAYERS) break;
            double dist = me.distanceTo(p);
            if (dist > MAX_DIST) continue;
            Vec3d head = p.getLerpedPos(tp).add(0, p.getHeight() + 0.45, 0);
            double[] pt = cam.project(head);
            if (pt == null) continue;
            count++;
            float scale = Config.espScale * (float) MathHelper.clamp(14.0 / Math.max(dist, 1.0), 0.6, 1.3);
            drawTag(ctx, mc, p, (float) pt[0], (float) pt[1], scale, dist);
        }
    }

    private static Text displayName(MinecraftClient mc, PlayerEntity p) {
        PlayerListEntry entry = mc.getNetworkHandler() == null ? null : mc.getNetworkHandler().getPlayerListEntry(p.getUuid());
        Text name = entry != null && entry.getDisplayName() != null ? entry.getDisplayName() : p.getDisplayName();
        String nick = p.getName().getString();
        // Если на сервере в имени нет ника (кастомный таб), дописываем его.
        if (name == null || !name.getString().contains(nick)) {
            Text base = name == null ? Text.empty() : name;
            return Text.empty().append(base).append(Text.literal(" " + nick));
        }
        return name;
    }

    private static void drawTag(DrawContext ctx, MinecraftClient mc, PlayerEntity p, float x, float y, float scale, double dist) {
        Text name = displayName(mc, p);
        float hp = p.getHealth() + p.getAbsorptionAmount();
        String hpText = String.format(Locale.ROOT, "%.1f", hp);
        String distText = String.format(Locale.ROOT, "%.0fm", dist);

        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
                EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};
        int shown = 0;
        for (EquipmentSlot s : slots) if (!p.getEquippedStack(s).isEmpty()) shown++;

        int line = mc.textRenderer.getWidth(name) + 6 + mc.textRenderer.getWidth(hpText) + 12;
        int itemsW = shown * 17;
        int w = Math.max(line, Math.max(itemsW, mc.textRenderer.getWidth(distText))) + 8;
        int h = 14 + (shown > 0 ? 19 : 0);

        var m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(x, y);
        m.scale(scale, scale);
        int left = -w / 2, top = -h - 2;
        Ui.rrect(ctx, left, top, w, h, 3, 0xC0101018);
        ctx.fill(left + 3, top + h - 1, left + w - 3, top + h, Config.accent());

        int tx = left + 4;
        ctx.drawTextWithShadow(mc.textRenderer, name, tx, top + 3, 0xFFFFFFFF);
        int hpColor = hp > 14f ? 0xFF55E080 : hp > 7f ? 0xFFFFC857 : 0xFFFF5566;
        ctx.drawTextWithShadow(mc.textRenderer, hpText, left + w - 4 - mc.textRenderer.getWidth(hpText), top + 3, hpColor);

        if (shown > 0) {
            int ix = left + (w - itemsW) / 2 + 1;
            for (EquipmentSlot s : slots) {
                ItemStack st = p.getEquippedStack(s);
                if (st.isEmpty()) continue;
                ctx.drawItem(st, ix, top + 14);
                ctx.drawStackOverlay(mc.textRenderer, st, ix, top + 14);
                ix += 17;
            }
        }
        m.popMatrix();
    }
}
