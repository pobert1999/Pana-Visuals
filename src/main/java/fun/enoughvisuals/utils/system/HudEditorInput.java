package fun.enoughvisuals.utils.system;

import net.minecraft.client.Minecraft;

/**
 * Converts the raw GLFW cursor position to Minecraft's scaled GUI coordinates.
 * GLFW cursor positions are expressed in logical window coordinates, not
 * framebuffer pixels. The HUD editor, drag targets and popovers all use the
 * same scaled coordinate space as GuiGraphicsExtractor.
 */
public final class HudEditorInput {
    private static float mouseX;
    private static float mouseY;
    private static boolean initialized;

    private HudEditorInput() {
    }

    public static void updatePointer(double windowX, double windowY) {
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.getWindow() == null) {
            return;
        }

        var window = client.getWindow();
        mouseX = scaleCoordinate(windowX, window.getGuiScaledWidth(), window.getScreenWidth());
        mouseY = scaleCoordinate(windowY, window.getGuiScaledHeight(), window.getScreenHeight());
        initialized = true;
    }

    public static float mouseX() {
        return initialized ? mouseX : 0f;
    }

    public static float mouseY() {
        return initialized ? mouseY : 0f;
    }

    static float scaleCoordinate(double coordinate, int guiSize, int screenSize) {
        if (!Double.isFinite(coordinate) || guiSize <= 0 || screenSize <= 0) {
            return 0f;
        }
        return (float) (coordinate * guiSize / screenSize);
    }
}
