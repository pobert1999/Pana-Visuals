package fun.enoughvisuals.systems.modules.modules.visual;

import fun.enoughvisuals.systems.modules.Module;
import fun.enoughvisuals.systems.modules.api.Category;
import fun.enoughvisuals.systems.modules.api.Register;
import fun.enoughvisuals.systems.modules.settings.SliderSetting;

@Register(
        name = "Aspect Ratio",
        id = "aspectratio",
        description = "Меняет горизонтальное поле обзора и кадрирование без растягивания моделей",
        category = Category.VISUAL
)
public class AspectRatio extends Module {

    private static final float MIN_RATIO = 4.0f / 3.0f;
    private static final float MAX_RATIO = 21.0f / 9.0f;
    private static final float DEFAULT_RATIO = 16.0f / 9.0f;

    public final SliderSetting ratio = add(new SliderSetting(
            "Формат экрана",
            "ratio",
            "Рабочий диапазон 4:3–21:9. Меняется кадрирование камеры, а не геометрия моделей",
            16.0 / 9.0, MIN_RATIO, MAX_RATIO, 0.01
    ));

    public AspectRatio() {
        super();
    }

    public float getRatio() {
        return clampDesiredRatio(ratio.get().floatValue());
    }

    /** Prevents legacy configs from applying extreme or non-finite aspect values. */
    public static float clampDesiredRatio(float desiredAspect) {
        if (!Float.isFinite(desiredAspect)) return DEFAULT_RATIO;
        return Math.max(MIN_RATIO, Math.min(MAX_RATIO, desiredAspect));
    }

    public static float projectionScale(float currentAspect, float desiredAspect) {
        if (!Float.isFinite(currentAspect) || !Float.isFinite(desiredAspect)
                || currentAspect <= 0.01f || desiredAspect <= 0.01f) {
            return 1.0f;
        }
        float safeDesired = clampDesiredRatio(desiredAspect);
        return currentAspect / safeDesired;
    }

    public int getCustomWidth(int realWidth, int realHeight) {
        if (!isEnabled() || realHeight <= 0) return realWidth;
        return Math.round(realHeight * getRatio());
    }
}
