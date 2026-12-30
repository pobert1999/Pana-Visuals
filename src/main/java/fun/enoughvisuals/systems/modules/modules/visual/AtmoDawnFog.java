package fun.enoughvisuals.systems.modules.modules.visual;

import fun.enoughvisuals.systems.modules.Module;
import fun.enoughvisuals.systems.modules.api.Category;
import fun.enoughvisuals.systems.modules.api.Register;
import fun.enoughvisuals.systems.modules.modules.client.CustomTheme;
import fun.enoughvisuals.systems.modules.settings.BooleanSetting;
import fun.enoughvisuals.systems.modules.settings.ColorSetting;
import fun.enoughvisuals.systems.modules.settings.ModeSetting;
import fun.enoughvisuals.systems.modules.settings.SliderSetting;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Camera;

import net.minecraft.util.Mth;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.world.level.material.FogType;

@Register(name = "Atmosphere", id = "atmo_dawn_fog", description = "Кинематографичная атмосфера", category = Category.VISUAL)
public final class AtmoDawnFog extends Module {
    private static AtmoDawnFog INSTANCE;

    public final ModeSetting mode = add(new ModeSetting("Режим", "mode", "", "Рассвет", "Рассвет", "Сумерки", "Тема"));
    public final SliderSetting density = add(new SliderSetting("Плотность", "density", "", 0.35, 0.05, 0.8, 0.01));
    public final SliderSetting scatterHeight = add(new SliderSetting("Высота рассеивания", "scatter_height", "", 76.0, 60.0, 120.0, 1.0));
    public final SliderSetting godRays = add(new SliderSetting("Лучи света", "god_rays", "", 0.75, 0.0, 1.0, 0.01));
    public final SliderSetting softness = add(new SliderSetting("Мягкость", "softness", "", 0.6, 0.0, 1.0, 0.01));
    public final SliderSetting colorIntensity = add(new SliderSetting(
            "Насыщенность атмосферы", "color_intensity",
            "Сила цветового рассеивания: от мягкой дымки до выразительной кинематографичной палитры",
            1.08, 0.25, 1.5, 0.05));
    public final BooleanSetting rainbow = add(new BooleanSetting("Радуга", "rainbow", "", true));
    public final SliderSetting rainbowBrightness = add(new SliderSetting("Яркость радуги", "rainbow_brightness", "", 0.55, 0.1, 1.0, 0.01));
    public final SliderSetting rainbowSize = add(new SliderSetting("Размер радуги", "rainbow_size", "", 54.0, 46.0, 60.0, 0.5));
    public final ColorSetting dawnColor = add(new ColorSetting("Цвет зари", "dawn_color", "", 0xFFFFAD7A));

    private final float[] palette = new float[18];

    public AtmoDawnFog() {
        INSTANCE = this;
        rainbowBrightness.visibleWhen(rainbow::get);
        rainbowSize.visibleWhen(rainbow::get);
        dawnColor.visibleWhen(() -> mode.is("Рассвет"));
        godRays.visibleWhen(() -> false);
    }

    public static AtmoDawnFog active() {
        return INSTANCE != null && INSTANCE.isEnabled() ? INSTANCE : null;
    }

    @Override
    protected void onEnable() {
    }

    /**
     * Applies the atmospheric palette at Minecraft's FogRenderer setup stage.
     * This is a safe deferred-render compatible fallback: no framebuffer or GL state
     * is touched, and vanilla fluid/blindness fog remains owned by the game.
     */
    public static void applyFog(FogData fog, Camera camera) {
        AtmoDawnFog module = active();
        if (module == null || fog == null || camera == null
                || camera.getFluidInCamera() != FogType.NONE) return;

        float[] colors = module.palette();
        float cameraHeight = (float) camera.position().y;
        float scatter = Mth.clamp((module.scatterHeight() - cameraHeight + 48.0f) / 96.0f, 0.0f, 1.0f);
        float softness = module.softness();
        float density = module.density();

        float lowR = colors[0], lowG = colors[1], lowB = colors[2];
        float midR = colors[9], midG = colors[10], midB = colors[11];
        float highR = colors[15], highG = colors[16], highB = colors[17];
        float blend = Mth.clamp(scatter * (0.65f + softness * 0.35f), 0.0f, 1.0f);

        float red = Mth.lerp(blend, lowR, midR);
        float green = Mth.lerp(blend, lowG, midG);
        float blue = Mth.lerp(blend, lowB, midB);
        red = Mth.lerp(softness * 0.42f, red, highR);
        green = Mth.lerp(softness * 0.42f, green, highG);
        blue = Mth.lerp(softness * 0.42f, blue, highB);

        float luminance = red * 0.2126f + green * 0.7152f + blue * 0.0722f;
        float colorIntensity = module.colorIntensity();
        red = Mth.clamp(luminance + (red - luminance) * colorIntensity, 0.0f, 1.0f);
        green = Mth.clamp(luminance + (green - luminance) * colorIntensity, 0.0f, 1.0f);
        blue = Mth.clamp(luminance + (blue - luminance) * colorIntensity, 0.0f, 1.0f);

        float rainbowAmount = module.rainbowBrightness() * 0.22f;
        if (rainbowAmount > 0.001f) {
            float phase = (System.nanoTime() / 1_000_000_000.0f) * 0.07f;
            float hue = phase + (cameraHeight / Math.max(1.0f, module.rainbowSize())) * 0.18f;
            float rr = 0.5f + 0.5f * (float) Math.sin(hue * 6.2831853f);
            float gg = 0.5f + 0.5f * (float) Math.sin((hue + 0.3333333f) * 6.2831853f);
            float bb = 0.5f + 0.5f * (float) Math.sin((hue + 0.6666667f) * 6.2831853f);
            red = Mth.lerp(rainbowAmount, red, rr);
            green = Mth.lerp(rainbowAmount, green, gg);
            blue = Mth.lerp(rainbowAmount, blue, bb);
        }

        // Blend over the scene's original fog so dimension-specific color and weather
        // continue to contribute instead of being replaced by a flat overlay.
        float atmosphereMix = Mth.clamp(0.52f + density * 0.40f, 0.0f, 0.90f);
        fog.color.set(
                Mth.lerp(atmosphereMix, fog.color.x, Mth.clamp(red, 0.0f, 1.0f)),
                Mth.lerp(atmosphereMix, fog.color.y, Mth.clamp(green, 0.0f, 1.0f)),
                Mth.lerp(atmosphereMix, fog.color.z, Mth.clamp(blue, 0.0f, 1.0f)),
                fog.color.w
        );

        // Respect dimension-specific fog: Atmosphere may tighten visibility,
        // but must never extend the vanilla fog end distance (notably in the Nether).
        AtmosphereFogRange.Range range = AtmosphereFogRange.constrain(
                fog.renderDistanceStart, fog.renderDistanceEnd, density, softness);
        fog.renderDistanceStart = range.start();
        fog.renderDistanceEnd = range.end();
        fog.skyEnd = Math.min(fog.skyEnd, fog.renderDistanceEnd + 24.0f);
        fog.cloudEnd = Math.min(fog.cloudEnd, fog.renderDistanceEnd + 32.0f);
    }

    /** Retained as a compatibility hook for older call sites. */
    public static void renderInWorld() {
    }

    /**
     * Screen-facing soft light shafts. They are intentionally low-opacity and
     * depth-tested; this is a lightweight 26.3 approximation, not volumetric
     * shadowed scattering.
     */
    /** GPU-translucent sun shafts stay disabled until a proper 26.3 pipeline exists. */
    public static void renderInWorld(LevelRenderContext context) {
        // Fog tint and atmospheric distance remain active in applyFog().
    }

    public float density() { return Mth.clamp(density.get().floatValue(), 0.05F, 0.8F); }
    public float scatterHeight() { return scatterHeight.get().floatValue(); }
    public float godRays() { return Mth.clamp(godRays.get().floatValue(), 0.0F, 1.0F); }
    public float softness() { return Mth.clamp(softness.get().floatValue(), 0.0F, 1.0F); }
    public float colorIntensity() { return Mth.clamp(colorIntensity.get().floatValue(), 0.25F, 1.5F); }
    public float rainbowBrightness() { return rainbow.get() ? Mth.clamp(rainbowBrightness.get().floatValue(), 0.0F, 1.0F) : 0.0F; }
    public float rainbowSize() { return Mth.clamp(rainbowSize.get().floatValue(), 40.0F, 64.0F); }
    public float sunPhase() { return mode.is("Сумерки") ? -0.045F : mode.is("Тема") ? 0.13F : 0.11F; }

    public float[] palette() {
        float r = dawnColor.getRedF();
        float g = dawnColor.getGreenF();
        float b = dawnColor.getBlueF();
        if (mode.is("Сумерки")) {
            put(0, .095F, .070F, .28F); put(3, .96F, .30F, .52F); put(6, .30F, .22F, .52F);
            put(9, .94F, .42F, .66F); put(12, .36F, .29F, .64F); put(15, .88F, .48F, .78F);
        } else if (mode.is("Тема")) {
            int theme = CustomTheme.hudAccent();
            float tr = ((theme >> 16) & 255) / 255F, tg = ((theme >> 8) & 255) / 255F, tb = (theme & 255) / 255F;
            mix(0, .045F, .065F, .18F, tr, tg, tb, .38F); mix(3, tr, tg, tb, 1F, .93F, .82F, .46F);
            mix(6, .34F, .43F, .66F, tr, tg, tb, .36F); mix(9, tr, tg, tb, .97F, .93F, .88F, .54F);
            mix(12, .42F, .51F, .72F, tr, tg, tb, .42F); mix(15, tr, tg, tb, 1F, .96F, .88F, .40F);
        } else {
            mix(0, .12F, .15F, .36F, r, g, b, .22F); put(3, clamp(r * 1.12F), clamp(g * .88F), clamp(b * .62F));
            put(6, .48F, .58F, .82F); mix(9, r, g, b, .98F, .48F, .60F, .50F);
            put(12, .52F, .63F, .86F); put(15, clamp(r * 1.08F), clamp(g * .94F), clamp(b * .72F));
        }
        return palette;
    }

    private void put(int i, float r, float g, float b) { palette[i] = r; palette[i + 1] = g; palette[i + 2] = b; }
    private void mix(int i, float r, float g, float b, float r2, float g2, float b2, float t) {
        put(i, r + (r2 - r) * t, g + (g2 - g) * t, b + (b2 - b) * t);
    }
    private static float clamp(float value) { return Mth.clamp(value, 0.0F, 1.0F); }
}
