package dev.visualclient;

import com.google.gson.JsonObject;
import net.minecraft.client.MinecraftClient;

import java.io.*;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.Channels;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/**
 * Статус в Discord через локальный IPC (без сторонних библиотек).
 * Нужен Application ID из discord.com/developers. IP сервера в статус не попадает.
 */
public final class DiscordRpc {
    private static final long START = System.currentTimeMillis() / 1000L;
    private static volatile boolean running;
    private static volatile String state = "In menu";
    private static Thread thread;
    private static int ticks;
    private static boolean warnedNoId;

    public static void tick(MinecraftClient mc) {
        if (Module.DISCORD.enabled && Config.discordId.isBlank()) {
            // Название и иконку Discord берёт из приложения с этим ID, поэтому без ID статус не показать.
            if (!warnedNoId && mc.player != null) {
                warnedNoId = true;
                mc.player.sendMessage(net.minecraft.text.Text.literal("§b[" + Brand.tag() + "]§r Discord: создайте приложение с именем \""
                        + Brand.name() + "\" на discord.com/developers и выполните .discord <Application ID>"), false);
            }
        } else if (!Module.DISCORD.enabled) {
            warnedNoId = false;
        }
        boolean want = Module.DISCORD.enabled && !Config.discordId.isBlank();
        if (want && !running) start();
        else if (!want && running) stop();
        if (running && ++ticks % 40 == 0) {
            state = mc.world == null ? "In menu"
                    : mc.getCurrentServerEntry() != null ? "Playing multiplayer" : "Playing singleplayer";
        }
    }

    private static void start() {
        running = true;
        String id = Config.discordId;
        thread = new Thread(() -> loop(id), "visualclient-discord");
        thread.setDaemon(true);
        thread.start();
    }

    private static void stop() {
        running = false;
        if (thread != null) thread.interrupt();
        thread = null;
    }

    private static void loop(String clientId) {
        while (running) {
            try (Connection c = connect()) {
                JsonObject hello = new JsonObject();
                hello.addProperty("v", 1);
                hello.addProperty("client_id", clientId);
                c.send(0, hello.toString());
                c.read();
                while (running) {
                    c.send(1, activity().toString());
                    c.read();
                    Thread.sleep(15_000);
                }
            } catch (InterruptedException e) {
                return;
            } catch (IOException e) {
                try {
                    Thread.sleep(10_000);
                } catch (InterruptedException ie) {
                    return;
                }
            }
        }
    }

    private static JsonObject activity() {
        JsonObject timestamps = new JsonObject();
        timestamps.addProperty("start", START);
        JsonObject assets = new JsonObject();
        assets.addProperty("large_image", "logo");
        assets.addProperty("large_text", Brand.name());
        JsonObject activity = new JsonObject();
        // name и status_display_type: Discord показывает «Jude Visuals» вместо названия игры, где поддерживается.
        activity.addProperty("name", Brand.name());
        activity.addProperty("status_display_type", 0);
        activity.addProperty("details", Brand.name());
        activity.addProperty("state", state);
        activity.add("assets", assets);
        activity.add("timestamps", timestamps);
        JsonObject args = new JsonObject();
        args.addProperty("pid", ProcessHandle.current().pid());
        args.add("activity", activity);
        JsonObject frame = new JsonObject();
        frame.addProperty("cmd", "SET_ACTIVITY");
        frame.add("args", args);
        frame.addProperty("nonce", UUID.randomUUID().toString());
        return frame;
    }

    private static Connection connect() throws IOException {
        boolean windows = System.getProperty("os.name", "").toLowerCase().contains("win");
        for (int i = 0; i < 10; i++) {
            try {
                if (windows) {
                    RandomAccessFile pipe = new RandomAccessFile("\\\\.\\pipe\\discord-ipc-" + i, "rw");
                    return new Connection(new InputStream() {
                        @Override
                        public int read() throws IOException {
                            byte[] one = new byte[1];
                            return pipe.read(one, 0, 1) < 0 ? -1 : one[0] & 255;
                        }

                        @Override
                        public int read(byte[] b, int off, int len) throws IOException {
                            return pipe.read(b, off, len);
                        }
                    }, new OutputStream() {
                        @Override
                        public void write(int b) throws IOException {
                            pipe.write(b);
                        }

                        @Override
                        public void write(byte[] b, int off, int len) throws IOException {
                            pipe.write(b, off, len);
                        }
                    }, pipe);
                }
                for (String dir : new String[]{System.getenv("XDG_RUNTIME_DIR"), System.getenv("TMPDIR"),
                        System.getenv("TMP"), System.getenv("TEMP"), "/tmp"}) {
                    if (dir == null) continue;
                    for (String sub : new String[]{"", "/app/com.discordapp.Discord", "/snap.discord"}) {
                        Path path = Path.of(dir + sub, "discord-ipc-" + i);
                        if (!Files.exists(path)) continue;
                        SocketChannel ch = SocketChannel.open(StandardProtocolFamily.UNIX);
                        ch.connect(UnixDomainSocketAddress.of(path));
                        return new Connection(Channels.newInputStream(ch), Channels.newOutputStream(ch), ch);
                    }
                }
            } catch (IOException ignored) {
            }
        }
        throw new IOException("Discord не запущен");
    }

    private record Connection(InputStream in, OutputStream out, Closeable handle) implements AutoCloseable {
        void send(int op, String json) throws IOException {
            byte[] data = json.getBytes(StandardCharsets.UTF_8);
            ByteBuffer buf = ByteBuffer.allocate(8 + data.length).order(ByteOrder.LITTLE_ENDIAN);
            buf.putInt(op).putInt(data.length).put(data);
            out.write(buf.array());
            out.flush();
        }

        void read() throws IOException {
            byte[] header = in.readNBytes(8);
            if (header.length < 8) throw new IOException("Соединение закрыто");
            int len = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN).getInt(4);
            if (len < 0 || len > 1 << 20 || in.readNBytes(len).length < len) throw new IOException("Плохой ответ");
        }

        @Override
        public void close() {
            try {
                handle.close();
            } catch (IOException ignored) {
            }
        }
    }
}
