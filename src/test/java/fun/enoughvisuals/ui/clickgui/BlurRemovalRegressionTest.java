package fun.enoughvisuals.ui.clickgui;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class BlurRemovalRegressionTest {
    private static final Path JAVA = Path.of("src/main/java/fun/enoughvisuals");

    @Test
    void themeCannotEnableBackdropBlurAndHasNoBlurToggle() throws Exception {
        String theme = Files.readString(JAVA.resolve(
                "systems/modules/modules/client/CustomTheme.java"));

        assertFalse(theme.contains("disable_blur"));
        assertFalse(theme.contains("BooleanSetting disableBlur"));
        assertTrue(theme.contains("public static boolean blurDisabled() {\n        return true;"));
        assertTrue(theme.contains("public static boolean hudBlurEnabled() {\n        return false;"));
        assertTrue(theme.contains("public static boolean clickGuiBlurEnabled() {\n        return false;"));
    }

    @Test
    void chatAndClickGuiDoNotRequestBlurFrames() throws Exception {
        String chat = Files.readString(JAVA.resolve(
                "mixins/minecraft/client/gui/screen/ChatScreenMixin.java"));
        String clickGui = Files.readString(JAVA.resolve("ui/clickgui/MenuScreen.java"));
        String hudEditor = Files.readString(JAVA.resolve("systems/hud/ContextMenu.java"));
        String glass = Files.readString(JAVA.resolve("utils/render/blur/GlassUtil.java"));

        assertFalse(chat.contains("GlassUtil.beginFrame"));
        assertFalse(chat.contains("blurBeforeThisStratum"));
        assertFalse(clickGui.contains("GlassUtil.beginFrame"));
        assertFalse(clickGui.contains("BLUR_OFFSET"));
        assertFalse(hudEditor.contains("BLUR_OFFSET"));
        assertFalse(glass.contains("blurBeforeThisStratum"));
    }

    @Test
    void noMotionBlurHooksRemainInTheClientHudLifecycle() throws Exception {
        String inGameHud = Files.readString(JAVA.resolve(
                "mixins/minecraft/client/gui/hud/InGameHudMixin.java"));
        String core = Files.readString(Path.of("src/main/java/fun/enoughvisuals/EnoughCore.java"));

        assertFalse(inGameHud.contains("MotionBlur"));
        assertFalse(inGameHud.contains("GlassUtil.beginFrame"));
        assertFalse(inGameHud.contains("BLUR_OFFSET"));
        assertFalse(core.contains("new MotionBlur()"));
        assertFalse(core.contains("motion_blur"));
    }

    @Test
    void removingBlurDoesNotRemoveTheTranslucentGlassMaterial() throws Exception {
        String glass = Files.readString(JAVA.resolve("utils/render/blur/GlassUtil.java"));
        String clickGui = Files.readString(JAVA.resolve("ui/clickgui/MenuScreen.java"));

        assertTrue(glass.contains("drawLiquidGlassPanel"));
        assertTrue(glass.contains("float surfaceOpacity = 0.16f + (1.0f - transparency) * 0.44f"));
        assertTrue(clickGui.contains("0.92f * CustomTheme.clickGuiOpacity()"));
        assertTrue(glass.contains("MenuBackgroundManager.drawSelectedBackground"));
    }
}
