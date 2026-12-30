package fun.enoughvisuals.mixins.minecraft.client.gui.tooltip;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class TooltipRenderUtilMixinRegressionTest {

    @Test
    void tooltipUsesTheNativeSharedBlurStageAndLiquidGlassSurface() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/mixins/minecraft/client/gui/tooltip/TooltipRenderUtilMixin.java"));

        int blurRequest = source.indexOf("GlassUtil.requestBackdropBlur(context);");
        int glassSurface = source.indexOf("GlassUtil.drawLiquidGlassPanel(");

        assertTrue(blurRequest >= 0);
        assertTrue(glassSurface > blurRequest);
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
