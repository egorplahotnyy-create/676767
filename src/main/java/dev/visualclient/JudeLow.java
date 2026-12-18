package dev.visualclient;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/**
 * Judelow: автоматика «кристалл под врагом».
 * 1. Если рядом с врагом есть обсидиан или бедрок со свободной клеткой сверху, ставит туда кристалл
 *    (клетка прямо под врагом подходит, как только он оторвался от земли и не мешает постановке).
 * 2. Если такой опоры нет, а враг стоит на земле и ниже в его колонне есть обсидиан или бедрок,
 *    выкапывает блок под его ногами.
 * 3. Бьёт свой кристалл возле врага, когда он не слишком близко к вам.
 * Ограничение ванили: кристалл не ставится, пока хитбокс любого существа пересекает клетку 1x2 над опорой.
 */
public final class JudeLow {
    private static final double REACH = 4.5;
    private static int cooldown;
    private static int origSlot = -1;
    private static BlockPos mining;

    public static void tick(MinecraftClient mc) {
        if (cooldown > 0) cooldown--;
        if (!Module.JUDELOW.enabled || mc.player == null || mc.world == null || mc.interactionManager == null
                || mc.currentScreen != null) {
            reset(mc);
            return;
        }
        ClientPlayerEntity p = mc.player;
        if (!p.isAlive() || p.isSpectator() || p.getHealth() + p.getAbsorptionAmount() <= 8f) {
            reset(mc);
            return;
        }
        PlayerEntity target = nearest(mc, p);
        if (target == null) {
            reset(mc);
            return;
        }

        EndCrystalEntity crystal = crystalNear(mc, p, target);
        if (crystal != null) {
            mc.interactionManager.attackEntity(p, crystal);
            p.swingHand(Hand.MAIN_HAND);
            return;
        }

        BlockPos base = findBase(mc, p, target);
        if (base != null) {
            stopDig(mc);
            if (cooldown > 0) return;
            int slot = hotbar(p, Items.END_CRYSTAL);
            if (slot < 0) return;
            select(p, slot);
            Vec3d hit = new Vec3d(base.getX() + 0.5, base.getY() + 1.0, base.getZ() + 0.5);
            mc.interactionManager.interactBlock(p, Hand.MAIN_HAND, new BlockHitResult(hit, Direction.UP, base, false));
            p.swingHand(Hand.MAIN_HAND);
            cooldown = 3;
            return;
        }

        if (target.isOnGround()) dig(mc, p, target);
        else stopDig(mc);
    }

    private static PlayerEntity nearest(MinecraftClient mc, ClientPlayerEntity p) {
        PlayerEntity best = null;
        double bestDist = 6.0 * 6.0;
        for (PlayerEntity t : mc.world.getPlayers()) {
            if (!Killer.isTarget(p, t)) continue;
            double d = p.squaredDistanceTo(t);
            if (d < bestDist) {
                bestDist = d;
                best = t;
            }
        }
        return best;
    }

    /** Свой кристалл возле врага: в досягаемости и не вплотную к вам. */
    private static EndCrystalEntity crystalNear(MinecraftClient mc, ClientPlayerEntity p, PlayerEntity t) {
        Box area = t.getBoundingBox().expand(4.0);
        List<EndCrystalEntity> list = mc.world.getEntitiesByClass(EndCrystalEntity.class, area, e -> e.isAlive());
        EndCrystalEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (EndCrystalEntity c : list) {
            if (p.squaredDistanceTo(c) < 3.0 * 3.0) continue;
            if (Crit.reach(p, c) > REACH) continue;
            double d = c.squaredDistanceTo(t);
            if (d < bestDist) {
                bestDist = d;
                best = c;
            }
        }
        return best;
    }

    /** Лучшая опора (обсидиан или бедрок) рядом с врагом, куда сейчас можно поставить кристалл. */
    private static BlockPos findBase(MinecraftClient mc, ClientPlayerEntity p, PlayerEntity t) {
        if (hotbar(p, Items.END_CRYSTAL) < 0) return null;
        BlockPos feet = BlockPos.ofFloored(t.getX(), t.getY(), t.getZ());
        Vec3d eye = p.getEyePos();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (int dy = -3; dy <= 0; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos b = feet.add(dx, dy, dz);
                    BlockState st = mc.world.getBlockState(b);
                    if (!st.isOf(Blocks.OBSIDIAN) && !st.isOf(Blocks.BEDROCK)) continue;
                    BlockPos up = b.up();
                    if (!mc.world.isAir(up)) continue;
                    Vec3d top = new Vec3d(b.getX() + 0.5, b.getY() + 1.0, b.getZ() + 0.5);
                    if (eye.distanceTo(top) > REACH) continue;
                    double toMe = p.squaredDistanceTo(top);
                    if (toMe < 3.0 * 3.0) continue;
                    // Та же проверка, что в ваниле: клетка 1x2 над опорой не должна пересекаться с существами.
                    Box cell = new Box(up.getX(), up.getY(), up.getZ(), up.getX() + 1.0, up.getY() + 2.0, up.getZ() + 1.0);
                    if (!mc.world.getOtherEntities(null, cell).isEmpty()) continue;
                    double d = t.squaredDistanceTo(top);
                    if (d > 3.5 * 3.5) continue;
                    if (d < bestDist) {
                        bestDist = d;
                        best = b;
                    }
                }
            }
        }
        return best;
    }

    /** Выкапывает блок под ногами врага, если ниже в его колонне есть обсидиан или бедрок. */
    private static void dig(MinecraftClient mc, ClientPlayerEntity p, PlayerEntity t) {
        BlockPos under = BlockPos.ofFloored(t.getX(), t.getY() - 0.5, t.getZ());
        BlockState st = mc.world.getBlockState(under);
        if (st.isAir() || st.isOf(Blocks.OBSIDIAN) || st.isOf(Blocks.BEDROCK)
                || st.getHardness(mc.world, under) < 0f) {
            stopDig(mc);
            return;
        }
        boolean baseBelow = false;
        for (int i = 1; i <= 3; i++) {
            BlockState below = mc.world.getBlockState(under.down(i));
            if (below.isOf(Blocks.OBSIDIAN) || below.isOf(Blocks.BEDROCK)) {
                baseBelow = true;
                break;
            }
        }
        if (!baseBelow) {
            stopDig(mc);
            return;
        }
        Vec3d center = Vec3d.ofCenter(under);
        if (p.getEyePos().distanceTo(center) > REACH) {
            stopDig(mc);
            return;
        }
        int tool = bestTool(p, st);
        if (tool >= 0) select(p, tool);
        if (!under.equals(mining)) {
            mc.interactionManager.attackBlock(under, Direction.UP);
            mining = under;
        } else {
            mc.interactionManager.updateBlockBreakingProgress(under, Direction.UP);
        }
        p.swingHand(Hand.MAIN_HAND);
    }

    private static int bestTool(ClientPlayerEntity p, BlockState state) {
        int best = -1;
        float bestSpeed = 1.0f;
        for (int i = 0; i < 9; i++) {
            ItemStack s = p.getInventory().getStack(i);
            float speed = s.getMiningSpeedMultiplier(state);
            if (speed > bestSpeed) {
                bestSpeed = speed;
                best = i;
            }
        }
        return best;
    }

    private static int hotbar(ClientPlayerEntity p, net.minecraft.item.Item item) {
        for (int i = 0; i < 9; i++) {
            if (p.getInventory().getStack(i).isOf(item)) return i;
        }
        return -1;
    }

    private static void select(ClientPlayerEntity p, int slot) {
        int cur = p.getInventory().getSelectedSlot();
        if (cur == slot) return;
        if (origSlot == -1) origSlot = cur;
        p.getInventory().setSelectedSlot(slot);
    }

    private static void stopDig(MinecraftClient mc) {
        if (mining != null && mc.interactionManager != null) mc.interactionManager.cancelBlockBreaking();
        mining = null;
    }

    private static void reset(MinecraftClient mc) {
        stopDig(mc);
        if (origSlot != -1 && mc.player != null) mc.player.getInventory().setSelectedSlot(origSlot);
        origSlot = -1;
    }
}
