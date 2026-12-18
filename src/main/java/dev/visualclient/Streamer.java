package dev.visualclient;

import net.minecraft.client.MinecraftClient;

/** Режим стримера: заголовок окна без адреса сервера. Скорборд скрывается в VisualClient. */
public final class Streamer {
    private static boolean applied;
    private static int ticks;

    public static void tick(MinecraftClient mc) {
        if (Module.STREAMER.enabled) {
            // Игра сама переписывает заголовок при входе на сервер, поэтому ставим его регулярно.
            if (!applied || ++ticks % 20 == 0) mc.getWindow().setTitle(Brand.name());
            applied = true;
        } else if (applied) {
            mc.getWindow().setTitle("Minecraft 1.21.11");
            applied = false;
        }
    }
}
