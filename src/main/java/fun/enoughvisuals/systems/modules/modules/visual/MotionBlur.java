package fun.enoughvisuals.systems.modules.modules.visual;

import fun.enoughvisuals.systems.modules.Module;
import fun.enoughvisuals.systems.modules.api.Category;
import fun.enoughvisuals.systems.modules.api.Register;
import fun.enoughvisuals.systems.modules.settings.SliderSetting;
import net.minecraft.resources.Identifier;

/**
 * Temporal motion trail implemented entirely by Minecraft 26.3's PostChain.
 * The previous frame lives in a persistent GPU render target; no CPU readback,
 * JPEG encoding, NativeImage decode or per-frame DynamicTexture upload is used.
 */
@Register(name = "MotionBlur", id = "motion_blur",
        description = "Нативный GPU-шлейф предыдущего кадра, без CPU readback", category = Category.VISUAL)
public final class MotionBlur extends Module {
    private static MotionBlur INSTANCE;

    public final SliderSetting smoothness = add(new SliderSetting(
            "Плавность", "smoothness", "Сила смешивания предыдущего кадра с текущим",
            0.68, 0.0, 1.0, 0.01));

    public MotionBlur() {
        INSTANCE = this;
    }

    public static MotionBlur active() {
        return INSTANCE != null && INSTANCE.isEnabled() ? INSTANCE : null;
    }

    public float smoothness() {
        return smoothness.get().floatValue();
    }

    /**
     * Selects one of ten packaged uniform tiers. Zero disables the post effect;
     * quantization keeps GPU chain count bounded and avoids dynamic UBO updates.
     */
    public Identifier postEffectId() {
        int tier = Math.max(0, Math.min(10, Math.round(smoothness() * 10.0f)));
        if (tier == 0) return null;
        return Identifier.fromNamespaceAndPath("enoughvisuals", "motion_blur_" + (tier * 10));
    }
}
