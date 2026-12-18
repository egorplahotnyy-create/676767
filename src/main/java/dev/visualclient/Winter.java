package dev.visualclient;

import net.minecraft.client.gui.DrawContext;

import java.util.Random;

/** Снегопад и холодный оттенок поверх экрана. */
public final class Winter {
    private static final int COUNT = 140;
    private static final Random RNG = new Random();
    private static final float[] X = new float[COUNT], Y = new float[COUNT],
            SPEED = new float[COUNT], DRIFT = new float[COUNT], SIZE = new float[COUNT];
    private static boolean ready;
    private static long last = System.nanoTime();

    public static void render(DrawContext ctx) {
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        long now = System.nanoTime();
        float dt = Math.min((now - last) / 1.0e9f, 0.1f);
        last = now;

        if (!ready) {
            for (int i = 0; i < COUNT; i++) spawn(i, w, h, true);
            ready = true;
        }

        ctx.fill(0, 0, w, h, 0x163A78FF);
        int n = Module.FAST_MODE.enabled ? COUNT / 3 : COUNT;
        for (int i = 0; i < n; i++) {
            Y[i] += SPEED[i] * dt;
            X[i] += (DRIFT[i] + (float) Math.sin(now / 8.0e8 + i) * 6f) * dt;
            if (Y[i] > h || X[i] < -4 || X[i] > w + 4) spawn(i, w, h, false);
            int s = (int) SIZE[i];
            int alpha = 120 + (int) (SIZE[i] * 30);
            ctx.fill((int) X[i], (int) Y[i], (int) X[i] + s, (int) Y[i] + s, (Math.min(alpha, 255) << 24) | 0xFFFFFF);
        }
    }

    private static void spawn(int i, int w, int h, boolean anywhere) {
        X[i] = RNG.nextFloat() * w;
        Y[i] = anywhere ? RNG.nextFloat() * h : -4;
        SIZE[i] = 1 + RNG.nextInt(3);
        SPEED[i] = 20 + SIZE[i] * 14 + RNG.nextFloat() * 20;
        DRIFT[i] = -8 + RNG.nextFloat() * 16;
    }
}
