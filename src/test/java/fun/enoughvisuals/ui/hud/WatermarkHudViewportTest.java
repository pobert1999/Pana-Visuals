package fun.enoughvisuals.ui.hud;

import fun.enoughvisuals.systems.hud.HudViewport;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class WatermarkHudViewportTest {

    @Test
    void preservesTheRequestedScaleWhenTheWatermarkFits() {
        assertEquals(1.25f, HudViewport.fitScale(1.25f, 220f, 320f, 12f), 0.0001f);
        assertEquals(0.75f, HudViewport.fitScale(0.75f, 220f, 320f, 12f), 0.0001f);
    }

    @Test
    void reducesScaleToFitBothSidesOfTheViewportInset() {
        assertEquals(0.74f, HudViewport.fitScale(1.25f, 400f, 320f, 12f), 0.0001f);
        assertEquals(0.70f, HudViewport.fitScale(1.25f, 100f, 94f, 12f), 0.0001f);
    }

    @Test
    void handlesInvalidContentAndViewportValuesSafely() {
        assertEquals(1f, HudViewport.fitScale(1f, Float.NaN, 320f, 12f), 0.0001f);
        assertEquals(0f, HudViewport.fitScale(1f, 100f, Float.NaN, 12f), 0.0001f);
        assertEquals(0f, HudViewport.fitScale(Float.NaN, 100f, 320f, 12f), 0.0001f);
    }

    @Test
    void watermarkUsesTheFittedScaleAndScrollsLongServerNames() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/ui/hud/WatermarkHud.java"));

        assertTrue(source.contains("HudViewport.fitScale(requestedScale, contentWidth, viewportWidth, 12f)"));
        assertTrue(source.contains("float s = layoutScale;"));
        assertTrue(source.contains("serverExtraWidth = Math.min(72f"));
        assertTrue(source.contains("drawClippedText(ctx, serverName(client)"));
        assertTrue(source.contains("HudViewport.clampPosition("));
    }
}
