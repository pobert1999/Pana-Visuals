package fun.enoughvisuals.systems.modules.modules.visual;

import fun.enoughvisuals.systems.modules.Module;
import fun.enoughvisuals.systems.modules.api.Category;
import fun.enoughvisuals.systems.modules.api.Register;
import fun.enoughvisuals.systems.modules.settings.SliderSetting;

@Register(
        name = "Aspect Ratio",
        id = "aspectratio",
        description = "Изменяет соотношение сторон экрана",
        category = Category.VISUAL
)
public class AspectRatio extends Module {

    public final SliderSetting ratio = add(new SliderSetting(
            "Растяг",
            "ratio",
            "Коэффициент соотношения сторон",
            1.77, 0.1, 4.0, 0.01
    ));

    public AspectRatio() {
        super();
    }

    public float getRatio() {
        return ratio.get().floatValue();
    }

    public static float projectionScale(float currentAspect, float desiredAspect) {
        if (!Float.isFinite(currentAspect) || !Float.isFinite(desiredAspect)
                || currentAspect <= 0.01f || desiredAspect <= 0.01f) {
            return 1.0f;
        }
        return currentAspect / desiredAspect;
    }

    public int getCustomWidth(int realWidth, int realHeight) {
        if (!isEnabled()) return realWidth;

        return (int) (realHeight * getRatio());
    }
}
