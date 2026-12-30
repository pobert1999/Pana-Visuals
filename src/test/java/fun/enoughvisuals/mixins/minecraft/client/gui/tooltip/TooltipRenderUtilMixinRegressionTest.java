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
    void backdropBlurIsPermanentlyDisabledWhileLiquidGlassRemainsAvailable() throws Exception {
        String theme = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/systems/modules/modules/client/CustomTheme.java"));
        String glass = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/utils/render/blur/GlassUtil.java"));

        assertTrue(methodBody(theme, "public static boolean blurDisabled()",
                "public static boolean hudBlurEnabled()").contains("return true;"));
        assertTrue(methodBody(theme, "public static boolean hudBlurEnabled()",
                "public static boolean clickGuiBlurEnabled()").contains("return false;"));
        assertTrue(methodBody(theme, "public static boolean clickGuiBlurEnabled()",
                "public static boolean glassScreensEnabled()").contains("return false;"));
        assertFalse(theme.contains("disable_blur"));
        assertFalse(glass.contains("blurBeforeThisStratum"));
        assertTrue(glass.contains("drawLiquidGlassPanel"));
        assertTrue(glass.contains("MenuBackgroundManager.drawSelectedBackground"));
    }
    private static String methodBody(String source, String signature, String nextSignature) {
        int start = source.indexOf(signature);
        int end = source.indexOf(nextSignature, start);
        if (start < 0 || end <= start) {
            throw new AssertionError("Missing method boundary: " + signature);
        }
        return source.substring(start, end);
    }

}
