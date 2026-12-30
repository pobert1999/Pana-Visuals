package fun.enoughvisuals.systems.modules.modules.visual;

import fun.enoughvisuals.systems.modules.Module;
import fun.enoughvisuals.systems.modules.api.Category;
import fun.enoughvisuals.systems.modules.api.Register;
import fun.enoughvisuals.systems.modules.settings.BooleanSetting;
import fun.enoughvisuals.systems.modules.settings.SliderSetting;
import net.minecraft.world.level.biome.Biome;

@Register(name = "Ambience", id = "ambience", description = "Клиентская погода и время мира с собственными осадками", category = Category.VISUAL)
public class Ambience extends Module {

    public static Ambience INSTANCE;

    public final BooleanSetting rain = add(new BooleanSetting(
            "Дождь",
            "rain",
            "Включить собственный визуальный дождь",
            false
    ));

    public final BooleanSetting snow = add(new BooleanSetting(
            "Снег",
            "snow",
            "Включить собственный визуальный снег",
            false
    ));

    public final SliderSetting weatherDensity = add(new SliderSetting(
            "Плотность осадков",
            "weather_density",
            "Количество частиц собственной погоды",
            1.0, 0.25, 1.5, 0.05
    ));

    public final BooleanSetting time = add(new BooleanSetting(
            "Время",
            "time",
            "Менять клиентское время мира",
            true
    ));

    public final SliderSetting worldTime = add(new SliderSetting(
            "Время мира",
            "world_time",
            "0 - рассвет, 6000 - день, 12000 - закат, 18000 - ночь",
            18000.0,
            0.0,
            24000.0,
            100.0,
            "t"
    ) {
        @Override
        public boolean isVisible() {
            return time.get();
        }
    });

    public Ambience() {
        INSTANCE = this;
        weatherDensity.visibleWhen(() -> rain.get() || snow.get());
    }

    public boolean shouldWeather() {
        return usesCustomWeather(isEnabled(), rain.get(), snow.get());
    }

    public boolean usesCustomWeather() {
        return shouldWeather();
    }

    public boolean shouldSnow() {
        return isEnabled() && snow.get();
    }

    /**
     * The old selector is retained for WorldTweaks/compatibility tests.
     * Ambience itself uses custom geometry, so vanilla precipitation must stay off.
     */
    static Biome.Precipitation precipitationFor(boolean rainEnabled, boolean snowEnabled) {
        if (snowEnabled) return Biome.Precipitation.SNOW;
        return rainEnabled ? Biome.Precipitation.RAIN : Biome.Precipitation.NONE;
    }

    static boolean usesCustomWeather(boolean enabled, boolean rainEnabled, boolean snowEnabled) {
        return enabled && (rainEnabled || snowEnabled);
    }

    /**
     * The old Minecraft precipitation system must be disabled while the custom
     * renderer owns weather, but left untouched when Ambience is off.
     */
    static Biome.Precipitation vanillaPrecipitationFor(
            boolean moduleEnabled, boolean rainEnabled, boolean snowEnabled) {
        return usesCustomWeather(moduleEnabled, rainEnabled, snowEnabled)
                ? Biome.Precipitation.NONE
                : precipitationFor(rainEnabled, snowEnabled);
    }

    public Biome.Precipitation precipitationType() {
        return vanillaPrecipitationFor(isEnabled(), rain.get(), snow.get());
    }

    public float weatherDensity() {
        double value = weatherDensity.get();
        if (!Double.isFinite(value)) return 1.0f;
        return (float) Math.max(0.25, Math.min(1.5, value));
    }

    public static int scaledParticleCount(int baseCount, float density) {
        if (baseCount <= 0) return 0;
        float safeDensity = Float.isFinite(density) ? Math.max(0.25f, Math.min(1.5f, density)) : 1.0f;
        return Math.max(1, Math.min(600, Math.round(baseCount * safeDensity)));
    }

    public boolean shouldTime() {
        return isEnabled() && time.get();
    }

    public long getWorldTime() {
        return Math.round(worldTime.get()) % 24000L;
    }
}
