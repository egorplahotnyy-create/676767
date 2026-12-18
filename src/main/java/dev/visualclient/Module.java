package dev.visualclient;

import org.lwjgl.glfw.GLFW;

/** Одна функция клиента. x/y нужны только элементам HUD. */
public enum Module {
    WATERMARK("Watermark", "Название клиента на экране", Category.HUD, true, 4, 4),
    FPS("FPS", "Счётчик кадров", Category.HUD, true, 4, 18),
    PING("Ping", "Задержка до сервера", Category.HUD, true, 4, 32),
    COORDS("Coords", "Ваши координаты", Category.HUD, true, 4, 46),
    DIRECTION("Direction", "Куда вы смотрите", Category.HUD, true, 4, 60),
    CLOCK("Clock", "Реальное время", Category.HUD, false, 4, 74),
    CPS("CPS", "Клики в секунду (ЛКМ | ПКМ)", Category.HUD, false, 4, 88),
    KEYSTROKES("Keystrokes", "Нажатые клавиши движения", Category.HUD, true, 4, 106),
    GPS("GPS", "Стрелка над прицелом и метры до метки (.gps x z)", Category.HUD, true, 4, 200),
    ARMOR("Armor", "Броня и предмет в руке", Category.HUD, true, 4, 180),
    TARGET_HUD("TargetHUD", "Карточка цели под прицелом, 3 стиля. ПКМ: сменить стиль", Category.HUD, true, 240, 120),
    POTIONS("Potions", "Активные эффекты", Category.HUD, true, 100, 4),
    KEY_BINDS("KeyBinds", "Окно со всеми биндами и их состоянием (ON/OFF)", Category.HUD, true, 74, 106),
    ARRAY_LIST("ArrayList", "Список включённых функций справа", Category.HUD, true, -1, -1),

    ESP("ESP", "Ник, донат (префикс) и броня над игроками. Размер: ПКМ +, СКМ -, колесо над карточкой", Category.VISUAL, false),
    ZOOM("Zoom", "Плавное приближение. Бинд: держать", Category.VISUAL, true),
    FULLBRIGHT("Fullbright", "Максимальная яркость", Category.VISUAL, false),
    CROSSHAIR("Crosshair", "Свой цветной прицел", Category.VISUAL, false),
    TRAJECTORY("Trajectory", "Траектория стрел, жемчуга, зелий и др. ПКМ: режим", Category.VISUAL, true),
    SWING_ANIM("SwingAnim", "Рука меньше, 3D-вращение при ударе. ПКМ: режим, СКМ: размер", Category.VISUAL, false),
    WINTER("Winter", "Снегопад и холодный оттенок", Category.VISUAL, true),
    NO_HURT_CAM("NoShake", "Нет тряски камеры при уроне", Category.VISUAL, false),
    NO_FIRE("NoFire", "Убирает огонь с экрана", Category.VISUAL, false),
    NO_WATER("NoWater", "Убирает синюю пелену под водой", Category.VISUAL, false),
    HUD_SCALE("HUDSize", "Размер HUD: кнопки - и + на карточке или колесо мыши", Category.VISUAL, true),

    KILLER("Killer", "Наводит на других игроков, кроме белого списка (.wl)", Category.COMBAT, false),
    ZEROOX("Zeroox", "Игроки рядом (кроме .wl): прыжок + крит-удар, даже если стоите", Category.COMBAT, false),
    CRITI("Criti", "Игроки и враждебные мобы рядом: прыжок + крит-удар", Category.COMBAT, false),
    ELYTRA_HELP("ElytraHelp", "На элитрах: летит к игроку, кружит рядом и бьёт", Category.COMBAT, false),
    CLICK_PEARL("ClickPearl", "Бинд: бросок жемчуга и возврат слота", Category.COMBAT, true),
    TALLIK("Tallik", "Тотем в левую руку. ПКМ: порог HP, СКМ: режим (HP/Always/Smart)", Category.COMBAT, false),
    JUDELOW("Judelow", "Копает блок под врагом и ставит кристалл на обсидиан/бедрок, когда враг прыгает", Category.COMBAT, false),
    NO_SLOW("Noslow", "Еда, щит и лук не замедляют ходьбу (щит и еда работают как обычно)", Category.COMBAT, false),
    NO_WEB("Noweb", "Паутина не замедляет", Category.COMBAT, false),
    NO_DELAY("Nodelay", "Убирает задержки: прыжок, установка блоков, использование предмета, ломание блоков", Category.COMBAT, false),

    GM1("gm1", "Визуальная креатив-админка: полёт (двойной прыжок), панель скорости. ПКМ: скорость", Category.MISC, false),
    FAST_MODE("FastMode", "Меньше частиц, теней и дальность сущностей", Category.MISC, false),
    TOGGLE_SPRINT("ToggleSprint", "Постоянный спринт", Category.MISC, false),
    DISCORD("Discord", "Статус в Discord. ID: .discord <id>", Category.MISC, false),
    DROP_ALL("DropAll", "Кнопка в инвентаре: выкинуть все предметы", Category.MISC, true),
    ITEM_SCROLLER("ItemScroller", "Кнопки: переложить всё в контейнер и обратно", Category.MISC, true),
    WELCOME("Welcome", "Анимация приветствия при запуске игры", Category.MISC, true),
    STREAMER("Streamer", "Прячет IP: скорборд и заголовок окна", Category.MISC, false);

    public enum Category {
        HUD("HUD"), VISUAL("Visual"), COMBAT("Combat"), MISC("Misc");
        public final String label;
        Category(String label) { this.label = label; }
    }

    /** TOGGLE: бинд переключает. HOLD: действует, пока держат. ACTION: одно действие по нажатию. */
    public enum Mode { TOGGLE, HOLD, ACTION }

    public final String title;
    public final String description;
    public final Category category;
    public boolean enabled;
    public int x, y;
    public int key = -1;
    public Mode mode = Mode.TOGGLE;
    public boolean wasDown;
    /** Размер элемента с последней отрисовки (для редактора HUD). */
    public int width = 40, height = 12;

    static {
        ZOOM.mode = Mode.HOLD;
        ZOOM.key = GLFW.GLFW_KEY_C;
        CLICK_PEARL.mode = Mode.ACTION;
        CLICK_PEARL.key = GLFW.GLFW_KEY_G;
        ITEM_SCROLLER.mode = Mode.ACTION;
    }

    Module(String title, String description, Category category, boolean enabled) {
        this(title, description, category, enabled, 0, 0);
    }

    Module(String title, String description, Category category, boolean enabled, int x, int y) {
        this.title = title;
        this.description = description;
        this.category = category;
        this.enabled = enabled;
        this.x = x;
        this.y = y;
    }

    public boolean movable() {
        return category == Category.HUD && this != ARRAY_LIST && this != GPS;
    }

    public static Module byName(String name) {
        for (Module m : values()) {
            if (m.title.equalsIgnoreCase(name) || m.name().equalsIgnoreCase(name)) return m;
        }
        return null;
    }
}
