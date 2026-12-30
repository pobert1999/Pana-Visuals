package fun.enoughvisuals.systems.modules.modules.visual;

import net.minecraft.world.level.biome.Biome;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
    @Test
    void customRainAndSnowSuppressOnlyVanillaParticles() {
        assertEquals(Biome.Precipitation.NONE,
                Ambience.vanillaPrecipitationFor(true, true, false));
        assertEquals(Biome.Precipitation.NONE,
                Ambience.vanillaPrecipitationFor(true, false, true));
        assertEquals(Biome.Precipitation.RAIN,
                Ambience.vanillaPrecipitationFor(false, true, false));
        assertEquals(Biome.Precipitation.SNOW,
                Ambience.vanillaPrecipitationFor(false, false, true));
    }

    @Test
    void customWeatherRequiresEnabledModuleAndSelectedWeather() {
        assertTrue(Ambience.usesCustomWeather(true, true, false));
        assertTrue(Ambience.usesCustomWeather(true, false, true));
        assertFalse(Ambience.usesCustomWeather(false, true, false));
        assertFalse(Ambience.usesCustomWeather(true, false, false));
    }

    @Test
    void weatherParticleBudgetIsBoundedAndDensityAware() {
        assertEquals(53, Ambience.scaledParticleCount(210, 0.25f));
        assertEquals(210, Ambience.scaledParticleCount(210, 1.0f));
        assertEquals(315, Ambience.scaledParticleCount(210, 1.5f));
        assertEquals(600, Ambience.scaledParticleCount(900, 2.0f));
        assertEquals(0, Ambience.scaledParticleCount(0, 1.0f));
    }

}
