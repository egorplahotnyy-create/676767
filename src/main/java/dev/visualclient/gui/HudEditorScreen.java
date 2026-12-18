package dev.visualclient.gui;

import dev.visualclient.Config;
import dev.visualclient.Hud;
import dev.visualclient.Module;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Перетаскивание элементов HUD мышью. Колесо мыши меняет размер HUD. */
public class HudEditorScreen extends Screen {
    private final Screen parent;
    private Module dragged;
    private int offsetX, offsetY;

    public HudEditorScreen(Screen parent) {
        super(Text.literal("HUD Editor"));
        this.parent = parent;
    }

    /** Без размытия, чтобы HUD под редактором было видно. */
    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
    }

    private int vw() { return Hud.vw(width); }
    private int vh() { return Hud.vh(height); }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.drawCenteredTextWithShadow(textRenderer, "Тащите элементы мышью. Колесо: размер HUD (x"
                + String.format("%.1f", Config.hudScale) + "), Shift+колесо: размер ESP (x"
                + String.format("%.1f", Config.espScale) + "). Esc: назад", width / 2, height / 2 + 20, 0xFFFFFFFF);
        float s = Config.hudScale;
        var matrices = ctx.getMatrices();
        matrices.pushMatrix();
        matrices.scale(s, s);
        for (Module m : Module.values()) {
            if (!m.movable() || !m.enabled) continue;
            int x = x(m), y = y(m);
            ctx.fill(x, y, x + m.width, y + 1, Config.accent());
            ctx.fill(x, y + m.height - 1, x + m.width, y + m.height, Config.accent());
            ctx.fill(x, y, x + 1, y + m.height, Config.accent());
            ctx.fill(x + m.width - 1, y, x + m.width, y + m.height, Config.accent());
        }
        matrices.popMatrix();
    }

    private int x(Module m) {
        return Math.max(0, Math.min(m.x, vw() - m.width));
    }

    private int y(Module m) {
        return Math.max(0, Math.min(m.y, vh() - m.height));
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x() / Config.hudScale, my = click.y() / Config.hudScale;
        for (Module m : Module.values()) {
            if (!m.movable() || !m.enabled) continue;
            if (mx >= x(m) && mx < x(m) + m.width && my >= y(m) && my < y(m) + m.height) {
                dragged = m;
                offsetX = (int) mx - x(m);
                offsetY = (int) my - y(m);
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (dragged == null) return super.mouseDragged(click, dx, dy);
        double mx = click.x() / Config.hudScale, my = click.y() / Config.hudScale;
        dragged.x = Math.max(0, Math.min((int) mx - offsetX, vw() - dragged.width));
        dragged.y = Math.max(0, Math.min((int) my - offsetY, vh() - dragged.height));
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragged = null;
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (vertical != 0 && hasShiftDown()) {
            Config.setEspScale(Config.espScale + (vertical > 0 ? 0.1f : -0.1f));
            return true;
        }
        if (vertical != 0) {
            Config.setHudScale(Config.hudScale + (vertical > 0 ? 0.1f : -0.1f));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }

    @Override
    public void removed() {
        Config.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
