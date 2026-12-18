package dev.visualclient;

import dev.visualclient.gui.ClickGuiScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class VisualClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("visualclient");
    private static KeyBinding guiKey;

    @Override
    public void onInitializeClient() {
        Config.load();

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("visualclient", "main"));
        guiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.visualclient.gui", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));

        HudElementRegistry.addLast(Identifier.of("visualclient", "hud"), Hud::render);
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (context, tickCounter) -> {
            if (Module.CROSSHAIR.enabled && MinecraftClient.getInstance().options.getPerspective().isFirstPerson()) {
                Hud.crosshair(context);
            } else {
                vanilla.render(context, tickCounter);
            }
        });

        // Режим стримера прячет скорборд: на серверах IP чаще всего написан именно там.
        // Константа берётся через рефлексию, чтобы сборка не зависела от её наличия в этой версии API.
        try {
            Identifier scoreboard = (Identifier) VanillaHudElements.class.getField("SCOREBOARD").get(null);
            HudElementRegistry.replaceElement(scoreboard, vanilla -> (context, tickCounter) -> {
                if (!Module.STREAMER.enabled) vanilla.render(context, tickCounter);
            });
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.warn("Не удалось подключить скрытие скорборда", e);
        }

        ScreenEvents.AFTER_INIT.register(ScreenButtons::onInit);
        ClientSendMessageEvents.ALLOW_CHAT.register(Commands::handle);
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        Runtime.getRuntime().addShutdownHook(new Thread(Config::save));
    }

    private void tick(MinecraftClient client) {
        while (guiKey.wasPressed()) {
            if (client.currentScreen == null) client.setScreen(new ClickGuiScreen());
        }
        Welcome.tick(client);
        FastMode.tick(client);
        Streamer.tick(client);
        ItemMover.tick(client);
        DiscordRpc.tick(client);
        ElytraHelp.tick(client);
        if (client.player == null) return;

        Binds.tick(client);
        ClickPearl.tick(client);
        Tallik.tick(client);
        Gps.tick(client);
        Killer.tick(client);
        Crit.tick(client);
        JudeLow.tick(client);
        Gm1.tick(client);
        NoDelay.tick(client);

        // Во время связки «прыжок + крит» спринт включать нельзя: в спринте крита нет.
        if (Module.TOGGLE_SPRINT.enabled && client.currentScreen == null && !Crit.busy) {
            client.options.sprintKey.setPressed(true);
        }

        // Fullbright: клиентское ночное зрение. Настоящий эффект от зелья не трогаем.
        StatusEffectInstance current = client.player.getStatusEffect(StatusEffects.NIGHT_VISION);
        if (Module.FULLBRIGHT.enabled) {
            if (current == null) {
                client.player.addStatusEffect(new StatusEffectInstance(
                        StatusEffects.NIGHT_VISION, StatusEffectInstance.INFINITE, 0, false, false, false));
            }
        } else if (current != null && current.isInfinite() && !current.shouldShowIcon()) {
            client.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
        }
    }
}
