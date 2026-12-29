package fun.enoughvisuals.systems.modules.modules.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fun.enoughvisuals.systems.modules.Module;
import fun.enoughvisuals.systems.modules.api.Category;
import fun.enoughvisuals.systems.modules.api.Register;
import fun.enoughvisuals.systems.modules.settings.SliderSetting;

@Register(name = "Item Physics", id = "item_physics", description = "Делает dropped items более живыми и физичными", category = Category.VISUAL)
public class ItemPhysics extends Module {

    public static ItemPhysics INSTANCE;

    public final SliderSetting scale = add(new SliderSetting(
            "Размер",
            "scale",
            "Размер dropped item",
            0.84,
            0.45,
            1.5,
            0.01
    ));

    public final SliderSetting yOffset = add(new SliderSetting(
            "Высота",
            "y_offset",
            "Смещение предмета по высоте",
            0.10,
            0.0,
            0.5,
            0.01
    ));

    public final SliderSetting tumble = add(new SliderSetting(
            "Кувырок",
            "tumble",
            "Сила дополнительного наклона по скорости выпавшего предмета",
            1.0,
            0.0,
            2.0,
            0.05
    ));

    public ItemPhysics() {
        INSTANCE = this;
    }

    public void applyTransform(PoseStack matrices, float velocityX, float velocityY, float velocityZ) {
        float scaleValue = scale.get().floatValue();
        float intensity = tumble.get().floatValue();

        float horizontalSpeed = (float) Math.sqrt(velocityX * velocityX + velocityZ * velocityZ);
        float verticalSpeed = Math.max(-1.2f, Math.min(1.2f, velocityY));
        float horizontal = Math.min(1.35f, horizontalSpeed);
        float pitch = Math.max(-32f, Math.min(32f, -verticalSpeed * 34f)) * intensity;
        float rollDirection = velocityX == 0f && velocityZ == 0f
                ? 0f : (float) Math.toDegrees(Math.atan2(velocityX, velocityZ));
        float roll = Math.max(-28f, Math.min(28f, horizontal * 22f)) * intensity;

        matrices.translate(0.0f, yOffset.get().floatValue(), 0.0f);
        // Keep the familiar flat presentation, while allowing thrown items to
        // pitch and roll from their actual simulated motion.
        matrices.rotateDegrees(Axis.XP, 90.0f + pitch);
        matrices.rotateDegrees(Axis.YP, rollDirection * 0.08f * intensity);
        matrices.rotateDegrees(Axis.ZP, roll);
        matrices.scale(scaleValue, scaleValue, scaleValue);
    }
}
