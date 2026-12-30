package fun.enoughvisuals.systems.modules.modules.visual;

import fun.enoughvisuals.systems.modules.Module;
import fun.enoughvisuals.systems.modules.api.Category;
import fun.enoughvisuals.systems.modules.api.Register;
import fun.enoughvisuals.systems.modules.settings.BooleanSetting;
import fun.enoughvisuals.systems.modules.settings.ColorSetting;
import fun.enoughvisuals.systems.modules.settings.ModeSetting;
import fun.enoughvisuals.systems.modules.settings.SliderSetting;
import fun.enoughvisuals.utils.render.ShaderHandsRenderer;

@Register(name = "Shader Hands", id = "shader_hands", description = "Шейдерный эффект для рук", category = Category.VISUAL)
public class ShaderHands extends Module {

    public static final float RADIUS = 3.0f;
    public static final float THRESHOLD = 0.01f;

    public static ShaderHands INSTANCE;

    public final ModeSetting mode = add(new ModeSetting(
            "Режим",
            "mode",
            "Вид шейдерного эффекта",
            "Glass",
            "Glass",
            "Web",
            "Aurora",
            "Stars",
            "Glow",
            "Caustic",
            "Clouds"
    ));

    public final SliderSetting glassBlur = add(new SliderSetting(
            "Размытие стекла (неактивно в 26.3)",
            "glass_blur",
            "Фоновый blur ещё не перенесён на GPU texture views",
            4.0,
            0.0,
            30.0,
            0.5
    ));

    public final SliderSetting glassZoom = add(new SliderSetting(
            "Увеличение стекла",
            "glass_zoom",
            "Меняет размер стеклянной поверхности и блика",
            0.0,
            0.0,
            10.0,
            0.5
    ));

    public final SliderSetting glowStrength = add(new SliderSetting(
            "Интенсивность",
            "glow_strength",
            "Сила частиц и свечения; для Glass также регулирует яркость рамки.",
            0.8,
            0.1,
            1.0,
            0.05
    ));

    public final SliderSetting webOpacity = add(new SliderSetting(
            "Прозрачность Web",
            "web_opacity",
            "Прозрачность web-эффекта на руке и предмете",
            0.9,
            0.05,
            1.0,
            0.05
    ));

    public final SliderSetting webGlow = add(new SliderSetting(
            "Свечение Web",
            "web_glow",
            "Сила мягкого свечения вокруг web-эффекта",
            0.85,
            0.0,
            2.0,
            0.05
    ));

    public final BooleanSetting itemColor = add(new BooleanSetting(
            "Цвет от предмета (неактивно в 26.3)",
            "item_color",
            "Сэмплирование текстуры руки/предмета пока не подключено; настройка сохранена для совместимости.",
            false
    ));

    public final ColorSetting glassColor = add(new ColorSetting(
            "Цвет стекла",
            "glass_color",
            "Цвет полупрозрачной стеклянной поверхности",
            0x2438E6FF
    ));

    public final ColorSetting color = add(new ColorSetting(
            "Цвет",
            "color",
            "Цвет внешней обводки",
            0xFF38E6FF
    ));

    public ShaderHands() {
        INSTANCE = this;
        glassBlur.visibleWhen(() -> false);
        glassZoom.visibleWhen(this::isGlassMode);
        glowStrength.visibleWhen(() -> !isWebMode());
        itemColor.visibleWhen(() -> false);
        glassColor.visibleWhen(this::isGlassMode);
        webOpacity.visibleWhen(this::isWebMode);
        webGlow.visibleWhen(this::isWebMode);

    }

    @Override
    protected void onDisable() {
        ShaderHandsRenderer.reset();
    }

    public int modeIndex() {
        return switch (mode.get()) {
            case "Glass" -> 1;
            case "Web" -> 2;
            case "Aurora" -> 3;
            case "Stars" -> 4;
            case "Glow" -> 5;
            case "Caustic" -> 6;
            case "Clouds" -> 7;
            default -> 1;
        };
    }

    public boolean isGlassMode() {
        return mode.is("Glass");
    }

    public boolean isWebMode() {
        return mode.is("Web");
    }

    public static ShaderHands active() {
        return INSTANCE != null && INSTANCE.isEnabled() ? INSTANCE : null;
    }
}
