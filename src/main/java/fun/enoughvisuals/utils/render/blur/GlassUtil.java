package fun.enoughvisuals.utils.render.blur;

import fun.enoughvisuals.utils.render.GuiRenderUtil26;
import fun.enoughvisuals.utils.render.RenderUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Compatibility surface for the old glass panels.
 *
 * <p>26.3 GUI extraction is deferred: framebuffer capture and immediate OpenGL
 * compositing cannot be performed safely from an extraction callback. The
 * fallback therefore keeps the panel geometry and tint, but does not attempt
 * the old Kawase blur until it is rebuilt as a GUI render-state node.</p>
 */
public final class GlassUtil {
    public static float BLUR_OFFSET = 1.0f;
    public static int CHAIN_LENGTH = 2;

    private GlassUtil() {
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
        drawGlassPanel(context, x, y, width, height, radius, 0xFF121214, 0f, blurAlpha);
    }

    public static void drawScreenBackgroundBlur(GuiGraphicsExtractor context, float width, float height) {
        if (context == null || width <= 0f || height <= 0f) return;
        drawGlassPanel(context, 0f, 0f, width, height, 0f,
                0xFF121214, 0.22f, 0f);
    }

    public static void drawGlassPanel(GuiGraphicsExtractor context, float x, float y,
                                      float width, float height, float radius,
                                      int tintColor, float tintAlpha) {
        drawGlassPanel(context, x, y, width, height, radius, tintColor, tintAlpha, 1f);
    }

    public static void drawGlassPanel(GuiGraphicsExtractor context, float x, float y,
                                      float width, float height, float radius,
                                      int tintColor, float tintAlpha, float blurAlpha) {
        if (context == null || width <= 0f || height <= 0f) return;
        float effectiveAlpha = Math.max(Math.max(0f, Math.min(1f, tintAlpha)),
                Math.max(0f, Math.min(1f, blurAlpha)) * 0.32f);
        if (effectiveAlpha <= 0.001f) return;
        RenderUtil.drawRoundedRectAntialiased(context, x, y, width, height, radius,
                RenderUtil.withAlpha(tintColor | 0xFF000000, effectiveAlpha));
    }

    /**
     * Draws a lightweight liquid-glass surface for Minecraft 26.3's deferred GUI.
     * The surface uses translucent graphite, restrained silver edge reflections
     * and a small specular streak; it deliberately avoids framebuffer reads.
     */
    public static void drawLiquidGlassPanel(GuiGraphicsExtractor context, float x, float y,
                                            float width, float height, float radius,
                                            int tintColor, float tintAlpha,
                                            float blurAlpha, float rimAlpha) {
        if (context == null || width <= 0f || height <= 0f) return;
        float tint = Math.max(0f, Math.min(1f, tintAlpha));
        float blur = Math.max(0f, Math.min(1f, blurAlpha));
        // Deferred GUI extraction cannot sample the live framebuffer safely.
        // Keep the surface translucent instead of pretending that a solid fill
        // is a real blur; the highlights provide the glass / chrome material cue.
        float surfaceAlpha = Math.min(0.82f, tint * 0.68f + blur * 0.10f);
        if (surfaceAlpha > 0.001f) {
            RenderUtil.drawRoundedRectAntialiased(context, x, y, width, height, radius,
                    RenderUtil.withAlpha(tintColor | 0xFF000000, surfaceAlpha));
        }

        float rim = Math.max(0f, Math.min(1f, rimAlpha));
        if (rim <= 0.001f) return;
        float r = Math.max(0f, Math.min(radius, Math.min(width, height) * 0.5f));
        float line = Math.max(0.45f, Math.min(0.85f, r * 0.075f));
        float horizontalInset = Math.min(width * 0.45f, Math.max(2f, r * 0.62f));
        float verticalInset = Math.min(height * 0.45f, Math.max(2f, r * 0.70f));

        int upperRim = RenderUtil.withAlpha(0xFFE9EEF5, rim * 0.30f);
        int specular = RenderUtil.withAlpha(0xFFF5F8FC, rim * 0.18f);
        RenderUtil.drawRoundedRect(context, x + horizontalInset, y + 0.75f,
                Math.max(0f, width - horizontalInset * 2f), line, line * 0.5f, upperRim);

        // Restrained holographic pearl: three short cool reflections, not RGB neon.
        if (width >= 54f && height >= 12f) {
            float bandY = y + 1.15f;
            float bandH = Math.max(0.42f, line * 0.42f);
            float bandW = Math.min(width * 0.34f, Math.max(18f, width * 0.30f));
            float segment = bandW / 3f;
            RenderUtil.drawRoundedRect(context, x + width * 0.30f, bandY,
                    segment, bandH, bandH * 0.5f,
                    RenderUtil.withAlpha(0xFFAED8E6, rim * 0.14f));
            RenderUtil.drawRoundedRect(context, x + width * 0.30f + segment, bandY,
                    segment, bandH, bandH * 0.5f,
                    RenderUtil.withAlpha(0xFFC9BDE5, rim * 0.13f));
            RenderUtil.drawRoundedRect(context, x + width * 0.30f + segment * 2f, bandY,
                    segment, bandH, bandH * 0.5f,
                    RenderUtil.withAlpha(0xFFE4E8EF, rim * 0.15f));
        }

        if (rim > 0.46f) {
            int lowerRim = RenderUtil.withAlpha(0xFFB8C2CF, rim * 0.15f);
            int sideRim = RenderUtil.withAlpha(0xFFE2E8F0, rim * 0.11f);
            RenderUtil.drawRoundedRect(context, x + horizontalInset, y + height - line - 0.75f,
                    Math.max(0f, width - horizontalInset * 2f), line * 0.5f, line * 0.25f, lowerRim);
            RenderUtil.drawRoundedRect(context, x + 0.75f, y + verticalInset,
                    line * 0.55f, Math.max(0f, height - verticalInset * 2f), line * 0.25f, sideRim);
            RenderUtil.drawRoundedRect(context, x + width - line - 0.75f, y + verticalInset,
                    line * 0.55f, Math.max(0f, height - verticalInset * 2f), line * 0.25f, sideRim);
        }

        float glintWidth = Math.min(width * 0.22f, Math.max(12f, width * 0.16f));
        RenderUtil.drawRoundedRect(context, x + width * 0.59f, y + 0.75f,
                glintWidth, line * 0.52f, line * 0.26f, specular);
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
