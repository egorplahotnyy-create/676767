package dev.visualclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;

public final class Hud {
    private static final int BG = 0xC4101018;
    private static final int WHITE = 0xFFFFFFFF;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private static final Deque<Long> LEFT = new ArrayDeque<>();
    private static final Deque<Long> RIGHT = new ArrayDeque<>();
    private static boolean leftDown, rightDown;

    public static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        trackClicks(mc);
        if (mc.player == null || mc.options.hudHidden) return;
        if (Module.WINTER.enabled) Winter.render(ctx);
        if (mc.getDebugHud().shouldShowDebugHud()) return;
        // Траектории считаются в экранных координатах, масштаб HUD на них не действует.
        Trajectory.render(ctx, mc, tickCounter);
        Esp.render(ctx, mc, tickCounter);
        Gm1.render(ctx, mc);
        // Элементы HUD рисуются в «виртуальных» координатах, масштаб задаёт Config.hudScale.
        float s = Config.hudScale;
        var matrices = ctx.getMatrices();
        matrices.pushMatrix();
        matrices.scale(s, s);
        try {
            for (Module m : Module.values()) {
                if (m.category == Module.Category.HUD && m.enabled) draw(ctx, mc, m);
            }
        } finally {
            matrices.popMatrix();
        }
    }

    /** Ширина и высота экрана в координатах HUD (с учётом масштаба). */
    public static int vw(int screenWidth) {
        return Math.max(1, Math.round(screenWidth / Config.hudScale));
    }

    public static int vh(int screenHeight) {
        return Math.max(1, Math.round(screenHeight / Config.hudScale));
    }

    private static void draw(DrawContext ctx, MinecraftClient mc, Module m) {
        ClientPlayerEntity p = mc.player;
        switch (m) {
            case WATERMARK -> watermark(ctx, mc, m);
            case TARGET_HUD -> TargetHud.render(ctx, mc, m, mc.currentScreen instanceof dev.visualclient.gui.HudEditorScreen);
            case FPS -> text(ctx, mc, m, "FPS ", String.valueOf(mc.getCurrentFps()));
            case PING -> {
                PlayerListEntry entry = mc.getNetworkHandler() == null ? null
                        : mc.getNetworkHandler().getPlayerListEntry(p.getUuid());
                text(ctx, mc, m, "Ping ", (entry == null ? 0 : entry.getLatency()) + " ms");
            }
            case COORDS -> text(ctx, mc, m, "XYZ ",
                    String.format("%d %d %d", p.getBlockX(), p.getBlockY(), p.getBlockZ()));
            case DIRECTION -> text(ctx, mc, m, "Facing ", p.getHorizontalFacing().asString());
            case CLOCK -> text(ctx, mc, m, "Time ", LocalTime.now().format(TIME));
            case CPS -> text(ctx, mc, m, "CPS ", LEFT.size() + " | " + RIGHT.size());
            case KEYSTROKES -> keystrokes(ctx, mc, m);
            case GPS -> gps(ctx, mc, m, p);
            case KEY_BINDS -> keyBinds(ctx, mc, m);
            case ARMOR -> armor(ctx, mc, m);
            case POTIONS -> potions(ctx, mc, m);
            case ARRAY_LIST -> arrayList(ctx, mc);
            default -> { }
        }
    }

    private static void text(DrawContext ctx, MinecraftClient mc, Module m, String label, String value) {
        int labelWidth = mc.textRenderer.getWidth(label);
        m.width = labelWidth + mc.textRenderer.getWidth(value) + 16;
        m.height = 16;
        int x = clampX(ctx, m), y = clampY(ctx, m);
        Ui.panel(ctx, x, y, m.width, m.height);
        ctx.fillGradient(x + 3, y + 4, x + 5, y + m.height - 4, Config.grad(0f), Config.grad(1f));
        ctx.drawTextWithShadow(mc.textRenderer, label, x + 9, y + 4, Config.accent());
        ctx.drawTextWithShadow(mc.textRenderer, value, x + 9 + labelWidth, y + 4, WHITE);
    }

    /** Название, серверный IP и логотип с шапкой (Santa hat при включённом Winter). */
    private static void watermark(DrawContext ctx, MinecraftClient mc, Module m) {
        String ip = serverAddress(mc);
        int nameW = mc.textRenderer.getWidth(Brand.name());
        int ipW = mc.textRenderer.getWidth(ip);
        int badge = 16;
        int nameX = 4 + badge + 6;
        int divX = nameX + nameW + 7;
        int ipX = divX + 8;
        m.width = ipX + ipW + 8;
        m.height = 22;
        int x = clampX(ctx, m), y = clampY(ctx, m);
        Ui.panel(ctx, x, y, m.width, m.height);

        // логотип
        int bx = x + 4, by = y + 3;
        Ui.rrect(ctx, bx, by, badge, badge, 4, Config.grad(1f));
        ctx.fillGradient(bx + 2, by + 1, bx + badge - 2, by + badge - 1, Config.grad(0f), Config.grad(1f));
        ctx.drawCenteredTextWithShadow(mc.textRenderer, Brand.tag(), bx + badge / 2, by + 4, 0xFF101015);
        if (Module.WINTER.enabled) santaHat(ctx, bx, by);

        // название
        ctx.drawTextWithShadow(mc.textRenderer, Brand.first(), x + nameX, y + 7, Config.accent());
        ctx.drawTextWithShadow(mc.textRenderer, Brand.second(), x + nameX + mc.textRenderer.getWidth(Brand.first() + " "),
                y + 7, WHITE);

        // разделитель и IP сервера
        ctx.fill(x + divX, y + 5, x + divX + 1, y + m.height - 5, 0x30FFFFFF);
        boolean online = mc.getCurrentServerEntry() != null;
        ctx.fill(x + ipX - 4, y + 10, x + ipX - 1, y + 13, online ? 0xFF55E080 : 0xFF8A8A96);
        ctx.drawTextWithShadow(mc.textRenderer, ip, x + ipX + 2, y + 7, 0xFFB4B4C0);
    }

    public static String serverAddress(MinecraftClient mc) {
        if (Module.STREAMER.enabled) return "hidden";
        ServerInfo info = mc.getCurrentServerEntry();
        if (info != null) return info.address;
        return mc.isInSingleplayer() ? "Singleplayer" : "Local";
    }

    /** Пиксельная шапка Деда Мороза над левым верхним углом логотипа. */
    private static void santaHat(DrawContext ctx, int bx, int by) {
        int red = 0xFFE53B3B, dark = 0xFFB82A2A, white = 0xFFFFFFFF;
        ctx.fill(bx + 3, by - 4, bx + 10, by - 3, red);
        ctx.fill(bx + 2, by - 3, bx + 11, by - 2, red);
        ctx.fill(bx + 1, by - 2, bx + 12, by - 1, dark);
        ctx.fill(bx + 1, by - 1, bx + 13, by, red);
        ctx.fill(bx + 9, by - 6, bx + 12, by - 4, red);
        ctx.fill(bx + 11, by - 7, bx + 14, by - 5, white);
        ctx.fill(bx, by, bx + 14, by + 2, white);
    }

    /** GPS: большая стрелка над прицелом и расстояние в метрах под ней. */
    private static void gps(DrawContext ctx, MinecraftClient mc, Module m, ClientPlayerEntity p) {
        m.width = 0;
        m.height = 0;
        if (!Gps.active) return;
        float diff = Gps.diff(p);
        int color = Math.abs(diff) < 12f ? 0xFF55E080 : Config.accent();
        int cx = vw(ctx.getScaledWindowWidth()) / 2, cy = vh(ctx.getScaledWindowHeight()) / 2 - 40;
        float bob = (float) Math.sin(System.currentTimeMillis() / 260.0) * 1.2f;

        var matrices = ctx.getMatrices();
        matrices.pushMatrix();
        matrices.translate(cx, cy + bob);
        matrices.rotate((float) Math.toRadians(diff));
        matrices.pushMatrix();
        matrices.scale(1.4f, 1.4f);
        arrowShape(ctx, 0xFF000000);
        matrices.popMatrix();
        arrowShape(ctx, color);
        matrices.popMatrix();

        String dist = Gps.distance(p) + " м";
        int tw = mc.textRenderer.getWidth(dist);
        Ui.rrect(ctx, cx - tw / 2 - 5, cy + 17, tw + 10, 13, 3, BG);
        ctx.fill(cx - tw / 2 - 3, cy + 29, cx + tw / 2 + 3, cy + 30, color);
        ctx.drawTextWithShadow(mc.textRenderer, dist, cx - tw / 2, cy + 20, WHITE);
    }

    /** Стрелка вверх вокруг точки (0, 0): наконечник и ножка из прямоугольников. */
    private static void arrowShape(DrawContext ctx, int color) {
        for (int r = 0; r < 10; r++) ctx.fill(-r, -12 + r, r + 1, -11 + r, color);
        ctx.fill(-3, -2, 4, 9, color);
    }

    /** Окно Key binds: все функции с бинд-клавишей и их состояние, плюс бинды на команды. */
    private static void keyBinds(DrawContext ctx, MinecraftClient mc, Module m) {
        List<Module> list = new ArrayList<>();
        for (Module x : Module.values()) {
            if (x.key >= 0 && x != Module.HUD_SCALE) list.add(x);
        }
        java.util.Map<Integer, String> commands = Config.comBinds();

        int nameW = 0, keyW = 0;
        for (Module x : list) {
            nameW = Math.max(nameW, mc.textRenderer.getWidth(x.title));
            keyW = Math.max(keyW, mc.textRenderer.getWidth("[" + Binds.name(x.key) + "]"));
        }
        for (java.util.Map.Entry<Integer, String> e : commands.entrySet()) {
            nameW = Math.max(nameW, Math.min(70, mc.textRenderer.getWidth(e.getValue())));
            keyW = Math.max(keyW, mc.textRenderer.getWidth("[" + Binds.name(e.getKey()) + "]"));
        }
        int stateW = mc.textRenderer.getWidth("OFF");
        int title = mc.textRenderer.getWidth("Key binds");
        m.width = Math.max(title + 16, nameW + keyW + stateW + 28);
        int rows = list.size() + commands.size();
        m.height = 19 + Math.max(1, rows) * 12 + 3;
        int x = clampX(ctx, m), y = clampY(ctx, m);

        Ui.panel(ctx, x, y, m.width, m.height);
        ctx.drawTextWithShadow(mc.textRenderer, "Key binds", x + 8, y + 5, Config.accent());
        ctx.fill(x + 6, y + 16, x + m.width - 6, y + 17, 0x30FFFFFF);

        int ry = y + 21;
        if (rows == 0) {
            ctx.drawTextWithShadow(mc.textRenderer, "нет биндов", x + 8, ry, 0xFF8A8A96);
            return;
        }
        for (Module f : list) {
            boolean on = f.enabled;
            ctx.fill(x + 4, ry, x + 5, ry + 9, on ? 0xFF55E080 : 0xFF3A3A44);
            ctx.drawTextWithShadow(mc.textRenderer, f.title, x + 8, ry + 1, on ? WHITE : 0xFFB0B0BA);
            ctx.drawTextWithShadow(mc.textRenderer, "[" + Binds.name(f.key) + "]", x + 12 + nameW, ry + 1, 0xFF8A8A96);
            String state = on ? "ON" : "OFF";
            ctx.drawTextWithShadow(mc.textRenderer, state, x + m.width - 7 - mc.textRenderer.getWidth(state),
                    ry + 1, on ? 0xFF55E080 : 0xFFFF5566);
            ry += 12;
        }
        for (java.util.Map.Entry<Integer, String> e : commands.entrySet()) {
            ctx.fill(x + 4, ry, x + 5, ry + 9, 0xFF6C8CFF);
            ctx.drawTextWithShadow(mc.textRenderer, mc.textRenderer.trimToWidth(e.getValue(), 70), x + 8, ry + 1, 0xFFC8D4FF);
            ctx.drawTextWithShadow(mc.textRenderer, "[" + Binds.name(e.getKey()) + "]", x + 12 + nameW, ry + 1, 0xFF8A8A96);
            String cmd = "CMD";
            ctx.drawTextWithShadow(mc.textRenderer, cmd, x + m.width - 7 - mc.textRenderer.getWidth(cmd), ry + 1, 0xFF6C8CFF);
            ry += 12;
        }
    }

    private static void keystrokes(DrawContext ctx, MinecraftClient mc, Module m) {
        m.width = 62;
        m.height = 62;
        int x = clampX(ctx, m), y = clampY(ctx, m);
        key(ctx, mc, x + 21, y, 20, "W", mc.options.forwardKey);
        key(ctx, mc, x, y + 21, 20, "A", mc.options.leftKey);
        key(ctx, mc, x + 21, y + 21, 20, "S", mc.options.backKey);
        key(ctx, mc, x + 42, y + 21, 20, "D", mc.options.rightKey);
        key(ctx, mc, x, y + 42, 62, "SPACE", mc.options.jumpKey);
    }

    private static void key(DrawContext ctx, MinecraftClient mc, int x, int y, int w, String name, KeyBinding key) {
        boolean down = key.isPressed();
        Ui.rrect(ctx, x, y, w, 20, 4, down ? Ui.alpha(Config.accent(), 0xD0) : BG);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, name, x + w / 2, y + 6, down ? 0xFF101015 : WHITE);
    }

    private static void armor(DrawContext ctx, MinecraftClient mc, Module m) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
                EquipmentSlot.FEET, EquipmentSlot.MAINHAND};
        m.width = slots.length * 18;
        m.height = 18;
        int x = clampX(ctx, m), y = clampY(ctx, m);
        Ui.panel(ctx, x - 2, y - 2, m.width + 4, m.height + 4);
        for (int i = 0; i < slots.length; i++) {
            ItemStack stack = mc.player.getEquippedStack(slots[i]);
            if (stack.isEmpty()) continue;
            ctx.drawItem(stack, x + i * 18 + 1, y + 1);
            ctx.drawStackOverlay(mc.textRenderer, stack, x + i * 18 + 1, y + 1);
        }
    }

    private static void potions(DrawContext ctx, MinecraftClient mc, Module m) {
        List<String> lines = new ArrayList<>();
        for (StatusEffectInstance e : mc.player.getStatusEffects()) {
            if (!e.shouldShowIcon()) continue;
            String time = e.isInfinite() ? "∞"
                    : String.format("%d:%02d", e.getDuration() / 1200, e.getDuration() / 20 % 60);
            lines.add(e.getEffectType().value().getName().getString()
                    + " " + (e.getAmplifier() + 1) + "  " + time);
        }
        m.width = 60;
        for (String line : lines) m.width = Math.max(m.width, mc.textRenderer.getWidth(line) + 10);
        m.height = Math.max(1, lines.size()) * 14;
        int x = clampX(ctx, m), y = clampY(ctx, m);
        for (int i = 0; i < lines.size(); i++) {
            Ui.rrect(ctx, x, y + i * 14, m.width, 13, 3, BG);
            ctx.fillGradient(x + 1, y + i * 14 + 2, x + 3, y + i * 14 + 11, Config.grad(0f), Config.grad(1f));
            ctx.drawTextWithShadow(mc.textRenderer, lines.get(i), x + 5, y + i * 14 + 3, WHITE);
        }
    }

    private static void arrayList(DrawContext ctx, MinecraftClient mc) {
        List<String> names = new ArrayList<>();
        for (Module m : Module.values()) {
            if (m.enabled && m.category != Module.Category.HUD && m != Module.HUD_SCALE) names.add(m.title);
        }
        names.sort(Comparator.comparingInt((String s) -> mc.textRenderer.getWidth(s)).reversed());
        int y = 4, i = 0;
        for (String name : names) {
            int w = mc.textRenderer.getWidth(name) + 10;
            int x = vw(ctx.getScaledWindowWidth()) - w - 4;
            int col = Config.grad(Math.min(1f, i * 0.12f));
            Ui.rrect(ctx, x, y, w, 13, 3, BG);
            ctx.fill(x + w, y + 2, x + w + 2, y + 11, col);
            ctx.drawTextWithShadow(mc.textRenderer, name, x + 5, y + 3, col);
            y += 15;
            i++;
        }
    }

    public static void crosshair(DrawContext ctx) {
        int cx = ctx.getScaledWindowWidth() / 2, cy = ctx.getScaledWindowHeight() / 2;
        int c = Config.accent();
        ctx.fill(cx - 6, cy, cx - 2, cy + 1, c);
        ctx.fill(cx + 3, cy, cx + 7, cy + 1, c);
        ctx.fill(cx, cy - 6, cx + 1, cy - 2, c);
        ctx.fill(cx, cy + 3, cx + 1, cy + 7, c);
        ctx.fill(cx, cy, cx + 1, cy + 1, c);
    }

    private static int clampX(DrawContext ctx, Module m) {
        return Math.max(0, Math.min(m.x, vw(ctx.getScaledWindowWidth()) - m.width));
    }

    private static int clampY(DrawContext ctx, Module m) {
        return Math.max(0, Math.min(m.y, vh(ctx.getScaledWindowHeight()) - m.height));
    }

    private static void trackClicks(MinecraftClient mc) {
        long now = System.currentTimeMillis();
        long window = GLFW.glfwGetCurrentContext();
        boolean inGame = window != 0 && mc.currentScreen == null;
        boolean l = inGame && GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean r = inGame && GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        if (l && !leftDown) LEFT.add(now);
        if (r && !rightDown) RIGHT.add(now);
        leftDown = l;
        rightDown = r;
        while (!LEFT.isEmpty() && now - LEFT.peek() > 1000) LEFT.poll();
        while (!RIGHT.isEmpty() && now - RIGHT.peek() > 1000) RIGHT.poll();
    }
}
