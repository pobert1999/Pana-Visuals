package fun.enoughvisuals.mixins.minecraft.client.gui.tooltip;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class TooltipRenderUtilMixinRegressionTest {

    @Test
    void tooltipUsesLocalLiquidGlassWithoutBlurringTheWholeFrame() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/mixins/minecraft/client/gui/tooltip/TooltipRenderUtilMixin.java"));

        int blurRequest = source.indexOf("GlassUtil.requestBackdropBlur(context);");
        int glassSurface = source.indexOf("GlassUtil.drawLiquidGlassPanel(");

        assertTrue(blurRequest < 0,
                "Hovering an item must not request the shared full-screen blur stage");
        assertTrue(glassSurface >= 0,
                "The tooltip must retain its local liquid-glass plate");
        assertTrue(source.contains("CustomTheme.glassTooltipsEnabled()"));
        assertTrue(source.contains("CustomTheme.tooltipOpacity()"));
        assertTrue(source.contains("ci.cancel();"));
        assertFalse(source.contains("RenderUtil.drawRoundedOutline"));
    }

    @Test
    void sharedBlurRequestRespectsDisableSettingAndAvoidsDuplicateStageRequests() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/utils/render/blur/GlassUtil.java"));
        int start = source.indexOf("public static void requestBackdropBlur(");
        int end = source.indexOf("\n    }", start);

        assertTrue(start >= 0 && end > start);
        String method = source.substring(start, end);
        assertTrue(method.contains("CustomTheme.blurDisabled()"));
        assertTrue(method.contains("context.blurBeforeThisStratum();"));
        assertTrue(method.contains("catch (IllegalStateException alreadyRequested)"));
    }
}
