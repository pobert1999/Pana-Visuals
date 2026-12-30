package fun.enoughvisuals.systems.hud;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class HudElementOpacityRegressionTest {
    @Test
    void opacityPercentageIsClampedToAValidAlphaMultiplier() {
        assertEquals(0f, HudElement.opacityMultiplier(-25), 0.0001f);
        assertEquals(0f, HudElement.opacityMultiplier(0), 0.0001f);
        assertEquals(0.25f, HudElement.opacityMultiplier(25), 0.0001f);
        assertEquals(0.72f, HudElement.opacityMultiplier(72), 0.0001f);
        assertEquals(1f, HudElement.opacityMultiplier(100), 0.0001f);
        assertEquals(1f, HudElement.opacityMultiplier(125), 0.0001f);
        assertEquals(1f, HudElement.opacityMultiplier(Double.NaN), 0.0001f);
    }

    @Test
    void everyHudElementReceivesOnePersistableCommonOpacitySetting() throws Exception {
        String source = java.nio.file.Files.readString(java.nio.file.Path.of(
                "src/main/java/fun/enoughvisuals/systems/hud/HudElement.java"));

        assertTrue(source.contains("private final SliderSetting opacity;"));
        assertTrue(source.contains("\"hud_opacity\""));
        assertTrue(source.contains("addSetting(new SliderSetting("));
        assertTrue(source.contains("opacityMultiplier(opacity.get())"));
        assertTrue(source.contains("alpha *= getOpacityMultiplier();"));
        assertTrue(source.contains("Math.max(headerRenderAlpha, bodyRenderAlpha) * getOpacityMultiplier()"));
    }

    @Test
    void opacityIsLocalizedInBothSupportedClientLanguages() throws Exception {
        String russian = java.nio.file.Files.readString(java.nio.file.Path.of(
                "src/main/resources/assets/enough/lang/ru_ru.json"));
        String english = java.nio.file.Files.readString(java.nio.file.Path.of(
                "src/main/resources/assets/enough/lang/en_us.json"));

        assertTrue(russian.contains("\"ui.hud.element_opacity\""));
        assertTrue(russian.contains("\"ui.hud.element_opacity.description\""));
        assertTrue(english.contains("\"ui.hud.element_opacity\""));
        assertTrue(english.contains("\"ui.hud.element_opacity.description\""));
    }
}
