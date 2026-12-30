package fun.enoughvisuals.utils.font;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class CustomFontRendererFallbackTest {

    @Test
    void vanillaTextFallbackWidthUsesTheSameScaleAsVanillaDrawing() {
        assertEquals(18.0f,
                CustomFontRenderer.fallbackTextWidth(
                        CustomFontRenderer.FontWeight.REGULAR, 12.0f, 13.5f),
                0.00001f);
        assertEquals(18.0f,
                CustomFontRenderer.fallbackTextWidth(
                        CustomFontRenderer.FontWeight.MEDIUM, 12.0f, 13.5f),
                0.00001f);
    }

    @Test
    void missingPrivateUseIconAtlasesDoNotReservePhantomTextMetrics() {
        assertEquals(0.0f,
                CustomFontRenderer.fallbackTextWidth(
                        CustomFontRenderer.FontWeight.SOLAR_ICONS, 12.0f, 18.0f));
        assertEquals(0.0f,
                CustomFontRenderer.fallbackTextWidth(
                        CustomFontRenderer.FontWeight.HUD_ICONS, 12.0f, 18.0f));
        assertEquals(0.0f,
                CustomFontRenderer.fallbackTextHeight(
                        CustomFontRenderer.FontWeight.LOGO, 18.0f));
    }

    @Test
    void vanillaTextFallbackHeightMatchesTheRenderedFontSize() {
        assertEquals(18.0f,
                CustomFontRenderer.fallbackTextHeight(
                        CustomFontRenderer.FontWeight.BOLD, 18.0f));
    }
}
