package dev.visualclient;

import net.minecraft.client.gui.DrawContext;

/** Мелкие помощники для рисования. */
public final class Ui {
    /** Прямоугольник со срезанными углами (без наложения полупрозрачных слоёв). */
    public static void round(DrawContext c, int x, int y, int w, int h, int color) {
        c.fill(x + 1, y, x + w - 1, y + h, color);
        c.fill(x, y + 1, x + 1, y + h - 1, color);
        c.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    /** Скруглённый прямоугольник с радиусом r. Строки не перекрываются, поэтому прозрачность не «плывёт». */
    public static void rrect(DrawContext c, int x, int y, int w, int h, int r, int color) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = r - (int) Math.round(Math.sqrt(r * (double) r - dy * dy));
            c.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            c.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
        }
        c.fill(x, y + r, x + w, y + h - r, color);
    }

    /** Мягкое свечение вокруг панели. */
    public static void glow(DrawContext c, int x, int y, int w, int h, int r, int color) {
        for (int k = 3; k >= 1; k--) {
            rrect(c, x - k, y - k, w + 2 * k, h + 2 * k, r + k, alpha(color, 0x12));
        }
    }

    /** Стеклянная панель: свечение, тёмный фон, блик сверху и градиентная линия снизу. */
    public static void panel(DrawContext c, int x, int y, int w, int h) {
        glow(c, x, y, w, h, 4, Config.accent());
        rrect(c, x, y, w, h, 4, 0xC4101018);
        c.fill(x + 4, y + 1, x + w - 4, y + 2, 0x18FFFFFF);
        hline(c, x + 4, y + h - 1, w - 8, 1, 1f);
    }

    /** Горизонтальная полоса с градиентом темы. */
    public static void hline(DrawContext c, int x, int y, int w, int h, float a) {
        for (int i = 0; i < w; i += 2) {
            int col = fade(Config.grad(w <= 1 ? 0 : i / (float) w), a);
            c.fill(x + i, y, x + Math.min(i + 2, w), y + h, col);
        }
    }

    /** Полоса со своим градиентом c1 -> c2. */
    public static void hgrad(DrawContext c, int x, int y, int w, int h, int c1, int c2, float a) {
        for (int i = 0; i < w; i += 2) {
            c.fill(x + i, y, x + Math.min(i + 2, w), y + h, fade(mix(c1, c2, w <= 1 ? 0 : i / (float) w), a));
        }
    }

    /** Кольцо (дуга от верха по часовой стрелке) долей frac. */
    public static void ring(DrawContext c, int cx, int cy, int r, float frac, int color, int thick) {
        int steps = Math.max(24, (int) (2 * Math.PI * r * 1.6));
        int n = (int) (steps * Math.max(0f, Math.min(1f, frac)));
        for (int i = 0; i < n; i++) {
            double ang = -Math.PI / 2 + i / (double) steps * Math.PI * 2;
            int px = cx + (int) Math.round(Math.cos(ang) * r) - thick / 2;
            int py = cy + (int) Math.round(Math.sin(ang) * r) - thick / 2;
            c.fill(px, py, px + thick, py + thick, color);
        }
    }

    public static int alpha(int color, int a) {
        return (a << 24) | (color & 0xFFFFFF);
    }

    /** Умножает альфу цвета на a (0..1). */
    public static int fade(int color, float a) {
        int al = (int) (((color >>> 24) & 255) * Math.max(0f, Math.min(1f, a)));
        return (al << 24) | (color & 0xFFFFFF);
    }

    public static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    public static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
