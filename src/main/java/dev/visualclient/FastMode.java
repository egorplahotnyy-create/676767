package dev.visualclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import net.minecraft.particle.ParticlesMode;

/** Облегчает графику, пока включён, и возвращает прежние настройки при выключении. */
public final class FastMode {
    private static boolean applied;
    private static ParticlesMode particles;
    private static boolean shadows;
    private static int blend;
    private static double distance;

    public static void tick(MinecraftClient mc) {
        GameOptions o = mc.options;
        if (Module.FAST_MODE.enabled && !applied) {
            particles = o.getParticles().getValue();
            shadows = o.getEntityShadows().getValue();
            blend = o.getBiomeBlendRadius().getValue();
            distance = o.getEntityDistanceScaling().getValue();
            o.getParticles().setValue(ParticlesMode.MINIMAL);
            o.getEntityShadows().setValue(false);
            o.getBiomeBlendRadius().setValue(0);
            o.getEntityDistanceScaling().setValue(0.5);
            applied = true;
        } else if (!Module.FAST_MODE.enabled && applied) {
            o.getParticles().setValue(particles);
            o.getEntityShadows().setValue(shadows);
            o.getBiomeBlendRadius().setValue(blend);
            o.getEntityDistanceScaling().setValue(distance);
            applied = false;
        }
    }
}
