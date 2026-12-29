package fun.enoughvisuals.ui.screen;

import fun.enoughvisuals.mixins.accessors.HandledScreenAccessor;
import fun.enoughvisuals.systems.modules.modules.client.CustomTheme;
import fun.enoughvisuals.utils.render.RenderUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

/**
 * Restrained liquid-glass framing for vanilla handled screens.
 *
 * <p>The vanilla screen still owns every slot, recipe, click, drag and tooltip.
 * This class only adds low-cost surface outlines over the extracted GUI.</p>
 */
public final class ContainerScreenStyle {
    private static AbstractContainerScreen<?> lastScreen;
    private static long openedAtNanos;

    private ContainerScreenStyle() {
    }

    public static void renderFrame(GuiGraphicsExtractor context, AbstractContainerScreen<?> screen) {
        if (screen == null || !CustomTheme.glassScreensEnabled()
                || !CustomTheme.containerSlotFramesEnabled()) {
            return;
        }

        float reveal = appearance(screen);
        float alpha = CustomTheme.containerOpacity() * reveal;
        if (alpha <= 0.002f) return;

        HandledScreenAccessor accessor = (HandledScreenAccessor) screen;
        float x = accessor.enough$getX();
        float y = accessor.enough$getY();
        float width = accessor.enough$getImageWidth();
        float height = accessor.enough$getImageHeight();
        if (width <= 0f || height <= 0f) return;

        // Draw only the perimeter and tiny upper glints. The contents remain
        // completely unobstructed and all vanilla input/slot logic is preserved.
        RenderUtil.drawRoundedOutline(context, x - 1.5f, y - 1.5f,
                width + 3f, height + 3f, 7.5f, 0.85f,
                RenderUtil.withAlpha(0xFFDCE4ED, alpha * 0.28f));

        float glintWidth = Math.min(74f, Math.max(18f, width - 24f));
        RenderUtil.drawRoundedRect(context,
                x + (width - glintWidth) * 0.5f, y - 1.45f,
                glintWidth, 0.65f, 0.32f,
                RenderUtil.withAlpha(0xFFF5F8FC, alpha * 0.32f));
    }

    public static void renderSlot(GuiGraphicsExtractor context, AbstractContainerScreen<?> screen,
                                  int x, int y, boolean hovered) {
        if (!CustomTheme.glassScreensEnabled()
                || !CustomTheme.containerSlotFramesEnabled()) {
            return;
        }

        float alpha = CustomTheme.containerOpacity() * appearance(screen);
        if (alpha <= 0.002f) return;
        float emphasis = hovered ? 0.74f : 0.20f;
        int edge = hovered ? 0xFFEAF0F6 : 0xFF9AA7B6;

        RenderUtil.drawRoundedOutline(context, x - 0.40f, y - 0.40f,
                16.8f, 16.8f, 2.4f, hovered ? 0.75f : 0.48f,
                RenderUtil.withAlpha(edge, alpha * emphasis));
        if (hovered) {
            RenderUtil.drawRoundedRect(context, x + 2f, y + 0.55f,
                    12f, 0.48f, 0.24f,
                    RenderUtil.withAlpha(0xFFF5F8FC, alpha * 0.24f));
        }
    }

    private static float appearance(AbstractContainerScreen<?> screen) {
        if (!CustomTheme.screenAnimationsEnabled()) return 1f;
        if (screen != null && screen != lastScreen) {
            lastScreen = screen;
            openedAtNanos = System.nanoTime();
        }
        if (openedAtNanos == 0L) {
            openedAtNanos = System.nanoTime();
        }
        float speed = CustomTheme.screenAnimationSpeed();
        long duration = (long) (340_000_000L / Math.max(0.5f, speed));
        float progress = Math.max(0f, Math.min(1f,
                (System.nanoTime() - openedAtNanos) / (float) duration));
        return RenderUtil.easeOutCubic(progress);
    }
}
