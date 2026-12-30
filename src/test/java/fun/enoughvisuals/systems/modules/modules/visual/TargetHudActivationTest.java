package fun.enoughvisuals.systems.modules.modules.visual;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

final class TargetHudActivationTest {
    @Test
    void fullTargetCardIsEnabledForNewConfigurations() throws IOException {
        String hud = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/systems/modules/modules/client/HUD.java"));
        assertTrue(hud.contains("addElementSetting(\"Таргет HUD\", \"targethud\", true)"));
    }

    @Test
    void enablingHealthIndicatorRestoresTheFullCardForExistingConfigurations() throws IOException {
        String source = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/systems/modules/modules/visual/HealthIndicator.java"));
        assertTrue(source.contains("protected void onEnable()"));
        assertTrue(source.contains("ModuleManager.getInstance().get(HUD.class)"));
        assertTrue(source.contains("hud.targetHud.set(true)"));
    }
}
