package fun.enoughvisuals.utils.render.blur;

import fun.enoughvisuals.systems.modules.modules.client.CustomTheme;
import fun.enoughvisuals.utils.render.GuiRenderUtil26;
import fun.enoughvisuals.utils.render.RenderUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Deferred-GUI material renderer for Minecraft 26.3.
 *
 * <p>These are real layered glass/chrome/pearl surfaces, not framebuffer blur.
 * True backdrop refraction requires a render-graph pass and is intentionally
 * not claimed or emulated with unsafe immediate OpenGL.</p>
 */
public final class GlassUtil {
    public static float BLUR_OFFSET = 1.0f;
    public static int CHAIN_LENGTH = 2;

    private GlassUtil() {
    }

    /** Requests the one native backdrop-blur stage allowed for this GUI frame. */
    public static void requestBackdropBlur(GuiGraphicsExtractor context) {
        if (context == null || CustomTheme.blurDisabled()) return;
        try {
            context.blurBeforeThisStratum();
        } catch (IllegalStateException alreadyRequested) {
            // Another screen/mod already requested the single blur stage this frame.
        }
    }

    public static boolean isReady() {
        return false;
    }

    public static int getResultTexture() {
        return 0;
    }

    public static void skipFrame() {
    }

    public static void beginFrame() {
    }

    public static void drawBlurPanel(GuiGraphicsExtractor context, float x, float y,
                                     float width, float height, float radius) {
        drawBlurPanel(context, x, y, width, height, radius, 1f);
    }

    public static void drawBlurPanel(GuiGraphicsExtractor context, float x, float y,
                                     float width, float height, float radius, float blurAlpha) {
        drawGlassPanel(context, x, y, width, height, radius, 0xFF121820, 0f, blurAlpha);
    }

    public static void drawScreenBackgroundBlur(GuiGraphicsExtractor context, float width, float height) {
        if (context == null || width <= 0f || height <= 0f) return;
        requestBackdropBlur(context);
        RenderUtil.drawRect(context, 0f, 0f, width, height, 0x58050A12);
        RenderUtil.drawGradientRect(context, 0f, 0f, width, height * 0.38f,
                0x55050911, 0x08070A12);
        RenderUtil.drawGradientRect(context, 0f, height * 0.68f, width, height * 0.32f,
                0x00070A12, 0x65070A12);
    }

    public static void drawGlassPanel(GuiGraphicsExtractor context, float x, float y,
                                      float width, float height, float radius,
                                      int tintColor, float tintAlpha) {
        drawGlassPanel(context, x, y, width, height, radius, tintColor, tintAlpha, 1f);
    }

    public static void drawGlassPanel(GuiGraphicsExtractor context, float x, float y,
                                      float width, float height, float radius,
                                      int tintColor, float tintAlpha, float blurAlpha) {
        drawLiquidGlassPanel(context, x, y, width, height, radius,
                tintColor & 0x00FFFFFF, tintAlpha, blurAlpha, 0.42f);
    }

    /**
     * Layered Glassmorphism + pearl holographic film + liquid-metal rim.
     * Each layer is a deferred GUI primitive and scales in logical GUI pixels.
     */
    public static void drawLiquidGlassPanel(GuiGraphicsExtractor context, float x, float y,
                                            float width, float height, float radius,
                                            int tintColor, float tintAlpha,
                                            float blurAlpha, float rimAlpha) {
        if (context == null || width <= 0f || height <= 0f) return;

        float transparency = CustomTheme.glassTransparency();
        float depth = CustomTheme.glassDepth();
        float iridescence = CustomTheme.glassIridescence();
        float metal = CustomTheme.liquidMetal();
        float requestedTint = clamp01(tintAlpha);
        float requestedBlur = clamp01(blurAlpha);
        float surfaceAlpha = clamp01(Math.max(requestedTint * (0.34f + transparency * 0.58f),
                requestedBlur * 0.22f));
        float r = clampRadius(radius, width, height);
        float inset = Math.min(1.6f, Math.max(0.55f, r * 0.12f));

        // Deep internal graphite layer gives the material depth.
        drawRoundedLayer(context, x, y, width, height, r,
                0xFF080D15, Math.min(0.84f, surfaceAlpha * (0.48f + depth * 0.36f)));

        // Main tinted transparent glass body.
        drawRoundedLayer(context, x + 0.45f, y + 0.45f,
                Math.max(0f, width - 0.9f), Math.max(0f, height - 0.9f),
                Math.max(0f, r - 0.35f), tintColor | 0xFF000000,
                Math.min(0.88f, surfaceAlpha));

        // Soft internal vertical tint gradients create the holographic film.
        if (iridescence > 0.01f && width >= 18f && height >= 8f) {
            float filmAlpha = iridescence * surfaceAlpha * 0.23f;
            float filmY = y + inset + 0.7f;
            float filmHeight = Math.max(0.7f, Math.min(height * 0.20f, 3.2f));
            float filmX = x + width * 0.12f;
            float filmWidth = width * 0.76f;
            float segment = filmWidth / 3f;
            drawRoundedLayer(context, filmX, filmY, segment, filmHeight,
                    filmHeight * 0.5f, 0xFF9CD9EE, filmAlpha);
            drawRoundedLayer(context, filmX + segment, filmY, segment, filmHeight,
                    filmHeight * 0.5f, 0xFFC9AEEB, filmAlpha * 0.92f);
            drawRoundedLayer(context, filmX + segment * 2f, filmY, segment, filmHeight,
                    filmHeight * 0.5f, 0xFFF1D8EE, filmAlpha * 0.82f);
        }

        // Liquid-metal perimeter: bright upper reflection, cool side rails,
        // and a subdued lower shadow create a rounded chrome edge.
        float rim = clamp01(rimAlpha) * (0.35f + metal * 0.65f);
        float line = Math.max(0.45f, Math.min(1.0f, r * 0.08f));
        float horizontalInset = Math.min(width * 0.45f, Math.max(2f, r * 0.55f));
        float verticalInset = Math.min(height * 0.45f, Math.max(2f, r * 0.62f));

        drawRoundedLayer(context, x + horizontalInset, y + 0.55f,
                Math.max(0f, width - horizontalInset * 2f), line,
                line * 0.5f, 0xFFF5FAFF, rim * 0.30f);
        drawRoundedLayer(context, x + horizontalInset, y + height - line - 0.55f,
                Math.max(0f, width - horizontalInset * 2f), line * 0.56f,
                line * 0.28f, 0xFF97A8BB, rim * 0.16f);
        drawRoundedLayer(context, x + 0.55f, y + verticalInset,
                line * 0.52f, Math.max(0f, height - verticalInset * 2f),
                line * 0.26f, 0xFFE1EDF7, rim * 0.13f);
        drawRoundedLayer(context, x + width - line - 0.55f, y + verticalInset,
                line * 0.52f, Math.max(0f, height - verticalInset * 2f),
                line * 0.26f, 0xFFD8E2ED, rim * 0.12f);

        // A polished glint only on surfaces large enough to resolve it cleanly.
        if (width >= 32f && height >= 10f) {
            float glintWidth = Math.min(width * 0.20f, Math.max(12f, width * 0.15f));
            drawRoundedLayer(context, x + width * 0.59f, y + 0.85f,
                    glintWidth, Math.max(0.42f, line * 0.48f),
                    line * 0.24f, 0xFFFFFFFF, rim * 0.24f);
        }
    }

    /** A dedicated glossy button surface; deliberately does not blur the screen behind it. */
    public static void drawLiquidGlassButton(GuiGraphicsExtractor context, float x, float y,
                                             float width, float height, float radius,
                                             int tintColor, float opacity, float hover) {
        if (context == null || width <= 0f || height <= 0f) return;
        float alpha = clamp01(opacity);
        float focus = clamp01(hover);
        drawLiquidGlassPanel(context, x, y, width, height, radius,
                tintColor & 0x00FFFFFF, alpha * 0.88f, 0f, alpha * (0.58f + focus * 0.24f));

        float inset = Math.min(width * 0.08f, Math.max(2.2f, radius * 0.52f));
        float filmX = x + inset;
        float filmWidth = Math.max(0f, width - inset * 2f);
        float filmY = y + Math.max(1.2f, height * 0.17f);
        float filmHeight = Math.max(0.7f, Math.min(2.8f, height * 0.15f));
        float segment = filmWidth / 3f;
        float filmAlpha = alpha * (0.13f + focus * 0.09f) * CustomTheme.glassIridescence();
        if (segment > 0f && filmAlpha > 0.003f) {
            drawRoundedLayer(context, filmX, filmY, segment, filmHeight, filmHeight * 0.5f, 0xFF79C7EF, filmAlpha);
            drawRoundedLayer(context, filmX + segment, filmY, segment, filmHeight, filmHeight * 0.5f, 0xFFB7A1EB, filmAlpha * 0.92f);
            drawRoundedLayer(context, filmX + segment * 2f, filmY, segment, filmHeight, filmHeight * 0.5f, 0xFFE9B9D9, filmAlpha * 0.84f);
        }

        float line = Math.max(0.55f, Math.min(1.05f, height * 0.055f));
        drawRoundedLayer(context, x + radius * 0.55f, y + 0.55f,
                Math.max(0f, width - radius * 1.1f), line, line * 0.5f,
                0xFFF9FCFF, alpha * (0.35f + focus * 0.22f));
        drawRoundedLayer(context, x + radius * 0.8f, y + height - line - 0.65f,
                Math.max(0f, width - radius * 1.6f), line * 0.62f, line * 0.31f,
                0xFFB6C7D8, alpha * 0.20f);

        if (width >= 60f && height >= 14f) {
            float dot = Math.max(0.8f, Math.min(1.6f, height * 0.075f));
            drawRoundedLayer(context, x + width * 0.16f, y + height * 0.58f,
                    dot, dot, dot * 0.5f, 0xFFFFFFFF, alpha * 0.34f);
            drawRoundedLayer(context, x + width * 0.76f, y + height * 0.35f,
                    dot * 0.72f, dot * 0.72f, dot * 0.36f, 0xFFDCEEFF, alpha * 0.30f);
        }
    }

    private static void drawRoundedLayer(GuiGraphicsExtractor context, float x, float y,
                                         float width, float height, float radius,
                                         int rgb, float alpha) {
        if (width <= 0f || height <= 0f || alpha <= 0.001f) return;
        RenderUtil.drawRoundedRectAntialiased(context, x, y, width, height, radius,
                RenderUtil.withAlpha(rgb | 0xFF000000, clamp01(alpha)));
    }

    private static float clamp01(float value) {
        return Math.max(0f, Math.min(1f, value));
    }

    private static float clampRadius(float radius, float width, float height) {
        return Math.max(0f, Math.min(Math.max(0f, radius),
                Math.min(width, height) * 0.5f));
    }

    public static void drawGlassRingSector(GuiGraphicsExtractor context, float centerX, float centerY,
                                           float innerRadius, float outerRadius,
                                           float startDegrees, float endDegrees,
                                           int tintColor, float tintAlpha, float blurAlpha) {
        float alpha = Math.max(Math.max(0f, Math.min(1f, tintAlpha)),
                Math.max(0f, Math.min(1f, blurAlpha)) * 0.32f);
        if (alpha <= 0.001f) return;
        GuiRenderUtil26.drawRingSector(context, centerX, centerY, innerRadius, outerRadius,
                startDegrees, endDegrees, RenderUtil.withAlpha(tintColor | 0xFF000000, alpha));
    }

    public static void drawGlassCircle(GuiGraphicsExtractor context, float centerX, float centerY,
                                       float radius, int tintColor, float tintAlpha, float blurAlpha) {
        float alpha = Math.max(Math.max(0f, Math.min(1f, tintAlpha)),
                Math.max(0f, Math.min(1f, blurAlpha)) * 0.32f);
        if (alpha <= 0.001f) return;
        GuiRenderUtil26.drawCircle(context, centerX, centerY, radius,
                RenderUtil.withAlpha(tintColor | 0xFF000000, alpha));
    }

    public static void cleanup() {
    }
}
