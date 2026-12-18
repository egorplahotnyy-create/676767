package dev.visualclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;

/** Бросает эндер-жемчуг из хотбара и возвращает прежний слот. */
public final class ClickPearl {
    private static int restoreSlot = -1;

    public static void trigger(MinecraftClient mc) {
        if (mc.player == null || mc.interactionManager == null || restoreSlot != -1) return;
        PlayerInventory inv = mc.player.getInventory();
        int pearl = -1;
        for (int i = 0; i < 9; i++) {
            if (inv.getStack(i).isOf(Items.ENDER_PEARL)) {
                pearl = i;
                break;
            }
        }
        if (pearl < 0) {
            mc.player.sendMessage(Text.literal("§cЭндер-жемчуг в хотбаре не найден"), true);
            return;
        }
        int previous = inv.getSelectedSlot();
        if (pearl != previous) {
            inv.setSelectedSlot(pearl);
            restoreSlot = previous;
        }
        mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
        mc.player.swingHand(Hand.MAIN_HAND);
    }

    /** Следующий тик: возвращаем прежний слот. */
    public static void tick(MinecraftClient mc) {
        if (restoreSlot == -1) return;
        if (mc.player != null) mc.player.getInventory().setSelectedSlot(restoreSlot);
        restoreSlot = -1;
    }
}
