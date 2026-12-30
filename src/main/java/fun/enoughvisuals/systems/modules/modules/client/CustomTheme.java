package fun.enoughvisuals.systems.modules.modules.client;

import fun.enoughvisuals.systems.modules.Module;
import fun.enoughvisuals.systems.modules.api.Category;
import fun.enoughvisuals.systems.modules.api.ModuleManager;
import fun.enoughvisuals.systems.modules.api.Register;
import fun.enoughvisuals.systems.modules.settings.BooleanSetting;
import fun.enoughvisuals.systems.modules.settings.ColorSetting;
import fun.enoughvisuals.systems.modules.settings.SliderSetting;
import fun.enoughvisuals.ui.clickgui.MenuScreen;
import fun.enoughvisuals.utils.render.blur.GlassUtil;

@Register(name = "Theme", id = "custom_theme", description = "Меняет оформление ClickGUI и подсветки предметов", category = Category.CLIENT)
public class CustomTheme extends Module {
    private static final int LEGACY_PURPLE_ACCENT = 0xFF927BE0;
    private static final int PREVIOUS_DEFAULT_ACCENT = 0xFF6F73E1;
    private static final float DEFAULT_HUD_BLUR = 1.5f;
    private static final float DEFAULT_CLICK_GUI_BLUR = 1.5f;
    private static final float DEFAULT_HUD_OPACITY = 0.90f;
    private static final float DEFAULT_CLICK_GUI_OPACITY = 1.0f;

    public final BooleanSetting menu = add(new BooleanSetting(
            "Меню",
            "menu",
            "Менять цвет ClickGUI",
            true
    ));

    public final BooleanSetting item = add(new BooleanSetting(
            "Предметы",
            "item",
            "Менять цвет подсветки предметов",
            false
    ));

    public final ColorSetting accent = add(new ColorSetting(
            "Акцент",
            "accent",
            "Акцентный цвет ClickGUI и модулей",
            MenuScreen.DEFAULT_ACCENT,
            false
    ));

    public final SliderSetting clickGuiRadius = add(new SliderSetting(
            "Закругление ClickGUI", "click_gui_radius", 14.0, 3.0, 28.0, 0.5));

    public final SliderSetting glassIridescence = add(new SliderSetting(
            "Перламутровые блики", "glass_iridescence",
            "Интенсивность мягких голубых, лиловых и серебристых отражений", 78, 0, 100, 1, "%"
    ));

    public final SliderSetting liquidMetal = add(new SliderSetting(
            "Liquid Metal", "liquid_metal",
            "Сила металлической кромки и отражений", 72, 0, 100, 1, "%"
    ));

    public final SliderSetting glassTransparency = add(new SliderSetting(
            "Прозрачность стекла", "glass_transparency",
            "Насколько хорошо виден фон сквозь панели Liquid Glass", 82, 55, 96, 1, "%"
    ));

    public final SliderSetting glassDepth = add(new SliderSetting(
            "Глубина материала", "glass_depth",
            "Контраст внутреннего слоя и внешнего стеклянного контура", 58, 0, 100, 1, "%"
    ));

    public final ColorSetting itemColor = add(new ColorSetting(
            "Цвет предметов",
            "item_color",
            "Цвет подсветки предметов",
            MenuScreen.DEFAULT_ACCENT,
            false
    ));

    public final BooleanSetting disableBlur = add(new BooleanSetting(
            "Отключить блюр",
            "disable_blur",
            "Полностью отключает blur-проходы и выгружает framebuffer блюра для слабых устройств",
            false
    ));

    public final BooleanSetting glassScreens = add(new BooleanSetting(
            "Стеклянные игровые меню", "glass_screens",
            "Оформляет меню паузы, настройки, выбор мира и списки серверов в графитовом стекле", true
    ));

    public final BooleanSetting screenAnimations = add(new BooleanSetting(
            "Анимации игровых меню", "screen_animations",
            "Плавное появление экранов, кнопок и ползунков", true
    ));

    public final SliderSetting screenAnimationSpeed = add(new SliderSetting(
            "Скорость анимаций меню", "screen_animation_speed",
            "Скорость плавных переходов в игровых меню", 100, 50, 180, 10, "%"
    ));

    public final BooleanSetting containerSlotFrames = add(new BooleanSetting(
            "Стеклянные рамки слотов", "container_slot_frames",
            "Добавляет тонкие серебристые рамки слотам сундуков, инвентаря и верстака", true
    ));

    public final SliderSetting containerOpacity = add(new SliderSetting(
            "Прозрачность рамок слотов", "container_opacity",
            "Интенсивность графитовых рамок контейнеров", 90, 45, 100, 5, "%"
    ));

    public final BooleanSetting containerGlassBackground = add(new BooleanSetting(
            "Стеклянный фон контейнеров", "container_glass_background",
            "Заменяет ванильную текстуру сундуков, инвентаря и верстака графитовой стеклянной панелью", true
    ));

    public final BooleanSetting glassTooltips = add(new BooleanSetting(
            "Стеклянные подсказки", "glass_tooltips",
            "Оформляет фон подсказок предметов и виджетов в серебристом Liquid Glass", true
    ));

    public final SliderSetting tooltipOpacity = add(new SliderSetting(
            "Прозрачность подсказок", "tooltip_opacity",
            "Прозрачность стеклянных карточек подсказок", 94, 55, 100, 1, "%"
    ));

    public CustomTheme() {
        menu.visibleWhen(() -> false);
        enableSilent();
    }

    @Override
    protected void onEnable() {
        MenuScreen.syncTheme();
    }

    @Override
    protected void onDisable() {
        MenuScreen.syncTheme();
    }

    @Override
    public void onTick() {
        if (!isEnabled()) enableSilent();
        if (!menu.get()) menu.set(true);
        if (accent.get() == LEGACY_PURPLE_ACCENT || accent.get() == PREVIOUS_DEFAULT_ACCENT
                || accent.get() == 0xFF7F94DD) {
            accent.set(MenuScreen.DEFAULT_ACCENT);
        }
        MenuScreen.syncTheme();
        if (disableBlur.get()) {
            GlassUtil.cleanup();
        }
    }

    public static int hudAccent() {
        CustomTheme theme = activeTheme();
        if (theme != null) return theme.guiAccentColor();
        return MenuScreen.DEFAULT_ACCENT;
    }

    public static int hudAccentLight() {
        return lighten(hudAccent(), 0.35f);
    }

    public static int hudPanelTint() {
        return 0x121214;
    }

    public static float hudPanelTintAlpha() {
        if (blurDisabled()) {
            return 1.0f;
        }
        return 0.74f * hudOpacity();
    }

    public static float hudBlurAlpha() {
        return 1.0f;
    }

    public static float hudBlurLevel() {
        return DEFAULT_HUD_BLUR;
    }

    public static float clickGuiBlurLevel() {
        return DEFAULT_CLICK_GUI_BLUR;
    }

    public static float hudOpacity() {
        return blurDisabled() ? 1.0f : DEFAULT_HUD_OPACITY;
    }

    public static float clickGuiOpacity() {
        return blurDisabled() ? 1.0f : DEFAULT_CLICK_GUI_OPACITY;
    }

    public static boolean blurDisabled() {
        CustomTheme theme = activeTheme();
        return theme != null && theme.disableBlur.get();
    }

    public static boolean hudBlurEnabled() {
        CustomTheme theme = activeTheme();
        return theme != null && !theme.disableBlur.get() && DEFAULT_HUD_BLUR > 0.01f;
    }

    public static boolean clickGuiBlurEnabled() {
        CustomTheme theme = activeTheme();
        return theme != null && !theme.disableBlur.get() && DEFAULT_CLICK_GUI_BLUR > 0.01f;
    }

    public static boolean glassScreensEnabled() {
        CustomTheme theme = activeTheme();
        return theme == null || theme.glassScreens.get();
    }

    public static boolean screenAnimationsEnabled() {
        CustomTheme theme = activeTheme();
        return theme == null || theme.screenAnimations.get();
    }

    public static float screenAnimationSpeed() {
        CustomTheme theme = activeTheme();
        return theme == null ? 1f : Math.max(0.5f, Math.min(1.8f,
                theme.screenAnimationSpeed.get().floatValue() / 100f));
    }

    public static boolean containerSlotFramesEnabled() {
        CustomTheme theme = activeTheme();
        return theme == null || theme.containerSlotFrames.get();
    }

    public static boolean containerGlassBackgroundEnabled() {
        CustomTheme theme = activeTheme();
        return theme == null || theme.containerGlassBackground.get();
    }

    public static boolean glassTooltipsEnabled() {
        CustomTheme theme = activeTheme();
        return theme == null || theme.glassTooltips.get();
    }

    public static float tooltipOpacity() {
        CustomTheme theme = activeTheme();
        return theme == null ? 0.94f : Math.max(0.55f, Math.min(1f,
                theme.tooltipOpacity.get().floatValue() / 100f));
    }

    public static float containerOpacity() {
        CustomTheme theme = activeTheme();
        return theme == null ? 0.90f : Math.max(0.45f, Math.min(1f,
                theme.containerOpacity.get().floatValue() / 100f));
    }

    public static int hudSliderBg() {
        return darken(hudAccent(), 0.60f);
    }

    public static int hudToggleOff() {
        return darken(hudAccent(), 0.68f);
    }

    public static int itemPanelTint() {
        CustomTheme theme = activeTheme();
        return theme != null && theme.item.get()
                ? theme.itemAccentColor()
                : 0x000000;
    }

    public static float itemPanelTintAlpha() {
        return 0.60f;
    }

    public int guiAccentColor() {
        return 0xFF000000 | (accent.get() & 0x00FFFFFF);
    }

    public static int guiAccent() {
        CustomTheme theme = activeTheme();
        return theme == null ? MenuScreen.DEFAULT_ACCENT : theme.guiAccentColor();
    }


    public static float glassIridescence() {
        CustomTheme theme = activeTheme();
        return theme == null ? 0.78f : Math.max(0f, Math.min(1f, theme.glassIridescence.get().floatValue() / 100f));
    }

    public static float liquidMetal() {
        CustomTheme theme = activeTheme();
        return theme == null ? 0.72f : Math.max(0f, Math.min(1f, theme.liquidMetal.get().floatValue() / 100f));
    }

    public static float glassTransparency() {
        CustomTheme theme = activeTheme();
        return theme == null ? 0.82f : Math.max(0.55f, Math.min(0.96f, theme.glassTransparency.get().floatValue() / 100f));
    }

    public static float glassDepth() {
        CustomTheme theme = activeTheme();
        return theme == null ? 0.58f : Math.max(0f, Math.min(1f, theme.glassDepth.get().floatValue() / 100f));
    }

    public static float clickGuiRadius() {
        CustomTheme theme = activeTheme();
        return theme == null ? 10f : theme.clickGuiRadius.get().floatValue();
    }

    public int itemAccentColor() {
        return 0xFF000000 | (itemColor.get() & 0x00FFFFFF);
    }

    private static CustomTheme activeTheme() {
        CustomTheme theme = ModuleManager.getInstance().get(CustomTheme.class);
        return theme;
    }

    @Override
    public void toggle() {
        if (!isEnabled()) enableSilent();
    }

    @Override
    public void disable() {
    }

    @Override
    public void disableSilent() {
    }

    @Override
    public void setEnabled(boolean enabled) {
        if (!isEnabled()) enableSilent();
    }

    @Override
    public void setEnabledSilent(boolean enabled) {
        if (!isEnabled()) enableSilent();
    }

    private static int lighten(int color, float amount) {
        amount = Math.max(0f, Math.min(1f, amount));
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        r += Math.round((255 - r) * amount);
        g += Math.round((255 - g) * amount);
        b += Math.round((255 - b) * amount);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static int darken(int color, float amount) {
        amount = Math.max(0f, Math.min(1f, amount));
        int r = Math.round(((color >> 16) & 0xFF) * (1f - amount));
        int g = Math.round(((color >> 8) & 0xFF) * (1f - amount));
        int b = Math.round((color & 0xFF) * (1f - amount));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }
}
