package dev.visualclient;

import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Кнопки DropAll и ItemScroller на экранах инвентаря и контейнеров. */
public final class ScreenButtons {
    private static long armedUntil;

    public static void onInit(MinecraftClient client, Screen screen, int width, int height) {
        if (!(screen instanceof HandledScreen<?> hs) || screen instanceof CreativeInventoryScreen) return;
        int x = width / 2 + 92, y = height / 2 - 80;

        if (screen instanceof InventoryScreen) {
            if (!Module.DROP_ALL.enabled) return;
            Screens.getButtons(screen).add(ButtonWidget.builder(Text.literal("Выкинуть всё"), b -> {
                long now = System.currentTimeMillis();
                if (now < armedUntil) {
                    armedUntil = 0;
                    b.setMessage(Text.literal("Выкинуть всё"));
                    ItemMover.dropAll(hs);
                } else {
                    armedUntil = now + 3000;
                    b.setMessage(Text.literal("Ещё раз!"));
                }
            }).dimensions(x, y, 82, 18).build());
        } else if (Module.ITEM_SCROLLER.enabled && ItemMover.isContainer(hs)) {
            Screens.getButtons(screen).add(ButtonWidget.builder(Text.literal("Положить всё"),
                    b -> ItemMover.moveToContainer(hs)).dimensions(x, y, 82, 18).build());
            Screens.getButtons(screen).add(ButtonWidget.builder(Text.literal("Забрать всё"),
                    b -> ItemMover.takeAll(hs)).dimensions(x, y + 20, 82, 18).build());
        }
    }
}
