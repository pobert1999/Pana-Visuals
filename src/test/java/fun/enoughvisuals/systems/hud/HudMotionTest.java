package fun.enoughvisuals.systems.hud;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class HudMotionTest {

    @Test
    void springIgnoresNonFiniteTargetsAndFrameDeltas() {
        HudMotion.Spring spring = new HudMotion.Spring(3.0f);

        assertEquals(3.0f, spring.step(Float.NaN, 1.0f), 0.00001f);
        assertEquals(3.0f, spring.step(8.0f, Float.NaN), 0.00001f);

        spring.set(Float.POSITIVE_INFINITY);
        assertEquals(3.0f, spring.value(), 0.00001f);
    }

    @Test
    void springRecoversFromNonFiniteInitialValue() {
        HudMotion.Spring spring = new HudMotion.Spring(Float.NaN);

        assertEquals(0.0f, spring.value(), 0.00001f);
        assertTrue(Float.isFinite(spring.step(4.0f, 1.0f)));
    }

    @Test
    void dampReturnsFiniteValuesForMalformedInputs() {
        assertEquals(2.0f, HudMotion.damp(2.0f, Float.NaN, 0.25f, 1.0f), 0.00001f);
        assertEquals(5.0f, HudMotion.damp(Float.NaN, 5.0f, 0.25f, 1.0f), 0.00001f);
        assertEquals(2.0f, HudMotion.damp(2.0f, 5.0f, 0.25f, Float.NaN), 0.00001f);
        assertEquals(2.0f, HudMotion.damp(2.0f, 5.0f, Float.NaN, 1.0f), 0.00001f);
    }

    @Test
    void dampRemainsFiniteWithInfiniteResponseAndDelta() {
        float responseResult = HudMotion.damp(0.0f, 1.0f, Float.POSITIVE_INFINITY, 1.0f);
        float deltaResult = HudMotion.damp(0.0f, 1.0f, 0.25f, Float.POSITIVE_INFINITY);

        assertTrue(Float.isFinite(responseResult));
        assertTrue(Float.isFinite(deltaResult));
        assertTrue(responseResult > 0.0f && responseResult < 0.01f);
        assertEquals(0.0f, deltaResult, 0.00001f);
    }
}
