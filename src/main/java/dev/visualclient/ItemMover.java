package dev.visualclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;

import java.util.ArrayDeque;

/** Перекладывание и выбрасывание предметов пачками. Клики идут по очереди, чтобы не спамить сервер. */
public final class ItemMover {
    private record Click(int syncId, int slot, int button, SlotActionType type) { }

    private static final ArrayDeque<Click> QUEUE = new ArrayDeque<>();
    private static final int PER_TICK = 5;

    public static void tick(MinecraftClient mc) {
        if (QUEUE.isEmpty()) return;
        if (mc.player == null || mc.interactionManager == null) {
            QUEUE.clear();
            return;
        }
        for (int i = 0; i < PER_TICK && !QUEUE.isEmpty(); i++) {
            Click c = QUEUE.poll();
            if (mc.player.currentScreenHandler.syncId != c.syncId()) {
                QUEUE.clear();
                return;
            }
            mc.interactionManager.clickSlot(c.syncId(), c.slot(), c.button(), c.type(), mc.player);
        }
    }

    public static boolean isContainer(HandledScreen<?> screen) {
        return !(screen.getScreenHandler() instanceof PlayerScreenHandler);
    }

    /** Из инвентаря игрока в открытый контейнер (шифт-клик по каждому слоту). */
    public static void moveToContainer(HandledScreen<?> screen) {
        quickMove(screen, true);
    }

    /** Из контейнера в инвентарь игрока. */
    public static void takeAll(HandledScreen<?> screen) {
        quickMove(screen, false);
    }

    private static void quickMove(HandledScreen<?> screen, boolean fromPlayer) {
        ScreenHandler handler = screen.getScreenHandler();
        for (Slot slot : handler.slots) {
            boolean playerSlot = slot.inventory instanceof PlayerInventory;
            if (playerSlot == fromPlayer && slot.hasStack()) {
                QUEUE.add(new Click(handler.syncId, slot.id, 0, SlotActionType.QUICK_MOVE));
            }
        }
    }

    /** Выбрасывает всё из основного инвентаря, хотбара и второй руки. Броня остаётся на месте. */
    public static void dropAll(HandledScreen<?> screen) {
        ScreenHandler handler = screen.getScreenHandler();
        for (Slot slot : handler.slots) {
            if (slot.id >= 9 && slot.id <= 45 && slot.hasStack()) {
                QUEUE.add(new Click(handler.syncId, slot.id, 1, SlotActionType.THROW));
            }
        }
    }
}
