package fun.enoughvisuals.utils.system;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class HudEditorInputTest {

    @Test
    void convertsWindowCoordinatesToScaledGuiCoordinates() {
        assertEquals(480f, HudEditorInput.scaleCoordinate(960d, 960, 1920), 0.0001f);
        assertEquals(270f, HudEditorInput.scaleCoordinate(540d, 540, 1080), 0.0001f);
    }

    @Test
    void invalidDimensionsAndCoordinatesReturnSafeZero() {
        assertEquals(0f, HudEditorInput.scaleCoordinate(100d, 0, 1920), 0.0001f);
        assertEquals(0f, HudEditorInput.scaleCoordinate(100d, 960, 0), 0.0001f);
        assertEquals(0f, HudEditorInput.scaleCoordinate(Double.NaN, 960, 1920), 0.0001f);
    }
}
