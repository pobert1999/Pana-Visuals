package fun.enoughvisuals.systems.modules.modules.visual;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

final class ShaderHandsSettingsRegressionTest {

    @Test
    void intensityControlIsVisibleForEveryModeThatConsumesIt() throws Exception {
        String module = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/systems/modules/modules/visual/ShaderHands.java"));
        String renderer = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/utils/render/ShaderHandsRenderer.java"));

        assertTrue(module.contains("glowStrength.visibleWhen(() -> !isWebMode());"));
        assertTrue(renderer.contains("module.glowStrength.get().floatValue()"));
        assertTrue(module.contains("webOpacity.visibleWhen(this::isWebMode);"));
        assertTrue(module.contains("webGlow.visibleWhen(this::isWebMode);"));
    }

    @Test
    void unsupportedItemTextureSamplingRemainsHiddenWithoutRemovingItsConfigKey() throws Exception {
        String module = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/systems/modules/modules/visual/ShaderHands.java"));

        assertTrue(module.contains("\"item_color\""));
        assertTrue(module.contains("itemColor.visibleWhen(() -> false);"));
        assertTrue(module.contains("Цвет от предмета (неактивно в 26.3)"));
        assertTrue(module.contains("Сэмплирование текстуры руки/предмета пока не подключено"));
    }
}
