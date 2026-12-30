package fun.enoughvisuals.ui.hud;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

final class ActiveModulesHudRegressionTest {
    @Test
    void arrayListUsesEnabledModulesAndTheSharedAnimatedHudSystem() throws IOException {
        String source = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/ui/hud/ActiveModulesHud.java"));

        assertTrue(source.contains("ModuleManager.getInstance().getEnabledModules()"));
        assertTrue(source.contains("new HudListAnimator()"));
        assertTrue(source.contains("animator.update(activeKeys"));
        assertTrue(source.contains("HudDesign.drawRounderPanel"));
        assertTrue(source.contains("HudElement.hudScreenWidth()"));
        assertTrue(source.contains("HudElement.hudScreenHeight()"));
    }

    @Test
    void moduleSnapshotIsCachedInsteadOfRebuiltEveryRenderFrame() throws IOException {
        String source = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/ui/hud/ActiveModulesHud.java"));

        assertTrue(source.contains("REFRESH_INTERVAL_MS = 100L"));
        assertTrue(source.contains("now >= nextRefreshMs"));
        assertTrue(source.contains("activeKeys = List.copyOf(next.keySet())"));
    }

    @Test
    void clientModulesCanBeHiddenAndTheEditorHasAUsefulPreview() throws IOException {
        String source = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/ui/hud/ActiveModulesHud.java"));

        assertTrue(source.contains("module.getCategory() == Category.CLIENT"));
        assertTrue(source.contains("show_client_modules"));
        assertTrue(source.contains("preview-freelook"));
        assertTrue(source.contains("preview-animations"));
    }

    @Test
    void activeModulesAreWiredIntoTheExistingHudController() throws IOException {
        String controller = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/systems/modules/modules/client/HUD.java"));
        String core = Files.readString(Path.of("src/main/java/fun/enoughvisuals/EnoughCore.java"));

        assertTrue(controller.contains("\"active_modules\", false"));
        assertTrue(controller.contains("syncManualDeletion(activeModules, \"active_modules\")"));
        assertTrue(controller.contains("setElementEnabled(\"active_modules\", activeModules.get())"));
        assertTrue(core.contains("dad.register(\"active_modules\", \"Активные модули\", null, ActiveModulesHud::new)"));
    }
}
