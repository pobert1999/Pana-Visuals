package fun.enoughvisuals.systems.modules.modules.visual;

import net.minecraft.world.level.biome.Biome;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class WorldTweaksWeatherPrecipitationTest {
    private static final Path WEATHER_MIXIN = Path.of(
            "src/main/java/fun/enoughvisuals/mixins/minecraft/world/WorldCustomWeatherMixin.java");

    @Test
    void rainAndThunderModesUseRainPrecipitationEvenInSnowBiomes() {
        assertEquals(Biome.Precipitation.RAIN, WorldTweaks.precipitationFor(true));
    }

    @Test
    void clearModeDisablesPrecipitation() {
        assertEquals(Biome.Precipitation.NONE, WorldTweaks.precipitationFor(false));
    }

    @Test
    void noRenderAndWorldTweaksTakePrecedenceOverAmbience() throws IOException {
        String source = Files.readString(WEATHER_MIXIN);
        int precipitationHook = source.indexOf("private void enough$ambiencePrecipitation");
        assertTrue(precipitationHook >= 0, "Ambience precipitation hook must remain present");

        int noRender = source.indexOf("NoRender noRender", precipitationHook);
        int worldTweaks = source.indexOf("WorldTweaks worldTweaks", precipitationHook);
        int ambience = source.indexOf("Ambience ambience", precipitationHook);

        assertTrue(noRender < worldTweaks && worldTweaks < ambience,
                "Precipitation precedence must be NoRender, World Tweaks, then Ambience");
        assertTrue(source.contains("worldTweaks.precipitationType()"),
                "World Tweaks must override the biome-provided precipitation type");
    }
}
