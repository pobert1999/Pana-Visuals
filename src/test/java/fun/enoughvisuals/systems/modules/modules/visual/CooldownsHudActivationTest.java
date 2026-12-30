package fun.enoughvisuals.systems.modules.modules.visual;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

final class CooldownsHudActivationTest {
    @Test
    void hudElementCanRenderWithoutTheLegacyStandaloneModuleToggle() throws IOException {
        String cooldowns = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/systems/modules/modules/visual/Cooldowns.java"));
        String hud = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/systems/modules/modules/client/HUD.java"));
        String inGameHud = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/mixins/minecraft/client/gui/hud/InGameHudMixin.java"));

        assertTrue(hud.contains("enabledByDefault = true"));
        assertTrue(hud.contains("addElementSetting(\"Кулдауны\", \"cooldowns\", true)"));
        assertTrue(cooldowns.contains("hud != null && hud.isEnabled() && hud.cooldowns.get()"));
        assertTrue(cooldowns.contains("(INSTANCE != null && INSTANCE.isEnabled()) || isHudElementEnabled()"));
        assertTrue(inGameHud.contains("Cooldowns.renderHotbarOverlay"));
    }
}
