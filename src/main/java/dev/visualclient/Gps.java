package dev.visualclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

/** Метка по координатам X и Z: стрелка, расстояние и полоса-компас. */
public final class Gps {
    public static boolean active;
    private static double targetX, targetZ;
    private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

    public static void set(double x, double z) {
        targetX = x;
        targetZ = z;
        active = true;
    }

    public static void clear() {
        active = false;
    }

    public static int distance(ClientPlayerEntity p) {
        double dx = targetX - p.getX(), dz = targetZ - p.getZ();
        return (int) Math.round(Math.sqrt(dx * dx + dz * dz));
    }

    /** Угол до цели относительно взгляда: больше нуля, значит цель справа. */
    public static float diff(ClientPlayerEntity p) {
        double dx = targetX - p.getX(), dz = targetZ - p.getZ();
        float yaw = (float) (MathHelper.atan2(dz, dx) * 180.0 / Math.PI) - 90f;
        return MathHelper.wrapDegrees(yaw - p.getYaw());
    }

    public static String arrow(ClientPlayerEntity p) {
        int i = Math.floorMod(Math.round(diff(p) / 45f), 8);
        return ARROWS[i];
    }

    public static void tick(MinecraftClient mc) {
        if (!active || mc.player == null) return;
        if (distance(mc.player) < 3) {
            active = false;
            mc.player.sendMessage(Text.literal("§b[GPS]§r Вы на месте"), false);
        }
    }
}
