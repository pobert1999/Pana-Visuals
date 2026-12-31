package fun.enoughvisuals.ui.hud;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

final class EffectsHudViewModeRegressionTest {
    @Test
    void effectsHudOffersPanelAndCardsThroughItsExistingElementSettings() throws IOException {
        String source = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/ui/hud/EffectsHud.java"));

        assertTrue(source.contains("import fun.enoughvisuals.systems.modules.settings.ModeSetting;"));
        assertTrue(source.contains("new ModeSetting("));
        assertTrue(source.contains("\"view_mode\""));
        assertTrue(source.contains("\"panel\", \"panel\", \"cards\""));
        assertTrue(source.contains("viewMode.is(\"cards\")"));
    }

    @Test
    void panelAndCardsHaveSeparateRenderingPathsAndKeepAnimatedTimers() throws IOException {
        String source = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/ui/hud/EffectsHud.java"));

        assertTrue(source.contains("renderPanelRows("));
        assertTrue(source.contains("renderCardRows("));
        assertTrue(source.contains("rows.rows()"));
        assertTrue(source.contains("HudRollingText timer = timerAnimations.get(row.key())"));
        assertTrue(source.contains("drawTimer(ctx, timer, line.time()"));
        assertTrue(source.contains("drawRounderPanel(ctx, x, y, w, h, 23f * u, alpha)"));
        assertTrue(source.contains("RenderUtil.drawRoundedOutline(ctx, cardX"));
        assertTrue(source.contains("viewMode.is(\"cards\") ? 80f : FIGMA_BASE_HEIGHT"));
        assertTrue(source.contains("cards ? 48f : 59f"));
    }

    @Test
    void panelAndCardsLabelsAreLocalizedInRussianAndEnglish() throws IOException {
        String russian = Files.readString(Path.of("src/main/resources/assets/enough/lang/ru_ru.json"));
        String english = Files.readString(Path.of("src/main/resources/assets/enough/lang/en_us.json"));

        assertTrue(russian.contains("\"settings.effects.view_mode.values.panel\""));
        assertTrue(russian.contains("\"settings.effects.view_mode.values.cards\""));
        assertTrue(english.contains("\"settings.effects.view_mode.values.panel\""));
        assertTrue(english.contains("\"settings.effects.view_mode.values.cards\""));
    }
}
