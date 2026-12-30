package fun.enoughvisuals.systems.modules.modules.visual;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Guards that every visible Animations setting is connected to its real 26.3 render hook. */
final class AnimationsIntegrationRegressionTest {
    @Test
    void chatInputAnimationUsesAndRestoresTheRealEditBox() throws Exception {
        String module = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/systems/modules/modules/visual/Animations.java"));
        String chat = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/mixins/minecraft/client/gui/screen/ChatScreenMixin.java"));

        assertTrue(module.contains("chatInputAnimation"));
        assertTrue(module.contains("float chatOpenProgress(boolean focused)"));
        assertTrue(chat.contains("animations.chatOpenProgress(true)"));
        assertTrue(chat.contains("input.setAlpha(enough$chatInputOriginalAlpha * progress)"));
        assertTrue(chat.contains("input.setY(enough$chatInputOriginalY + Math.round(remaining * 13.0f))"));
        assertTrue(chat.contains("enough$restoreChatInputAnimation()"));
    }

    @Test
    void chatMessageF3TabAndPerspectiveAnimationsHaveLiveHooks() throws Exception {
        String chatHud = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/mixins/minecraft/client/gui/hud/ChatHudMixin.java"));
        String debugHud = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/mixins/minecraft/client/gui/hud/DebugHudMixin.java"));
        String inGameHud = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/mixins/minecraft/client/gui/hud/InGameHudMixin.java"));
        String camera = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/mixins/minecraft/client/render/CameraMixin.java"));

        assertTrue(chatHud.contains("enough$messageAnimation("));
        assertTrue(chatHud.contains("chatMessageAnimation.get()"));
        assertTrue(debugHud.contains("Animations.markDebugHudToggled(renderDebug)"));
        assertTrue(debugHud.contains("animations.debugHudProgress()"));
        assertTrue(inGameHud.contains("animations.updatePlayerListShown(shown)"));
        assertTrue(inGameHud.contains("animations.playerListProgress()"));
        assertTrue(camera.contains("animations.updatePerspective("));
        assertTrue(camera.contains("animations.perspectiveDistance("));
    }
}
