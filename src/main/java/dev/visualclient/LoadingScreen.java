package dev.visualclient;

import net.minecraft.client.gui.DrawContext;

import java.util.Random;

/**
 * Свой экран загрузки вместо красного Mojang. Шрифт Minecraft в момент загрузки ещё может быть не готов,
 * поэтому все буквы и цифры нарисованы пикселями прямо здесь, а не через TextRenderer.
 */
public final class LoadingScreen {
    private static final int COUNT = 70;
    private static final Random RNG = new Random();
    private static final float[] X = new float[COUNT], Y = new float[COUNT], SPEED = new float[COUNT],
            PHASE = new float[COUNT], SIZE = new float[COUNT];
    private static boolean ready;
    private static long last = System.nanoTime();

    /** Шрифт 5x7: каждая строка глифа это 5 бит. */
    private static final String[] GLYPH_KEYS = {"J", "U", "D", "E", "V", "I", "S", "A", "L",
            "0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "%"};
    private static final String[][] GLYPHS = {
            {"00111", "00010", "00010", "00010", "00010", "10010", "01100"},
            {"10001", "10001", "10001", "10001", "10001", "10001", "01110"},
            {"11110", "10001", "10001", "10001", "10001", "10001", "11110"},
            {"11111", "10000", "10000", "11110", "10000", "10000", "11111"},
            {"10001", "10001", "10001", "10001", "10001", "01010", "00100"},
            {"01110", "00100", "00100", "00100", "00100", "00100", "01110"},
            {"01111", "10000", "10000", "01110", "00001", "00001", "11110"},
            {"01110", "10001", "10001", "11111", "10001", "10001", "10001"},
            {"10000", "10000", "10000", "10000", "10000", "10000", "11111"},
            {"01110", "10001", "10011", "10101", "11001", "10001", "01110"},
            {"00100", "01100", "00100", "00100", "00100", "00100", "01110"},
            {"01110", "10001", "00001", "00010", "00100", "01000", "11111"},
            {"11110", "00001", "00001", "01110", "00001", "00001", "11110"},
            {"00010", "00110", "01010", "10010", "11111", "00010", "00010"},
            {"11111", "10000", "11110", "00001", "00001", "10001", "01110"},
            {"00110", "01000", "10000", "11110", "10001", "10001", "01110"},
            {"11111", "00001", "00010", "00100", "01000", "01000", "01000"},
            {"01110", "10001", "10001", "01110", "10001", "10001", "01110"},
            {"01110", "10001", "10001", "01111", "00001", "00010", "01100"},
            {"11001", "11010", "00010", "00100", "01000", "01011", "10011"},
    };

    private static String[] glyph(char c) {
        int i = GLYPH_KEYS.length;
        for (int k = 0; k < GLYPH_KEYS.length; k++) if (GLYPH_KEYS[k].charAt(0) == c) i = k;
        return i < GLYPHS.length ? GLYPHS[i] : null;
    }

    /** k от 0 до 1: общая прозрачность (используется при затухании). */
    private static int fade(int argb, float k) {
        int a = (int) (((argb >>> 24) & 255) * Math.max(0f, Math.min(1f, k)));
        return (a << 24) | (argb & 0xFFFFFF);
    }

    /** compact: идёт приветствие Welcome, оно рисует своё название и полосу, поэтому здесь только фон. */
    public static void render(DrawContext ctx, float progress, float alpha, boolean compact) {
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        long now = System.nanoTime();
        float dt = Math.min((now - last) / 1.0e9f, 0.1f);
        last = now;
        double t = System.currentTimeMillis() / 1000.0;
        int accent = Config.accent();

        // Фон: тёмный градиент и мягкое свечение у нижнего края
        ctx.fillGradient(0, 0, w, h, fade(0xFF07070D, alpha), fade(0xFF160C2A, alpha));
        ctx.fillGradient(0, h / 2, w, h, fade(Ui.alpha(accent, 0x00), alpha), fade(Ui.alpha(accent, 0x38), alpha));

        // Плывущие вверх частицы
        if (!ready) {
            for (int i = 0; i < COUNT; i++) spawn(i, w, h, true);
            ready = true;
        }
        for (int i = 0; i < COUNT; i++) {
            Y[i] -= SPEED[i] * dt;
            if (Y[i] < -4) spawn(i, w, h, false);
            float px = X[i] + (float) Math.sin(t * 0.8 + PHASE[i]) * 10f;
            int s = (int) SIZE[i];
            int a = 40 + (int) (SIZE[i] * 28);
            ctx.fill((int) px, (int) Y[i], (int) px + s, (int) Y[i] + s, fade(Ui.alpha(accent, a), alpha));
        }

        if (compact) return;

        // Название: пиксельные буквы, которые слегка «дышат» волной
        int p = Math.max(3, h / 80);
        String title = "JUDE VISUALS";
        int titleW = title.length() * 6 * p - p;
        int tx = (w - titleW) / 2, ty = h / 2 - 7 * p;
        for (int i = 0; i < title.length(); i++) {
            String[] g = glyph(title.charAt(i));
            if (g == null) continue;
            int wave = (int) Math.round(Math.sin(t * 2.4 + i * 0.55) * p * 0.6);
            int color = i < 4 ? accent : 0xFFFFFFFF;
            drawGlyph(ctx, g, tx + i * 6 * p + p / 2, ty + wave + p / 2, p, fade(0xFF000000, alpha * 0.55f));
            drawGlyph(ctx, g, tx + i * 6 * p, ty + wave, p, fade(color, alpha));
        }

        // Подпись-линия под названием
        int lineW = titleW / 2;
        ctx.fill(w / 2 - lineW / 2, ty + 10 * p, w / 2 + lineW / 2, ty + 10 * p + 1, fade(Ui.alpha(accent, 0xA0), alpha));

        // Полоса загрузки
        float pr = Math.max(0f, Math.min(1f, progress));
        int barW = Math.min(w * 2 / 5, 260), barH = 6;
        int bx = (w - barW) / 2, by = ty + 13 * p;
        Ui.round(ctx, bx - 1, by - 1, barW + 2, barH + 2, fade(Ui.alpha(accent, 0x50), alpha));
        Ui.round(ctx, bx, by, barW, barH, fade(0xFF14141E, alpha));
        int fill = (int) (barW * pr);
        if (fill > 1) {
            Ui.round(ctx, bx, by, fill, barH, fade(accent, alpha));
            int shine = (int) ((t * 0.7 % 1.0) * (fill + 20)) - 10;
            int sx0 = Math.max(bx, bx + shine), sx1 = Math.min(bx + fill, bx + shine + 10);
            if (sx1 > sx0) ctx.fill(sx0, by, sx1, by + barH, fade(0x66FFFFFF, alpha));
        }

        // Проценты
        String percent = (int) (pr * 100) + "%";
        int pp = Math.max(2, p / 2);
        int pw = percent.length() * 6 * pp - pp;
        for (int i = 0; i < percent.length(); i++) {
            String[] g = glyph(percent.charAt(i));
            if (g != null) drawGlyph(ctx, g, (w - pw) / 2 + i * 6 * pp, by + barH + 6, pp, fade(0xFFB8B8C8, alpha));
        }
    }

    private static void drawGlyph(DrawContext ctx, String[] rows, int x, int y, int p, int color) {
        for (int r = 0; r < rows.length; r++) {
            String row = rows[r];
            for (int c = 0; c < row.length(); c++) {
                if (row.charAt(c) == '1') ctx.fill(x + c * p, y + r * p, x + (c + 1) * p, y + (r + 1) * p, color);
            }
        }
    }

    private static void spawn(int i, int w, int h, boolean anywhere) {
        X[i] = RNG.nextFloat() * w;
        Y[i] = anywhere ? RNG.nextFloat() * h : h + 4;
        SIZE[i] = 1 + RNG.nextInt(3);
        SPEED[i] = 12 + SIZE[i] * 9 + RNG.nextFloat() * 18;
        PHASE[i] = RNG.nextFloat() * 6.28f;
    }
}
