package fun.enoughvisuals.ui.screen;

import fun.enoughvisuals.mixins.accessors.HandledScreenAccessor;
import fun.enoughvisuals.systems.modules.modules.client.CustomTheme;
import fun.enoughvisuals.utils.render.RenderUtil;
import fun.enoughvisuals.utils.render.blur.GlassUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.client.gui.screens.inventory.DispenserScreen;
import net.minecraft.client.gui.screens.inventory.HopperScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;

/**
 * Liquid-glass container chrome for vanilla handled screens.
 *
 * <p>The outer background and slot surfaces are replaced/styled, while the
 * vanilla menu remains responsible for slot geometry, recipes, item rendering,
 * drag-and-drop, shift-click, tooltips and server synchronization.</p>
 */
public final class ContainerScreenStyle {
    private static AbstractContainerScreen<?> lastScreen;
    private static long openedAtNanos;

    private ContainerScreenStyle() {
    }

    /**
     * Draw a custom graphite-glass container surface instead of the vanilla
     * textured background. Return true only when the caller should cancel the
     * original background extraction.
     */
    public static boolean replaceBackground(GuiGraphicsExtractor context,
                                            AbstractContainerScreen<?> screen) {
        if (screen == null || !isFullReplacement(screen)
                || !CustomTheme.glassScreensEnabled()
                || !CustomTheme.containerGlassBackgroundEnabled()) {
            return false;
        }

        HandledScreenAccessor accessor = (HandledScreenAccessor) screen;
        float x = accessor.enough$getX();
        float y = accessor.enough$getY();
        float width = accessor.enough$getImageWidth();
        float height = accessor.enough$getImageHeight();
        if (width <= 0f || height <= 0f) return false;

        float alpha = CustomTheme.containerOpacity() * appearance(screen);
        if (alpha <= 0.002f) return false;

        // Outer shadow and translucent body.
        RenderUtil.drawShadow(context, x - 3f, y - 2f, width + 6f, height + 5f,
                10f, 9f, RenderUtil.withAlpha(0xFF000000, alpha * 0.32f));
        GlassUtil.drawLiquidGlassPanel(context, x - 2f, y - 2f,
                width + 4f, height + 4f, 10f,
                0x10161E, alpha * 0.98f, 0f, alpha * 0.82f);

        // A quiet header seam keeps the title area distinct from the item grid.
        RenderUtil.drawRoundedRect(context, x + 8f, y + 20f,
                Math.max(0f, width - 16f), 0.65f, 0.32f,
                RenderUtil.withAlpha(0xFFE2E9F0, alpha * 0.12f));
        RenderUtil.drawRoundedRect(context, x + width * 0.60f, y + 1.1f,
                Math.min(42f, width * 0.24f), 0.65f, 0.32f,
                RenderUtil.withAlpha(0xFFF5F8FC, alpha * 0.18f));
        return true;
    }

    /** Screens with a plain texture background and no custom background-only widgets. */
    public static boolean isFullReplacement(AbstractContainerScreen<?> screen) {
        return screen instanceof ContainerScreen
                || screen instanceof ShulkerBoxScreen
                || screen instanceof DispenserScreen
                || screen instanceof HopperScreen
                || screen instanceof CraftingScreen;
    }

    /** Whether the vanilla radial slot-highlight sprites should yield to our pearl outline. */
    public static boolean replaceVanillaSlotHighlight() {
        return CustomTheme.glassScreensEnabled()
                && CustomTheme.containerSlotFramesEnabled();
    }

    /**
     * Some handled screens render important extras (player preview, creative
     * tabs, furnace flames, rename fields) from extractBackground. Keep those
     * vanilla extras and glaze them lightly instead of cancelling the method.
     */
    public static void renderBackgroundOverlay(GuiGraphicsExtractor context,
                                               AbstractContainerScreen<?> screen) {
        if (screen == null || isFullReplacement(screen)
                || !CustomTheme.glassScreensEnabled()
                || !CustomTheme.containerGlassBackgroundEnabled()) {
            return;
        }

        HandledScreenAccessor accessor = (HandledScreenAccessor) screen;
        float x = accessor.enough$getX();
        float y = accessor.enough$getY();
        float width = accessor.enough$getImageWidth();
        float height = accessor.enough$getImageHeight();
        if (width <= 0f || height <= 0f) return;

        // Complex screens keep their vanilla player preview, tabs, progress,
        // recipes and rename controls. Add a low-opacity glass layer above
        // their background rather than replacing those specialized elements.
        float screenFactor = screen instanceof InventoryScreen ? 0.18f
                : screen instanceof CreativeModeInventoryScreen ? 0.20f : 0.24f;
        float alpha = CustomTheme.containerOpacity() * appearance(screen);
        if (alpha <= 0.002f) return;

        GlassUtil.drawLiquidGlassPanel(context, x - 1f, y - 1f,
                width + 2f, height + 2f, 8.5f,
                0x101A26, alpha * screenFactor, 0f, alpha * 0.44f);
    }

    public static void renderFrame(GuiGraphicsExtractor context, AbstractContainerScreen<?> screen) {
        if (screen == null || !CustomTheme.glassScreensEnabled()
                || (!CustomTheme.containerSlotFramesEnabled()
                && !CustomTheme.containerGlassBackgroundEnabled())) {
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

        if (CustomTheme.containerSlotFramesEnabled()) {
            RenderUtil.drawRoundedOutline(context, x - 1.5f, y - 1.5f,
                    width + 3f, height + 3f, 7.5f, 0.85f,
                    RenderUtil.withAlpha(0xFFDCE4ED, alpha * 0.28f));
        }

        if (CustomTheme.containerGlassBackgroundEnabled()) {
            float glintWidth = Math.min(74f, Math.max(18f, width - 24f));
            RenderUtil.drawRoundedRect(context,
                    x + (width - glintWidth) * 0.5f, y - 1.45f,
                    glintWidth, 0.65f, 0.32f,
                    RenderUtil.withAlpha(0xFFF5F8FC, alpha * 0.32f));
        }
    }

    /** Draw a low-cost graphite glass tile before the vanilla item/icon layer. */
    /**
     * Draw a low-cost slot plate before the vanilla item/icon layer.
     *
     * <p>Slots are extracted every frame and a normal inventory can contain
     * dozens of them. Do not use the full multi-layer glass renderer here:
     * its antialiased scanline layers expand into many individual GUI fills
     * per 16x16 slot. A compact body and four edge strips preserve the
     * graphite/metal look at a fraction of that submission cost.</p>
     */
    public static void renderSlotBackground(GuiGraphicsExtractor context,
                                             AbstractContainerScreen<?> screen,
                                             int x, int y, boolean hovered) {
        if (context == null || !CustomTheme.glassScreensEnabled()
                || !CustomTheme.containerSlotFramesEnabled()) {
            return;
        }
        float alpha = CustomTheme.containerOpacity() * appearance(screen);
        if (alpha <= 0.002f) return;

        int body = hovered ? 0xFF293747 : 0xFF111A24;
        int edge = hovered ? 0xFFE2EAF3 : 0xFF8D9BAC;
        float bodyAlpha = alpha * (hovered ? 0.38f : 0.27f);
        float edgeAlpha = alpha * (hovered ? 0.60f : 0.22f);

        // One interior fill plus four thin perimeter strips: five submissions
        // for every slot, with one optional upper glint for the hovered slot.
        context.fill(x + 1, y + 1, x + 15, y + 15,
                RenderUtil.withAlpha(body, bodyAlpha));
        context.fill(x, y, x + 16, y + 1,
                RenderUtil.withAlpha(edge, edgeAlpha));
        context.fill(x, y + 15, x + 16, y + 16,
                RenderUtil.withAlpha(edge, edgeAlpha * 0.68f));
        context.fill(x, y + 1, x + 1, y + 15,
                RenderUtil.withAlpha(edge, edgeAlpha * 0.58f));
        context.fill(x + 15, y + 1, x + 16, y + 15,
                RenderUtil.withAlpha(edge, edgeAlpha * 0.58f));

        if (hovered) {
            context.fill(x + 2, y + 1, x + 14, y + 2,
                    RenderUtil.withAlpha(0xFFFFFFFF, alpha * 0.24f));
        }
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

    static int centeredHintX(int screenWidth, int panelX, int panelWidth, int textWidth) {
        int maxX = Math.max(0, screenWidth - Math.max(0, textWidth));
        int centered = panelX + (panelWidth - textWidth) / 2;
        return Math.max(0, Math.min(maxX, centered));
    }

    static int boundedHintY(int screenHeight, int panelY, int panelHeight, int textHeight) {
        int maxY = Math.max(0, screenHeight - Math.max(0, textHeight) - 2);
        return Math.max(0, Math.min(maxY, panelY + panelHeight + 4));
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
