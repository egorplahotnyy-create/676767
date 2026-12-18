package dev.visualclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

import java.util.List;
import java.util.Map;

/** Команды в чате, начинающиеся с точки. Сообщения с точкой на сервер не уходят. */
public final class Commands {
    /** Возвращает true, если сообщение можно отправлять на сервер. */
    public static boolean handle(String message) {
        if (!message.startsWith(".")) return true;
        String[] a = message.substring(1).trim().split("\\s+");
        switch (a[0].toLowerCase()) {
            case "cfg" -> cfg(a);
            case "bind" -> bind(a);
            case "bindcom" -> bindcom(message);
            case "toggle", "t" -> toggle(a);
            case "discord" -> discord(a);
            case "wl", "whitelist" -> whitelist(a);
            case "tallik" -> tallik(a);
            case "gps" -> gps(a);
            case "hud", "hudsize" -> hud(a);
            case "esp" -> esp(a);
            case "fly" -> fly(a);
            case "help", "" -> help();
            default -> say("§cНеизвестная команда. Список: .help");
        }
        return false;
    }

    /** Выполняет текст как в чате: «/команда», «.команда клиента» или обычное сообщение. */
    public static void run(MinecraftClient mc, String text) {
        if (mc.player == null) return;
        if (text.startsWith(".")) handle(text);
        else if (text.startsWith("/")) mc.player.networkHandler.sendChatCommand(text.substring(1));
        else mc.player.networkHandler.sendChatMessage(text);
    }

    private static void say(String text) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) mc.player.sendMessage(Text.literal("§b[" + Brand.tag() + "]§r " + text), false);
    }

    private static void help() {
        say(".cfg save [имя], .cfg load [имя], .cfg list - конфиги");
        say(".bind <функция> <клавиша|none> - бинд функции (например .bind Killer r)");
        say(".bindcom <клавиша> <команда> - бинд на команду (например .bindcom g /spawn)");
        say(".toggle <функция> - включить или выключить");
        say(".wl add|remove <ник>, .wl list, .wl clear - белый список Killer и Zeroox");
        say(".tallik <hp> - здоровье, при котором берётся тотем (1-19)");
        say(".gps <x> <z> - стрелка над прицелом и метры до метки, .gps clear - убрать");
        say(".hud <0.5-2.0> - размер HUD (также в меню: Visual - HUDSize)");
        say(".esp <0.5-2.5> - размер меток ESP (также в меню: Visual - ESP)");
        say(".fly <0.05-1.0> - скорость полёта gm1 (по умолчанию 0.05)");
        say(".discord <Application ID> - ID приложения для статуса");
    }

    private static void esp(String[] a) {
        if (a.length < 2) {
            say("Размер ESP: §ax" + Config.espScale + "§r. Использование: .esp <0.5-2.5>");
            return;
        }
        try {
            Config.setEspScale(Float.parseFloat(a[1].replace(',', '.')));
            Config.save();
            say("Размер ESP: §ax" + Config.espScale);
        } catch (NumberFormatException e) {
            say("§cНужно число от 0.5 до 2.5");
        }
    }

    private static void fly(String[] a) {
        if (a.length < 2) {
            say("Скорость полёта gm1: §a" + Config.gm1Speed + "§r. Использование: .fly <0.05-1.0>");
            return;
        }
        try {
            Config.setGm1Speed(Float.parseFloat(a[1].replace(',', '.')));
            Config.save();
            say("Скорость полёта gm1: §a" + Config.gm1Speed);
        } catch (NumberFormatException e) {
            say("§cНужно число от 0.05 до 1.0");
        }
    }

    private static void cfg(String[] a) {
        String sub = a.length > 1 ? a[1].toLowerCase() : "";
        String name = a.length > 2 ? a[2] : "default";
        switch (sub) {
            case "save" -> say("Конфиг сохранён: §a" + Config.saveProfile(name));
            case "load" -> say(Config.loadProfile(name) ? "Конфиг загружен: §a" + name : "§cКонфиг не найден: " + name);
            case "list" -> {
                List<String> list = Config.profiles();
                say(list.isEmpty() ? "Сохранённых конфигов нет" : "Конфиги: " + String.join(", ", list));
            }
            default -> say("Использование: .cfg save|load|list [имя]");
        }
    }

    private static void bind(String[] a) {
        if (a.length < 3) {
            say("Использование: .bind <функция> <клавиша|none>");
            return;
        }
        Module m = Module.byName(a[1]);
        int key = Binds.parse(a[2]);
        if (m == null) {
            say("§cНет такой функции: " + a[1]);
        } else if (key == -2) {
            say("§cНеизвестная клавиша: " + a[2] + " (примеры: g, f4, right.shift, none)");
        } else {
            m.key = key;
            Config.save();
            say(m.title + ": бинд " + (key < 0 ? "снят" : "§a" + Binds.name(key)));
        }
    }

    /** .bindcom <клавиша> <команда>, .bindcom list, .bindcom remove <клавиша>. */
    private static void bindcom(String message) {
        int space = message.indexOf(' ');
        String rest = space < 0 ? "" : message.substring(space + 1).trim();
        if (rest.isEmpty()) {
            say("Использование: .bindcom <клавиша> <команда>, например .bindcom g /spawn");
            say("Ещё: .bindcom list, .bindcom remove <клавиша>");
            return;
        }
        String[] t = rest.split("\\s+", 2);
        if (t[0].equalsIgnoreCase("list")) {
            Map<Integer, String> all = Config.comBinds();
            if (all.isEmpty()) say("Биндов на команды нет");
            for (Map.Entry<Integer, String> e : all.entrySet()) {
                say("[" + Binds.name(e.getKey()) + "] " + e.getValue());
            }
            return;
        }
        if (t[0].equalsIgnoreCase("remove") || t[0].equalsIgnoreCase("del")) {
            int key = t.length > 1 ? Binds.parse(t[1]) : -2;
            say(key >= 0 && Config.comBindRemove(key) ? "Бинд снят: " + Binds.name(key) : "§cТакого бинда нет");
            return;
        }
        int key = Binds.parse(t[0]);
        String command = t.length > 1 ? t[1].trim() : "";
        if (key < 0) {
            // Клавиша может стоять и в конце: .bindcom /spawn g
            int last = rest.lastIndexOf(' ');
            if (last > 0) {
                int k2 = Binds.parse(rest.substring(last + 1));
                if (k2 >= 0) {
                    key = k2;
                    command = rest.substring(0, last).trim();
                }
            }
        }
        if (key < 0 || command.isEmpty()) {
            say("§cНе понял. Пример: .bindcom g /spawn (клавиши: g, f4, right.shift)");
            return;
        }
        Config.comBindPut(key, command);
        say("Клавиша §a" + Binds.name(key) + "§r теперь выполняет: " + command);
    }

    private static void toggle(String[] a) {
        Module m = a.length > 1 ? Module.byName(a[1]) : null;
        if (m == null) {
            say("§cУкажите функцию: .toggle <функция>");
            return;
        }
        m.enabled = !m.enabled;
        Config.save();
        say(m.title + (m.enabled ? " §aON" : " §cOFF"));
    }

    private static void whitelist(String[] a) {
        String sub = a.length > 1 ? a[1].toLowerCase() : "";
        String nick = a.length > 2 ? a[2] : "";
        switch (sub) {
            case "add" -> {
                if (!nick.matches("\\w{1,16}")) say("Ник: 1-16 символов, буквы, цифры и _");
                else say(Config.whitelistAdd(nick) ? "Добавлен в белый список: §a" + nick : nick + " уже в списке");
            }
            case "remove", "del" ->
                    say(Config.whitelistRemove(nick) ? "Убран из списка: §a" + nick : "Такого ника нет в списке");
            case "clear" -> {
                Config.whitelistClear();
                say("Белый список очищен");
            }
            case "list" -> {
                List<String> list = Config.whitelist();
                say(list.isEmpty() ? "Белый список пуст" : "Белый список: " + String.join(", ", list));
            }
            default -> say("Использование: .wl add|remove <ник>, .wl list, .wl clear");
        }
    }

    private static void tallik(String[] a) {
        try {
            int hp = Integer.parseInt(a[1]);
            if (hp < 1 || hp > 19) throw new NumberFormatException();
            Config.tallikHealth = hp;
            Config.save();
            say("Tallik: тотем при здоровье §a" + hp + "§r или ниже (" + hp / 2.0 + " сердец)");
        } catch (RuntimeException e) {
            say("Tallik сейчас: " + Config.tallikHealth + " HP. Изменить: .tallik <1-19>");
        }
    }

    private static void gps(String[] a) {
        if (a.length >= 2 && a[1].equalsIgnoreCase("clear")) {
            Gps.clear();
            say("Метка убрана");
            return;
        }
        try {
            double x = Double.parseDouble(a[1]);
            double z = Double.parseDouble(a[2]);
            Gps.set(x, z);
            Module.GPS.enabled = true;
            MinecraftClient mc = MinecraftClient.getInstance();
            String dist = mc.player == null ? "" : ", до неё " + Gps.distance(mc.player) + " м";
            say("Метка поставлена: X " + (int) x + ", Z " + (int) z + dist + ". Бегите по стрелке над прицелом");
        } catch (RuntimeException e) {
            say("Использование: .gps <x> <z> или .gps clear");
        }
    }

    private static void hud(String[] a) {
        try {
            float v = Float.parseFloat(a[1].replace(',', '.'));
            Config.setHudScale(v);
            Config.save();
            say("Размер HUD: §ax" + Config.hudScale);
        } catch (RuntimeException e) {
            say("Размер HUD сейчас x" + Config.hudScale + ". Изменить: .hud <0.5-2.0>");
        }
    }

    private static void discord(String[] a) {
        if (a.length < 2 || !a[1].matches("\\d{15,25}")) {
            say("Укажите Application ID (только цифры): .discord <id>");
            return;
        }
        Config.discordId = a[1];
        Config.save();
        say("ID сохранён. Включите функцию Discord в меню или командой .toggle Discord");
    }
}
