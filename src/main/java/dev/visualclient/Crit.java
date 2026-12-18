package dev.visualclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/**
 * Zeroox и Criti: критические удары с прыжком.
 * Если вы стоите, а цель в зоне удара, персонаж сам прыгает, в падении сбрасывает спринт
 * (в спринте крита нет), ждёт полной зарядки оружия и бьёт.
 * Zeroox бьёт только игроков (кроме белого списка), Criti ещё и враждебных мобов.
 * Прицел сам не наводится: удар идёт по цели в зоне досягаемости, камера остаётся на месте.
 */
public final class Crit {
    /** Идёт связка «прыжок + удар»: ToggleSprint в это время не включает спринт. */
    public static boolean busy;
    private static boolean jumpHeld;
    private static int busyTicks;
    private static int cooldown;

    /** Дальность удара: ванильные 3.0 блока с небольшим запасом. */
    public static final double REACH = 2.95;

    public static void tick(MinecraftClient mc) {
        if (jumpHeld) {
            mc.options.jumpKey.setPressed(false);
            jumpHeld = false;
        }
        if (cooldown > 0) cooldown--;
        if (busyTicks > 0 && --busyTicks == 0) busy = false;

        boolean zeroox = Module.ZEROOX.enabled, criti = Module.CRITI.enabled;
        if ((!zeroox && !criti) || mc.player == null || mc.world == null || mc.interactionManager == null
                || mc.currentScreen != null) {
            busy = false;
            return;
        }
        ClientPlayerEntity me = mc.player;
        if (!me.isAlive() || me.isSpectator() || me.hasVehicle() || me.isTouchingWater()
                || me.isClimbing() || me.isGliding() || me.hasStatusEffect(StatusEffects.BLINDNESS)) return;

        LivingEntity target = pick(mc, me, zeroox, criti);
        if (target == null) return;
        float ready = me.getAttackCooldownProgress(0.5f);

        if (me.isOnGround()) {
            // Стоим: готовим прыжок. Бьём только после падения, когда оружие заряжено.
            if (ready < 0.85f || cooldown > 0) return;
            stopSprint(mc, me);
            mc.options.jumpKey.setPressed(true);
            jumpHeld = true;
            busy = true;
            busyTicks = 16;
            return;
        }

        // В воздухе: крит возможен только в падении.
        if (me.getVelocity().y >= 0 || me.fallDistance <= 0) return;
        busy = true;
        busyTicks = 4;
        if (ready < 0.95f) return;
        if (me.isSprinting()) {
            // Сервер узнает об остановке спринта в пакете следующего тика, бьём тогда.
            stopSprint(mc, me);
            return;
        }
        // Камеру не трогаем: сервер проверяет только дальность, а не направление взгляда.
        mc.interactionManager.attackEntity(me, target);
        me.swingHand(Hand.MAIN_HAND);
        cooldown = 4;
        busy = false;
    }

    private static void stopSprint(MinecraftClient mc, ClientPlayerEntity me) {
        me.setSprinting(false);
        mc.options.sprintKey.setPressed(false);
    }

    /** Цель в зоне удара: сначала та, что под прицелом, иначе ближайшая. */
    private static LivingEntity pick(MinecraftClient mc, ClientPlayerEntity me, boolean zeroox, boolean criti) {
        if (mc.crosshairTarget instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity le
                && valid(me, le, zeroox, criti) && reach(me, le) <= REACH) {
            return le;
        }
        Box area = me.getBoundingBox().expand(REACH + 1.0);
        List<Entity> near = mc.world.getOtherEntities(me, area, e -> e instanceof LivingEntity);
        LivingEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (Entity e : near) {
            LivingEntity le = (LivingEntity) e;
            if (!valid(me, le, zeroox, criti)) continue;
            double d = reach(me, le);
            if (d <= REACH && d < bestDist && me.canSee(le)) {
                bestDist = d;
                best = le;
            }
        }
        return best;
    }

    private static boolean valid(ClientPlayerEntity me, LivingEntity e, boolean zeroox, boolean criti) {
        if (!e.isAlive()) return false;
        if (e instanceof PlayerEntity p) return Killer.isTarget(me, p);
        return criti && e instanceof Monster;
    }

    /** Расстояние от глаз до ближайшей точки хитбокса цели. */
    public static double reach(ClientPlayerEntity me, Entity target) {
        Vec3d eye = me.getEyePos();
        Box b = target.getBoundingBox();
        double dx = Math.max(Math.max(b.minX - eye.x, 0), eye.x - b.maxX);
        double dy = Math.max(Math.max(b.minY - eye.y, 0), eye.y - b.maxY);
        double dz = Math.max(Math.max(b.minZ - eye.z, 0), eye.z - b.maxZ);
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
