package fun.enoughvisuals.systems.modules.modules.visual;

import fun.enoughvisuals.systems.modules.Module;
import fun.enoughvisuals.systems.modules.api.Category;
import fun.enoughvisuals.systems.modules.api.Register;
import fun.enoughvisuals.systems.modules.settings.BooleanSetting;
import fun.enoughvisuals.systems.modules.settings.ModeSetting;
import fun.enoughvisuals.systems.modules.settings.SliderSetting;
import net.minecraft.client.Minecraft;

@Register(name = "ColorPlus", id = "color_plus", description = "Нативная GPU-цветокоррекция мира: 10 пресетов и регулируемая сила эффекта", category = Category.VISUAL)
public final class ColorPlus extends Module {
    private static ColorPlus INSTANCE;

    public final ModeSetting preset = add(new ModeSetting("Цветовой пресет", "preset", "Выбирает профиль цветокоррекции мира", "Cinematic",
            "Cinematic", "Vibrant", "Natural", "Sunny Field", "Urban Rain", "Sunset", "Frost", "Teal-Orange", "Vintage", "Neon Night"));
    public final SliderSetting strength = add(new SliderSetting("Сила эффекта", "strength", "Сила GPU-пресета: 0%, 25%, 50%, 75% или 100%", 100.0, 0.0, 100.0, 25.0, "%"));
    public final BooleanSetting cas = add(new BooleanSetting("Резкость (CAS)", "cas", "", true));
    public final SliderSetting exposure = add(new SliderSetting("Экспозиция", "exposure", "", 0.0, -0.5, 0.5, 0.01));
    public final SliderSetting contrast = add(new SliderSetting("Контраст", "contrast", "", 0.0, -0.5, 0.5, 0.01));
    public final SliderSetting saturation = add(new SliderSetting("Насыщенность", "saturation", "", 0.0, -0.5, 0.5, 0.01));
    public final SliderSetting vibrance = add(new SliderSetting("Vibrance", "vibrance", "", 0.0, -0.5, 0.5, 0.01));
    public final SliderSetting gamma = add(new SliderSetting("Гамма", "gamma", "", 0.0, -0.5, 0.5, 0.01));
    public final SliderSetting temperature = add(new SliderSetting("Температура", "temperature", "", 0.0, -0.5, 0.5, 0.01));
    public final SliderSetting tint = add(new SliderSetting("Оттенок (зелёный/маджента)", "tint", "", 0.0, -0.5, 0.5, 0.01));
    public final SliderSetting bloom = add(new SliderSetting("Интенсивность Bloom", "bloom", "", 0.0, -0.3, 0.3, 0.01));
    public final SliderSetting sharpness = add(new SliderSetting("Сила резкости", "sharpness", "", 0.0, -0.3, 0.3, 0.01));
    public final SliderSetting vignette = add(new SliderSetting("Виньетка", "vignette", "", 0.0, -0.3, 0.3, 0.01));

    public ColorPlus() {
        INSTANCE = this;
        preset.visibleWhen(() -> true);
        strength.visibleWhen(() -> true);
        cas.visibleWhen(() -> false);
        exposure.visibleWhen(() -> false);
        contrast.visibleWhen(() -> false);
        saturation.visibleWhen(() -> false);
        vibrance.visibleWhen(() -> false);
        gamma.visibleWhen(() -> false);
        temperature.visibleWhen(() -> false);
        tint.visibleWhen(() -> false);
        bloom.visibleWhen(() -> false);
        sharpness.visibleWhen(() -> false);
        vignette.visibleWhen(() -> false);
    }
    public static ColorPlus active() { return INSTANCE != null && INSTANCE.isEnabled() ? INSTANCE : null; }
    public float strength() {
        double value = strength.get();
        // Values between 0 and 1 are from older 26.3 beta configs.
        return (float) (value <= 1.0 ? value : value / 100.0);
    }

    /** Identifier of the packaged 26.3 post-effect selected by the preset and strength tier. */
    public net.minecraft.resources.Identifier postEffectId() {
        int tier = Math.max(0, Math.min(4, Math.round(strength() * 4.0f)));
        if (tier == 0) return null;
        String slug = switch (preset.get()) {
            case "Vibrant" -> "vibrant";
            case "Natural" -> "natural";
            case "Sunny Field" -> "sunny_field";
            case "Urban Rain" -> "urban_rain";
            case "Sunset" -> "sunset";
            case "Frost" -> "frost";
            case "Teal-Orange" -> "teal_orange";
            case "Vintage" -> "vintage";
            case "Neon Night" -> "neon_night";
            default -> "cinematic";
        };
        return net.minecraft.resources.Identifier.fromNamespaceAndPath(
                "enoughvisuals", "colorplus_" + slug + "_" + (tier * 25));
    }

    /** Kept as a compatibility no-op; the pass is appended by GameRendererMixin now. */
    @Deprecated
    public static void renderExact() { }

    public Values values() {
        Preset p = Preset.byName(preset.get());
        return new Values(
                p.exposure + exposure.get().floatValue(), p.contrast + contrast.get().floatValue(),
                p.saturation + saturation.get().floatValue(), p.vibrance + vibrance.get().floatValue(),
                p.gamma + gamma.get().floatValue(), p.temperature + temperature.get().floatValue(),
                p.tint + tint.get().floatValue(), p.lift, p.gammaRgb, p.gain,
                Math.max(0.0F, p.bloom + bloom.get().floatValue()), p.threshold, p.radius,
                cas.get() ? Math.max(0.0F, p.sharpness + sharpness.get().floatValue()) : 0.0F,
                Math.max(0.0F, p.vignette + vignette.get().floatValue()));
    }

    public record Values(float exposure, float contrast, float saturation, float vibrance, float gamma,
                         float temperature, float tint, float[] lift, float[] gammaRgb, float[] gain,
                         float bloom, float bloomThreshold, float bloomRadius, float sharpness, float vignette) {}

    private enum Preset {
        CINEMATIC("Cinematic", .03F, .08F, .06F, .10F, -.02F, .05F, -.02F, a(-.02F,-.01F,.02F), a(.01F,0,-.01F), a(.03F,.01F,-.02F), .55F,.86F,64,.22F,.08F),
        VIBRANT("Vibrant", .04F,.10F,.16F,.18F,-.02F,.02F,0,a(0,0,0),a(0,0,0),a(.02F,.02F,.02F),.45F,.84F,60,.28F,.04F),
        NATURAL("Natural", .01F,.04F,.03F,.06F,0,.02F,0,a(0,0,0),a(0,0,0),a(0,0,0),.30F,.92F,48,.16F,.02F),
        SUNNY("Sunny Field", .05F,.06F,.10F,.18F,-.03F,.16F,-.04F,a(.02F,.01F,-.03F),a(.02F,.01F,-.02F),a(.04F,.02F,-.03F),.65F,.80F,70,.20F,.06F),
        RAIN("Urban Rain", -.03F,.05F,-.06F,.04F,.01F,-.18F,.04F,a(-.02F,-.01F,.04F),a(0,.01F,.02F),a(-.02F,-.01F,.04F),.40F,.92F,56,.22F,.10F),
        SUNSET("Sunset", .03F,.10F,.10F,.16F,-.02F,.20F,-.06F,a(.04F,.01F,-.04F),a(.02F,0,-.02F),a(.05F,.02F,-.03F),.75F,.78F,80,.20F,.06F),
        FROST("Frost", .01F,.05F,-.04F,.04F,.01F,-.20F,-.02F,a(-.02F,-.01F,.04F),a(-.01F,.01F,.02F),a(-.02F,.01F,.04F),.50F,.86F,64,.24F,.08F),
        TEAL("Teal-Orange", .03F,.12F,.10F,.12F,-.02F,.04F,0,a(-.04F,-.01F,.04F),a(.01F,0,-.01F),a(.06F,.02F,-.04F),.60F,.82F,70,.24F,.08F),
        VINTAGE("Vintage", -.02F,-.02F,-.08F,-.04F,.04F,.10F,.02F,a(.02F,.01F,-.02F),a(.02F,.01F,-.02F),a(.02F,0,-.04F),.30F,.92F,50,.10F,.16F),
        NEON("Neon Night", -.02F,.10F,.16F,.20F,.02F,-.10F,.08F,a(-.02F,-.02F,.05F),a(0,-.01F,.02F),a(.02F,-.02F,.06F),.95F,.74F,90,.22F,.10F),
        CUSTOM("Custom",0,0,0,0,0,0,0,a(0,0,0),a(0,0,0),a(0,0,0),0,.9F,64,0,0);

        final String name; final float exposure, contrast, saturation, vibrance, gamma, temperature, tint;
        final float[] lift, gammaRgb, gain; final float bloom, threshold, radius, sharpness, vignette;
        Preset(String name,float exposure,float contrast,float saturation,float vibrance,float gamma,float temperature,float tint,
               float[] lift,float[] gammaRgb,float[] gain,float bloom,float threshold,float radius,float sharpness,float vignette) {
            this.name=name; this.exposure=exposure; this.contrast=contrast; this.saturation=saturation; this.vibrance=vibrance;
            this.gamma=gamma; this.temperature=temperature; this.tint=tint; this.lift=lift; this.gammaRgb=gammaRgb; this.gain=gain;
            this.bloom=bloom; this.threshold=threshold; this.radius=radius; this.sharpness=sharpness; this.vignette=vignette;
        }
        static Preset byName(String name) { for (Preset p : values()) if (p.name.equalsIgnoreCase(name)) return p; return CINEMATIC; }
        static float[] a(float x,float y,float z) { return new float[]{x,y,z}; }
    }
}
