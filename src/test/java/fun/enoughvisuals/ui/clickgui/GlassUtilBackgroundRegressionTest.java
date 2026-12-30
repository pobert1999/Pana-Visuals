package fun.enoughvisuals.ui.clickgui;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class GlassUtilBackgroundRegressionTest {
    @Test
    void clickGuiUsesTheSelectedWallpaperInsteadOfGlobalBackdropBlur() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/utils/render/blur/GlassUtil.java"));
        int start = source.indexOf("public static void drawScreenBackgroundBlur");
        int end = source.indexOf("public static void drawGlassPanel", start);
        assertTrue(start >= 0 && end > start, "ClickGUI background renderer must remain present");

        String method = source.substring(start, end);
        assertTrue(method.contains("MenuBackgroundManager.drawSelectedBackground"),
                "ClickGUI must use the same selected wallpaper as the main menu");
        assertFalse(method.contains("requestBackdropBlur(context)"),
                "Opening or hovering ClickGUI must not blur the entire screen");
        assertFalse(method.contains("blurBeforeThisStratum"),
                "The background helper must not request the global blur stratum");
    }

    @Test
    void glassTransparencyMustRevealTheBackground() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/utils/render/blur/GlassUtil.java"));
        assertTrue(source.contains("float surfaceOpacity = 0.16f + (1.0f - transparency) * 0.44f"),
                "Increasing the transparency slider must reduce panel opacity");
        assertTrue(source.contains("Math.min(0.38f, surfaceAlpha)"),
                "The glass body must remain translucent instead of becoming an opaque graphite card");
    }
}
