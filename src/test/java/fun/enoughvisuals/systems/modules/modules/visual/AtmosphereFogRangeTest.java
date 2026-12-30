package fun.enoughvisuals.systems.modules.modules.visual;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class AtmosphereFogRangeTest {

    @Test
    void neverExtendsTheVanillaDimensionFogEnd() {
        var nether = AtmosphereFogRange.constrain(10f, 32f, 0.35f, 0.6f);
        var overworld = AtmosphereFogRange.constrain(100f, 256f, 0.35f, 0.6f);

        assertEquals(32f, nether.end(), 0.0001f);
        assertEquals(125.5f, overworld.end(), 0.0001f);
    }

    @Test
    void increasesAtmosphereWithoutMovingFogStartFartherAway() {
        var range = AtmosphereFogRange.constrain(100f, 256f, 0.35f, 0.6f);

        assertTrue(range.start() < 100f);
        assertTrue(range.start() < range.end());
        assertTrue(range.end() <= 256f);
    }

    @Test
    void unboundedVanillaFogEndUsesTheAtmosphereCapInsteadOfCollapsing() {
        var range = AtmosphereFogRange.constrain(
                100f, Float.POSITIVE_INFINITY, 0.05f, 0.6f);

        assertEquals(146.5f, range.end(), 0.0001f);
        assertTrue(range.start() < range.end());
    }

    @Test
    void malformedFogInputsProduceAFiniteOrderedRange() {
        var range = AtmosphereFogRange.constrain(Float.NaN, Float.NaN, Float.NaN, Float.POSITIVE_INFINITY);

        assertEquals(0f, range.start(), 0.0001f);
        assertEquals(1f, range.end(), 0.0001f);
        assertTrue(Float.isFinite(range.start()));
        assertTrue(Float.isFinite(range.end()));
    }

    @Test
    void atmosphereUsesTheDimensionPreservingRangeHelper() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/systems/modules/modules/visual/AtmoDawnFog.java"));

        assertTrue(source.contains("AtmosphereFogRange.constrain("));
        assertTrue(source.contains("fog.renderDistanceStart = range.start();"));
        assertTrue(source.contains("fog.renderDistanceEnd = range.end();"));
        assertTrue(source.contains("Math.min(fog.skyEnd, fog.renderDistanceEnd + 24.0f)"));
    }
}
