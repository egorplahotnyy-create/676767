package dev.visualclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Overlay;

import java.util.HashMap;
import java.util.Map;

/**
 * Приветствие при запуске игры. Рисуется поверх экрана загрузки Mojang:
 * буквы «Jude Visuals» собираются из пикселей, по ним проходит блик, затем «вас приветствует».
 * После этого анимация растворяется, и остаётся обычная загрузка Minecraft.
 * Один раз за запуск. Отключается функцией Welcome в меню (Misc).
 */
public final class Welcome {
    private static final float TOTAL = 4000f;
    private static final String TEXT = "JUDE VISUALS";
    private static final Map<Character, String[]> FONT = new HashMap<>();
    private static boolean installed;
    private static boolean running;

    /** Идёт ли сейчас анимация приветствия (тогда свой экран загрузки не рисует название и полосу). */
    public static boolean active() {
        return running;
    }

    static {
        FONT.put('J', new String[]{"..###", "...#.", "...#.", "...#.", "...#.", "#..#.", ".##.."});
        FONT.put('U', new String[]{"#...#", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."});
        FONT.put('D', new String[]{"####.", "#...#", "#...#", "#...#", "#...#", "#...#", "####."});
        FONT.put('E', new String[]{"#####", "#....", "#....", "####.", "#....", "#....", "#####"});
        FONT.put('V', new String[]{"#...#", "#...#", "#...#", "#...#", "#...#", ".#.#.", "..#.."});
        FONT.put('I', new String[]{"#####", "..#..", "..#..", "..#..", "..#..", "..#..", "#####"});
        FONT.put('S', new String[]{".####", "#....", "#....", ".###.", "....#", "....#", "####."});
        FONT.put('A', new String[]{".###.", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"});
        FONT.put('L', new String[]{"#....", "#....", "#....", "#....", "#....", "#....", "#####"});
    }

    /** Вызывается из тика клиента. Первый же тик приходится на время загрузки ресурсов. */
    public static void tick(MinecraftClient mc) {
        if (installed || !Module.WELCOME.enabled) return;
        installed = true;
        running = true;
        mc.setOverlay(new Wrapper(mc.getOverlay()));
    }

    /** Накладывается на экран загрузки Mojang: сначала рисует его, потом поверх свою анимацию. */
    private static final class Wrapper extends Overlay {
        private Overlay delegate;
        private long start = -1;

        Wrapper(Overlay delegate) {
            this.delegate = delegate;
        }

        @Override
        public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (start < 0) start = System.nanoTime();
            if (delegate != null) {
                delegate.render(ctx, mouseX, mouseY, delta);
                // Загрузка Mojang закончилась раньше анимации и сняла оверлей: возвращаем свой.
                if (mc.getOverlay() != this) {
                    delegate = null;
                    mc.setOverlay(this);
                }
            }
            float ms = (System.nanoTime() - start) / 1.0e6f;
            if (ms >= TOTAL) {
                running = false;
                mc.setOverlay(delegate);
                return;
            }
            draw(ctx, mc, ms);
        }

        @Override
        public boolean pausesGame() {
            return delegate != null && delegate.pausesGame();
        }
    }

    private static float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    private static float easeOut(float t) {
        float k = 1f - t;
        return 1f - k * k * k;
    }

    private static void draw(DrawContext ctx, MinecraftClient mc, float ms) {
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        float layer = Math.min(clamp(ms / 350f), clamp((TOTAL - ms) / 900f));

        ctx.fillGradient(0, 0, sw, sh, Ui.fade(0xFF0A0A12, layer), Ui.fade(0xFF181026, layer));

        // Плывущие вверх частицы
        for (int i = 0; i < 40; i++) {
            float rx = ((i * 7919) % 1000) / 1000f, ry = ((i * 104729) % 1000) / 1000f;
            float speed = 18f + (i % 5) * 9f;
            int px = (int) (rx * sw);
            int py = sh - (int) ((ry * sh + ms / 1000f * speed) % sh);
            int size = 1 + i % 2;
            ctx.fill(px, py, px + size, py + size, Ui.fade(Config.grad(rx), layer * 0.4f));
        }

        // Размер пикселя подбираем под ширину окна
        int cells = 0;
        for (char ch : TEXT.toCharArray()) cells += ch == ' ' ? 3 : 6;
        cells -= 1;
        int px = Math.max(2, Math.min(7, (int) (sw * 0.62f) / cells));
        int textW = cells * px, textH = 7 * px;
        int x0 = (sw - textW) / 2, y0 = sh / 2 - textH / 2 - 8;

        // Мягкое свечение за надписью
        float glow = easeOut(clamp((ms - 300f) / 1200f)) * layer;
        for (int k = 4; k >= 1; k--) {
            Ui.rrect(ctx, x0 - k * 6, y0 - k * 4, textW + k * 12, textH + k * 8, 8 + k * 2,
                    Ui.alpha(Config.accent(), (int) (9 * glow)));
        }

        // Блик проходит по надписи после того, как все буквы собрались
        float shine = clamp((ms - 1700f) / 900f) * 1.5f - 0.25f;

        int cx = 0, letter = 0;
        for (char ch : TEXT.toCharArray()) {
            if (ch == ' ') {
                cx += 3;
                continue;
            }
            String[] g = FONT.get(ch);
            float t = clamp((ms - 350f - letter * 95f) / 600f);
            letter++;
            for (int r = 0; r < 7; r++) {
                for (int c = 0; c < 5; c++) {
                    if (g[r].charAt(c) != '#') continue;
                    float local = clamp(t * 1.5f - (r * 5 + c) / 35f * 0.5f);
                    if (local <= 0f) continue;
                    float e = easeOut(local);
                    float frac = (cx + c) / (float) cells;
                    int col = Config.grad(frac);
                    float band = Math.max(0f, 1f - Math.abs(frac - shine) / 0.12f);
                    col = Ui.mix(col, 0xFFFFFFFF, band * 0.85f);
                    int x = x0 + (cx + c) * px;
                    int y = y0 + r * px - (int) ((1f - e) * px * 7);
                    ctx.fill(x, y, x + px - (px > 3 ? 1 : 0), y + px - (px > 3 ? 1 : 0), Ui.fade(col, e * layer));
                }
            }
            cx += 6;
        }

        // Линия под надписью растёт от центра
        float line = easeOut(clamp((ms - 1300f) / 700f));
        int lw = (int) (textW * line);
        Ui.hgrad(ctx, (sw - lw) / 2, y0 + textH + 8, lw, 2, Config.grad(0f), Config.grad(1f), layer);

        // «вас приветствует» поднимается и проявляется
        float sub = easeOut(clamp((ms - 1400f) / 800f)) * layer;
        if (sub > 0.08f) {
            int sy = y0 + textH + 18 + (int) ((1f - sub) * 6);
            ctx.drawCenteredTextWithShadow(mc.textRenderer, "вас приветствует", sw / 2, sy, Ui.fade(0xFFFFFFFF, sub));
        }

        // Тонкая полоса прогресса внизу
        int bw = Math.min(160, sw / 3);
        int bx = (sw - bw) / 2, by = sh - sh / 6;
        Ui.rrect(ctx, bx, by, bw, 3, 1, Ui.fade(0x33FFFFFF, layer));
        Ui.hgrad(ctx, bx, by, (int) (bw * clamp(ms / TOTAL)), 3, Config.grad(0f), Config.grad(1f), layer);
    }
}
