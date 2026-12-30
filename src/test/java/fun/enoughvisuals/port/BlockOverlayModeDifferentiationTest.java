package fun.enoughvisuals.port;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

final class BlockOverlayModeDifferentiationTest {

    @Test
    void normalAndShaderModesUseDistinctGeometryAndSettings() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/systems/modules/modules/visual/BlockOverlay.java"));

        assertTrue(source.contains("if (isNormalMode())"));
        assertTrue(source.contains("float[] fillColor = rgba(normalFill.get(), progress);"));
        assertTrue(source.contains("RenderTypes.debugQuads()"));
        assertTrue(source.contains("drawNormalOutline("));

        assertTrue(source.contains("BlockOverlayRenderPipelines.shader(selectedTexture, throughWalls.get())"));
        assertTrue(source.contains("rgba(shaderColor.get(), shaderAlpha.get().floatValue() * progress)"));
        assertTrue(source.contains("Identifier selectedTexture = textureId();"));
        assertTrue(source.contains("drawShaderOutline("));
    }

    @Test
    void bothShaderTexturesExistAtTheRegisteredResourcePaths() {
        assertTrue(Files.exists(Path.of(
                "src/main/resources/assets/enough/textures/sky/custom_world/block_overlay_cosmos.png")));
        assertTrue(Files.exists(Path.of(
                "src/main/resources/assets/enough/textures/sky/custom_world/block_overlay_fog_nebula.png")));
    }
}
