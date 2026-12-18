package dev.visualclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * ElytraHelp: если вы уже летите на элитрах, находит ближайшего игрока (кроме .wl),
 * летит к нему, кружит рядом и бьёт при каждом заходе. Скорость поддерживает фейерверками из хотбара.
 */
public final class ElytraHelp {
    private static final double SEARCH = 160.0;
    private static final double ORBIT_DIST = 10.0;
    private static final double ORBIT_RADIUS = 4.5;

    private static boolean prevEnabled, running;
    private static int rocketCooldown, hitCooldown, restoreSlot = -1;
    private static int lastTargetId = -1;
    private static Vec3d lastTargetPos = Vec3d.ZERO, targetVel = Vec3d.ZERO;

    public static void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        boolean on = Module.ELYTRA_HELP.enabled;
        if (restoreSlot != -1) {
            if (p != null) p.getInventory().setSelectedSlot(restoreSlot);
            restoreSlot = -1;
        }
        if (p == null || mc.world == null || mc.interactionManager == null) {
            running = false;
            prevEnabled = on;
            return;
        }
        if (on && !prevEnabled) {
            running = false;
            if (!p.isGliding()) {
                p.sendMessage(Text.literal("§b" + Brand.name() + "§r - ElytraHelp ждёт: взлетите на элитрах"), false);
            }
        }
        prevEnabled = on;
        if (!on) {
            running = false;
            return;
        }

        if (!p.isGliding()) {
            running = false;
            return;
        }
        if (!running) {
            running = true;
            p.sendMessage(Text.literal("§b" + Brand.name() + "§r - запущен"), false);
        }
        if (mc.currentScreen != null) return;
        if (rocketCooldown > 0) rocketCooldown--;
        if (hitCooldown > 0) hitCooldown--;

        PlayerEntity target = nearest(mc, p);
        if (target == null) {
            lastTargetId = -1;
            return;
        }

        Vec3d center = target.getBoundingBox().getCenter();
        if (target.getId() == lastTargetId) {
            targetVel = targetVel.multiply(0.6).add(center.subtract(lastTargetPos).multiply(0.4));
        } else {
            targetVel = Vec3d.ZERO;
            lastTargetId = target.getId();
        }
        lastTargetPos = center;

        Vec3d eye = p.getEyePos();
        double dist = eye.distanceTo(center);
        double speed = p.getVelocity().length();
        Vec3d aim;

        if (Crit.reach(p, target) <= 3.0) {
            // В зоне удара: наводимся и бьём, если оружие заряжено.
            aim = center;
            if (hitCooldown == 0 && p.getAttackCooldownProgress(0.5f) >= 0.85f) {
                turn(p, aim, 90f, 90f);
                mc.interactionManager.attackEntity(p, target);
                p.swingHand(Hand.MAIN_HAND);
                hitCooldown = 4;
                return;
            }
        } else if (dist > ORBIT_DIST) {
            // Подлёт: целимся с упреждением по скорости цели.
            double ticks = Math.min(dist / Math.max(speed, 0.8), 15.0);
            aim = center.add(targetVel.multiply(ticks));
        } else {
            // Круг: цель смещается вперёд по окружности вокруг игрока.
            double a0 = Math.atan2(eye.z - center.z, eye.x - center.x);
            double a = a0 + 0.9;
            aim = new Vec3d(center.x + Math.cos(a) * ORBIT_RADIUS, center.y + 0.3, center.z + Math.sin(a) * ORBIT_RADIUS);
        }

        turn(p, aim, 38f, 26f);

        boolean slow = dist > 20 ? speed < 1.0 : speed < 0.7;
        if (slow && rocketCooldown == 0) useFirework(mc, p);
    }

    /** Плавный поворот к точке: не больше maxYaw и maxPitch градусов за тик. */
    private static void turn(ClientPlayerEntity p, Vec3d to, float maxYaw, float maxPitch) {
        float[] want = Killer.angles(p, to);
        float dyaw = MathHelper.clamp(MathHelper.wrapDegrees(want[0] - p.getYaw()), -maxYaw, maxYaw);
        float dpitch = MathHelper.clamp(want[1] - p.getPitch(), -maxPitch, maxPitch);
        p.setYaw(p.getYaw() + dyaw);
        p.setPitch(MathHelper.clamp(p.getPitch() + dpitch, -60f, 55f));
    }

    private static PlayerEntity nearest(MinecraftClient mc, ClientPlayerEntity me) {
        PlayerEntity best = null;
        double bestDist = SEARCH * SEARCH;
        for (PlayerEntity pl : mc.world.getPlayers()) {
            if (!Killer.isTarget(me, pl)) continue;
            double d = me.squaredDistanceTo(pl);
            if (d < bestDist) {
                bestDist = d;
                best = pl;
            }
        }
        return best;
    }

    /** Фейерверк из второй руки или хотбара. Слот возвращается в следующем тике. */
    private static void useFirework(MinecraftClient mc, ClientPlayerEntity p) {
        PlayerInventory inv = p.getInventory();
        if (p.getMainHandStack().isOf(Items.FIREWORK_ROCKET)) {
            mc.interactionManager.interactItem(p, Hand.MAIN_HAND);
        } else if (p.getOffHandStack().isOf(Items.FIREWORK_ROCKET)) {
            mc.interactionManager.interactItem(p, Hand.OFF_HAND);
        } else {
            int slot = -1;
            for (int i = 0; i < 9; i++) {
                if (inv.getStack(i).isOf(Items.FIREWORK_ROCKET)) {
                    slot = i;
                    break;
                }
            }
            if (slot < 0) {
                rocketCooldown = 60;
                return;
            }
            restoreSlot = inv.getSelectedSlot();
            inv.setSelectedSlot(slot);
            mc.interactionManager.interactItem(p, Hand.MAIN_HAND);
        }
        rocketCooldown = 25;
    }
}
