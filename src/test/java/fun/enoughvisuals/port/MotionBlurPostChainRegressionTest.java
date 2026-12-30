package fun.enoughvisuals.port;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Guards the persistent GPU-only temporal blur path used by Minecraft 26.3. */
final class MotionBlurPostChainRegressionTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/enoughvisuals");
    private static final Path JAVA = Path.of("src/main/java/fun/enoughvisuals");

    @Test
    void allStrengthTiersUsePersistentGpuHistoryAndThreeOrderedPasses() throws IOException {
        for (int tier = 10; tier <= 100; tier += 10) {
            Path file = ASSETS.resolve("post_effect/motion_blur_" + tier + ".json");
            assertTrue(Files.isRegularFile(file), "Missing Motion Blur tier " + tier);
            JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            JsonObject targets = root.getAsJsonObject("targets");
            JsonObject swap = targets.getAsJsonObject("enoughvisuals:swap");
            JsonObject history = targets.getAsJsonObject("enoughvisuals:history");
            assertEquals(960, swap.get("width").getAsInt(), "Swap target must stay at the 960px quality tier");
            assertEquals(540, swap.get("height").getAsInt(), "Swap target must preserve 16:9 aspect ratio");
            assertEquals(960, history.get("width").getAsInt(), "History target must match the swap target");
            assertEquals(540, history.get("height").getAsInt(), "History target must match the swap target");
            assertTrue(history.get("persistent").getAsBoolean());

            JsonArray passes = root.getAsJsonArray("passes");
            assertEquals(3, passes.size());
            JsonObject accumulation = passes.get(0).getAsJsonObject();
            assertEquals("minecraft:core/screenquad", accumulation.get("vertex_shader").getAsString());
            assertEquals("enoughvisuals:post/motion_blur_accumulate", accumulation.get("fragment_shader").getAsString());
            assertEquals("enoughvisuals:swap", accumulation.get("output").getAsString());
            JsonArray inputs = accumulation.getAsJsonArray("inputs");
            assertEquals(2, inputs.size());
            assertEquals("minecraft:main", inputs.get(0).getAsJsonObject().get("target").getAsString());
            assertEquals("enoughvisuals:history", inputs.get(1).getAsJsonObject().get("target").getAsString());
            JsonArray blend = accumulation.getAsJsonObject("uniforms")
                    .getAsJsonArray("MotionBlurConfig");
            assertEquals("Blend", blend.get(0).getAsJsonObject().get("name").getAsString());
            assertEquals("float", blend.get(0).getAsJsonObject().get("type").getAsString());
            float weight = blend.get(0).getAsJsonObject().get("value").getAsFloat();
            assertTrue(weight > 0.0f && weight <= 0.20f);

            JsonObject toMain = passes.get(1).getAsJsonObject();
            JsonObject toHistory = passes.get(2).getAsJsonObject();
            assertEquals("enoughvisuals:swap", toMain.getAsJsonArray("inputs").get(0).getAsJsonObject().get("target").getAsString());
            assertEquals("minecraft:main", toMain.get("output").getAsString());
            assertEquals("enoughvisuals:swap", toHistory.getAsJsonArray("inputs").get(0).getAsJsonObject().get("target").getAsString());
            assertEquals("enoughvisuals:history", toHistory.get("output").getAsString());
        }

        assertTrue(Files.isRegularFile(ASSETS.resolve("shaders/post/motion_blur_accumulate.fsh")));
        assertTrue(Files.isRegularFile(ASSETS.resolve("shaders/post/motion_blur_copy.fsh")));
    }

    @Test
    void motionBlurNoLongerUsesCpuReadbackOrPerFrameDynamicTextureUploads() throws IOException {
        String module = Files.readString(JAVA.resolve("systems/modules/modules/visual/MotionBlur.java"));
        String camera = Files.readString(JAVA.resolve("systems/webpanel/MinecraftVirtualCamera.java"));
        String mixin = Files.readString(JAVA.resolve("mixins/minecraft/client/render/GameRendererMixin.java"));

        assertTrue(module.contains("postEffectId()"));
        assertTrue(mixin.contains("MotionBlur.active()"));
        assertTrue(mixin.contains("motionBlur.postEffectId()"));
        assertFalse(module.contains("import net.minecraft.client.renderer.texture.DynamicTexture"));
        assertFalse(module.contains("import com.mojang.blaze3d.platform.NativeImage"));
        assertFalse(module.contains("new DynamicTexture"));
        assertFalse(module.contains("NativeImage.read"));
        assertFalse(camera.contains("MotionBlur"));
        assertFalse(camera.contains("blurNeeded"));
        assertTrue(camera.contains("FRAME_INTERVAL_NANOS"));
    }
}
