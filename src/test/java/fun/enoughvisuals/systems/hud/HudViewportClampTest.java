package fun.enoughvisuals.systems.hud;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class HudViewportClampTest {

    @Test
    void keepsNormalElementsInsideTheRequestedInset() {
        assertEquals(6f, HudViewport.clampPosition(-20f, 90f, 200f, 6f), 0.0001f);
        assertEquals(104f, HudViewport.clampPosition(150f, 90f, 200f, 6f), 0.0001f);
        assertEquals(50f, HudViewport.clampPosition(50f, 90f, 200f, 6f), 0.0001f);
    }

    @Test
    void oversizedAndInvalidElementsUseASafeLeadingPosition() {
        assertEquals(6f, HudViewport.clampPosition(150f, 250f, 200f, 6f), 0.0001f);
        assertEquals(6f, HudViewport.clampPosition(Float.NaN, 90f, 200f, 6f), 0.0001f);
        assertEquals(0f, HudViewport.clampPosition(50f, 90f, 0f, 6f), 0.0001f);
    }

    @Test
    void cooldownHudClampsItsAnimatedSizeAndBothCoordinates() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/ui/hud/CooldownsHud.java"));

        assertTrue(source.contains("targetH = Math.min(targetH, maxHeight);"));
        assertTrue(source.contains("HudViewport.clampPosition(getX(), getWidth(), viewportWidth, 6f)"));
        assertTrue(source.contains("HudViewport.clampPosition(getY(), getHeight(), viewportHeight, 6f)"));
    }
}
