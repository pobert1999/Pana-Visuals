package fun.enoughvisuals.port;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regression guards for the native 26.3 ColorPlus effect and local AI tool. */
final class AiAndColorPlusRegressionTest {
    private static final Path JAVA = Path.of("src/main/java/fun/enoughvisuals");
    private static final Path ASSETS = Path.of("src/main/resources/assets/enoughvisuals");

    @Test
    void allColorPlusPresetChainsUseTheMinecraft263PostEffectSchema() throws IOException {
        List<String> presets = List.of(
                "cinematic", "vibrant", "natural", "sunny_field", "urban_rain",
                "sunset", "frost", "teal_orange", "vintage", "neon_night");
        List<Integer> strengths = List.of(25, 50, 75, 100);
        List<String> uniformNames = List.of("Primary", "Secondary", "Lift", "GammaRgb", "Gain");

        for (String preset : presets) {
            for (int strength : strengths) {
                Path file = ASSETS.resolve("post_effect/colorplus_" + preset + "_" + strength + ".json");
                assertTrue(Files.isRegularFile(file), "Missing ColorPlus chain: " + file);

                JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                assertTrue(root.has("targets"), "26.3 post-effect requires targets: " + file);
                assertTrue(root.get("targets").isJsonObject(), "targets must be an object: " + file);

                JsonArray passes = root.getAsJsonArray("passes");
                assertEquals(1, passes.size(), "Expected one full-screen grade pass: " + file);
                JsonObject pass = passes.get(0).getAsJsonObject();
                assertEquals("minecraft:core/screenquad", pass.get("vertex_shader").getAsString());
                assertEquals("enoughvisuals:post/colorplus_grade", pass.get("fragment_shader").getAsString());
                assertEquals("minecraft:main", pass.get("output").getAsString());

                JsonArray inputs = pass.getAsJsonArray("inputs");
                assertEquals(1, inputs.size());
                JsonObject input = inputs.get(0).getAsJsonObject();
                assertEquals("In", input.get("sampler_name").getAsString());
                assertEquals("minecraft:main", input.get("target").getAsString());

                JsonArray uniforms = pass.getAsJsonObject("uniforms").getAsJsonArray("ColorPlusConfig");
                assertEquals(uniformNames.size(), uniforms.size());
                for (int index = 0; index < uniformNames.size(); index++) {
                    JsonObject uniform = uniforms.get(index).getAsJsonObject();
                    assertEquals(uniformNames.get(index), uniform.get("name").getAsString());
                    assertEquals("vec4", uniform.get("type").getAsString());
                    assertEquals(4, uniform.getAsJsonArray("value").size());
                }
            }
        }

        assertTrue(Files.isRegularFile(ASSETS.resolve("shaders/post/colorplus_grade.fsh")));
    }

    @Test
    void colorPlusIsRegisteredAsAnActualGameRendererPostEffect() throws IOException {
        String module = Files.readString(JAVA.resolve("systems/modules/modules/visual/ColorPlus.java"));
        String mixin = Files.readString(JAVA.resolve("mixins/minecraft/client/render/GameRendererMixin.java"));
        String mixinConfig = Files.readString(Path.of("src/main/resources/enoughvisuals.mixins.json"));

        assertTrue(module.contains("postEffectId()"));
        assertTrue(module.contains("colorplus_"));
        assertTrue(module.contains("return null;"), "Zero strength must not request a shader");
        assertTrue(mixin.contains("gameRenderState().requestedPostEffects.add(colorEffect)"));
        assertFalse(mixin.contains("gameRenderState().requestedPostEffects.add(blurEffect)"));
        assertFalse(mixin.contains("motionBlur.postEffectId()"));
        assertFalse(mixin.contains("MotionBlur"));
        assertTrue(mixinConfig.contains("minecraft.client.render.GameRendererMixin"));
    }

    @Test
    void menusUseButtonGlassWithoutRequestingSceneBlur() throws IOException {
        String screen = Files.readString(JAVA.resolve("mixins/minecraft/client/gui/screen/ScreenBackgroundMixin.java"));
        String title = Files.readString(JAVA.resolve("mixins/minecraft/client/gui/screen/TitleScreenMixin.java"));
        String containers = Files.readString(JAVA.resolve("mixins/minecraft/client/gui/screen/ContainerScreenBackgroundMixin.java"));
        String glass = Files.readString(JAVA.resolve("utils/render/blur/GlassUtil.java"));
        String mainButton = Files.readString(JAVA.resolve("ui/mainmenu/MainMenuButton.java"));

        assertTrue(screen.contains("MenuBackgroundManager.drawSelectedBackground"));
        assertTrue(title.contains("MenuBackgroundManager.drawSelectedBackground"));
        assertTrue(title.contains("!CustomTheme.glassScreensEnabled()"));
        assertFalse(screen.contains("requestBackdropBlur"));
        assertFalse(title.contains("requestBackdropBlur"));
        assertFalse(containers.contains("requestBackdropBlur"));
        assertTrue(glass.contains("drawLiquidGlassButton"));
        assertTrue(mainButton.contains("GlassUtil.drawLiquidGlassButton"));
    }

    @Test
    void localAiAssistantIsConnectedToTheExistingClickGuiAndRequiresThemeConfirmation() throws IOException {
        String integrated = Files.readString(JAVA.resolve("ui/clickgui/components/IntegratedToolPage.java"));
        String page = Files.readString(JAVA.resolve("ui/clickgui/components/AiAssistantToolPage.java"));
        String client = Files.readString(JAVA.resolve("utils/ai/LocalAiAssistantClient.java"));
        String icons = Files.readString(JAVA.resolve("utils/font/SolarIcons.java"));

        assertTrue(integrated.contains("AI_ASSISTANT"));
        assertTrue(integrated.contains("aiAssistantPage.render"));
        assertTrue(integrated.contains("aiAssistantPage.keyPressed"));
        assertTrue(page.contains("theme"));
        assertTrue(page.contains("trimHistory()"));
        assertTrue(page.contains("addMessage(String value)"));
        assertTrue(page.contains("applyTheme()"));
        assertTrue(page.contains("applySlider(") || page.contains("slider("));
        assertTrue(icons.contains("ROBOT"));

        assertTrue(client.contains("HttpClient.Redirect.NEVER"));
        assertTrue(client.contains("127.0.0.1"));
        assertTrue(client.contains("localhost"));
        assertTrue(client.contains("::1"));
        assertTrue(client.contains("normalizeEndpoint"));
    }
    @Test
    void colorPlusGradeUsesAVisibleButClampedResponse() throws IOException {
        String shader = Files.readString(ASSETS.resolve("shaders/post/colorplus_grade.fsh"));
        assertTrue(shader.contains("Primary.x * 1.8"));
        assertTrue(shader.contains("Primary.y * 2.8"));
        assertTrue(shader.contains("Primary.w * 3.0"));
        assertTrue(shader.contains("Primary.z * 2.75"));
        assertTrue(shader.contains("clamp(color, 0.0, 1.0)"),
                "The stronger grade must still clamp the final color safely");
    }

}
