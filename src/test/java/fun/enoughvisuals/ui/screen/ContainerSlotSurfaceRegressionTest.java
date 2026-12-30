package fun.enoughvisuals.ui.screen;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class ContainerSlotSurfaceRegressionTest {

    @Test
    void slotBackgroundUsesAFixedSmallPrimitiveBudget() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/ui/screen/ContainerScreenStyle.java"));
        String handledScreen = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/mixins/minecraft/client/gui/screen/HandledScreenMixin.java"));
        int start = source.indexOf("public static void renderSlotBackground(");
        int end = source.indexOf("public static void renderSlot(", start);

        assertTrue(start >= 0 && end > start);
        String method = source.substring(start, end);
        assertFalse(method.contains("GlassUtil.drawLiquidGlassPanel"));
        assertFalse(method.contains("drawRoundedRect"));
        assertEquals(6, occurrences(method, "context.fill("));

        int hover = method.indexOf("if (hovered)");
        assertTrue(hover >= 0);
        assertEquals(5, occurrences(method.substring(0, hover), "context.fill("));
        assertEquals(1, occurrences(method.substring(hover), "context.fill("));
        assertFalse(source.contains("public static void renderSlot("));
        assertFalse(handledScreen.contains("ContainerScreenStyle.renderSlot("));
    }

    private static int occurrences(String source, String needle) {
        int count = 0;
        int offset = 0;
        while ((offset = source.indexOf(needle, offset)) >= 0) {
            count++;
            offset += needle.length();
        }
        return count;
    }
}
