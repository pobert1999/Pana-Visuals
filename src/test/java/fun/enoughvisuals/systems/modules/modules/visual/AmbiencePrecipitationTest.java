package fun.enoughvisuals.systems.modules.modules.visual;

import net.minecraft.world.level.biome.Biome;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class AmbiencePrecipitationTest {

    @Test
    void rainSettingForcesRainRegardlessOfBiome() {
        assertEquals(Biome.Precipitation.RAIN, Ambience.precipitationFor(true, false));
    }

    @Test
    void snowSettingForcesSnowRegardlessOfBiome() {
        assertEquals(Biome.Precipitation.SNOW, Ambience.precipitationFor(false, true));
    }

    @Test
    void snowTakesPrecedenceWhenBothWeatherSettingsAreEnabled() {
        assertEquals(Biome.Precipitation.SNOW, Ambience.precipitationFor(true, true));
    }

    @Test
    void disabledRainAndSnowLeavePrecipitationClear() {
        assertEquals(Biome.Precipitation.NONE, Ambience.precipitationFor(false, false));
    }
}
