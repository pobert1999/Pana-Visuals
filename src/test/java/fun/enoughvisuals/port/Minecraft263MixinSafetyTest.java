package fun.enoughvisuals.port;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Startup-crash regression guard for the Minecraft 26.3 mixin set.
 *
 * Mixins are required at runtime, so one stale target can prevent the client
 * from launching even when Java compilation succeeds.
 */
final class Minecraft263MixinSafetyTest {
    private static final Path CONFIG = Path.of("src/main/resources/enoughvisuals.mixins.json");
    private static final Path JAVA_ROOT = Path.of("src/main/java");

    @Test
    void everyConfiguredMixinHasACompiledSourceClass() throws IOException {
        JsonObject config = JsonParser.parseString(Files.readString(CONFIG)).getAsJsonObject();
        String packageName = config.get("package").getAsString();
        String packagePath = packageName.replace('.', '/');
        List<String> entries = configuredMixins(config);

        assertFalse(entries.isEmpty(), "Mixin config unexpectedly contains no active mixins");
        for (String entry : entries) {
            Path source = JAVA_ROOT.resolve(packagePath).resolve(entry.replace('.', '/') + ".java");
            assertTrue(Files.isRegularFile(source),
                    () -> "Configured mixin has no source class: " + entry + " (" + source + ")");
        }
    }

    @Test
    void knownCrashAndLegacyMcefMixinsStayDisabled() throws IOException {
        JsonObject config = JsonParser.parseString(Files.readString(CONFIG)).getAsJsonObject();
        List<String> entries = configuredMixins(config);

        assertFalse(entries.stream().anyMatch(name -> name.endsWith("EquipmentRendererMixin")),
                "EquipmentRendererMixin previously caused a fatal startup Mixin error");
        assertFalse(entries.stream().anyMatch(name -> name.startsWith("compat.Mcef")),
                "Legacy MCEF mixins must not be applied to the MCEF Modern runtime");
        assertFalse(entries.contains("minecraft.client.render.WeatherRenderingMixin"),
                "WeatherRenderingMixin targets the removed WeatherEffectRenderer#getPrecipitationAt API");
        assertFalse(entries.contains("minecraft.client.world.ClientWorldPropertiesMixin"),
                "ClientWorldPropertiesMixin targets the obsolete ClientLevelData#getDayTime API");
    }


    @Test
    void ambienceUsesTheMinecraft263ClockApiInsteadOfRemovedDayTimeMethod() throws IOException {
        Path ambiencePath = JAVA_ROOT.resolve("fun/enoughvisuals/mixins/minecraft/world/WorldAmbienceMixin.java");
        String ambience = Files.readString(ambiencePath);
        JsonObject config = JsonParser.parseString(Files.readString(CONFIG)).getAsJsonObject();

        assertTrue(configuredMixins(config).contains("minecraft.world.WorldAmbienceMixin"),
                "Ambience clock mixin must remain active");
        assertTrue(ambience.contains("method = \"getOverworldClockTime\""),
                "Minecraft 26.3 uses Level#getOverworldClockTime for the world clock");
        assertFalse(ambience.contains("method = \"getDayTime\""),
                "Level#getDayTime was removed in Minecraft 26.3 and must not be a required injection");
    }


    @Test
    void aspectRatioUpdatesBothRenderAndCullingProjectionMatrices() throws IOException {
        String source = Files.readString(JAVA_ROOT.resolve(
                "fun/enoughvisuals/mixins/minecraft/client/render/CameraMixin.java"));
        assertTrue(source.contains("enough$applyAspectProjection(cameraState.projectionMatrix)"),
                "Aspect Ratio must be applied to the camera render projection");
        assertTrue(source.contains("method = \"createProjectionMatrixForCulling\""),
                "Aspect Ratio must also be applied to the camera culling projection");
        assertTrue(source.contains("enough$applyAspectProjection(cir.getReturnValue())"),
                "Culling projection must use the same validated aspect scale");
    }

    @Test
    void itemPhysicsRenderStateAccessorIsRegisteredAndUsedSafely() throws IOException {
        JsonObject config = JsonParser.parseString(Files.readString(CONFIG)).getAsJsonObject();
        List<String> entries = configuredMixins(config);
        assertTrue(entries.contains("minecraft.client.render.entity.ItemEntityRenderStateMixin"),
                "ItemEntityRendererMixin depends on the state mixin that implements its velocity accessor");

        String renderer = Files.readString(JAVA_ROOT.resolve(
                "fun/enoughvisuals/mixins/minecraft/client/render/entity/ItemEntityRendererMixin.java"));
        assertTrue(renderer.contains("instanceof ItemEntityPhysicsRenderStateAccess"),
                "Dropped-item extraction must not ClassCastException if the accessor is unavailable");
        assertFalse(renderer.contains("(ItemEntityPhysicsRenderStateAccess) (Object) state"),
                "The render-state accessor must be guarded before use");
    }


    @Test
    void ambienceOverridesTheMinecraft263ClientLevelPrecipitationMethod() throws IOException {
        JsonObject config = JsonParser.parseString(Files.readString(CONFIG)).getAsJsonObject();
        List<String> entries = configuredMixins(config);
        assertTrue(entries.contains("minecraft.client.world.ClientLevelPrecipitationMixin"),
                "ClientLevel precipitation override must be registered");

        String source = Files.readString(JAVA_ROOT.resolve(
                "fun/enoughvisuals/mixins/minecraft/client/world/ClientLevelPrecipitationMixin.java"));
        assertTrue(source.contains("@Mixin(ClientLevel.class)"));
        assertTrue(source.contains("method = \"getPrecipitationAt\""),
                "Minecraft 26.3 ClientLevel#getPrecipitationAt must be intercepted");
        int noRender = source.indexOf("NoRender noRender");
        int worldTweaks = source.indexOf("WorldTweaks worldTweaks");
        int ambience = source.indexOf("Ambience ambience");
        assertTrue(noRender >= 0 && noRender < worldTweaks && worldTweaks < ambience,
                "Client weather precedence must remain NoRender, World Tweaks, then Ambience");
    }

    @Test
    void ambienceWeatherOverridesAreRestrictedToTheClientLevel() throws IOException {
        String source = Files.readString(JAVA_ROOT.resolve(
                "fun/enoughvisuals/mixins/minecraft/world/WorldCustomWeatherMixin.java"));
        assertTrue(source.contains("instanceof ClientLevel"));
        long clientOnlyGuards = source.lines()
                .filter(line -> line.contains("if (!((Object) this instanceof ClientLevel)) return;"))
                .count();
        assertTrue(clientOnlyGuards >= 3, "All three weather hooks must ignore integrated-server Level instances");
    }

    @Test
    void noRenderWeatherIsAppliedOnlyOnClientAndWinsOverAmbience() throws IOException {
        String source = Files.readString(JAVA_ROOT.resolve(
                "fun/enoughvisuals/mixins/minecraft/world/WorldCustomWeatherMixin.java"));
        assertTrue(source.contains("noRender.weather.get()"));
        assertTrue(source.contains("Biome.Precipitation.NONE"));
        assertTrue(source.contains("cir.setReturnValue(0.0f)"));
        assertTrue(source.contains("if (!((Object) this instanceof ClientLevel)) return;"));
    }

    @Test
    void configuredMixinNamesAreUnique() throws IOException {
        JsonObject config = JsonParser.parseString(Files.readString(CONFIG)).getAsJsonObject();
        List<String> entries = configuredMixins(config);

        assertEquals((long) entries.size(), entries.stream().distinct().count(),
                "Duplicate Mixin entries can cause duplicate application during startup");
    }

    @Test
    void freeLookUsesTheLocalPlayerEntityHookInsteadOfMouseHandlerRedirect() throws IOException {
        JsonObject config = JsonParser.parseString(Files.readString(CONFIG)).getAsJsonObject();
        JsonArray clientMixins = config.getAsJsonArray("client");
        assertTrue(clientMixins != null && clientMixins.asList().stream()
                        .anyMatch(entry -> "minecraft.entity.EntityTurnMixin".equals(entry.getAsString())),
                "FreeLook entity-turn interception must be registered as a client-only mixin");
        assertTrue(configuredMixins(config).contains("minecraft.entity.EntityTurnMixin"));

        String mouseMixin = Files.readString(JAVA_ROOT.resolve(
                "fun/enoughvisuals/mixins/minecraft/client/MouseMixin.java"));
        assertFalse(mouseMixin.contains("@Redirect"));
        assertFalse(mouseMixin.contains("enough$redirectPlayerTurnToFreeLook"));

        String entityTurnMixin = Files.readString(JAVA_ROOT.resolve(
                "fun/enoughvisuals/mixins/minecraft/entity/EntityTurnMixin.java"));
        assertTrue(entityTurnMixin.contains("@Mixin(Entity.class)"));
        assertTrue(entityTurnMixin.contains("method = \\"turn(DD)V\\""));
        assertTrue(entityTurnMixin.contains("FreeLook.handleLookDelta(yawDelta, pitchDelta)"));
        assertTrue(entityTurnMixin.contains("ci.cancel()"));
    }

    private static List<String> configuredMixins(JsonObject config) {
        List<String> entries = new ArrayList<>();
        for (String section : List.of("mixins", "client", "server")) {
            if (!config.has(section) || !config.get(section).isJsonArray()) continue;
            JsonArray array = config.getAsJsonArray(section);
            array.forEach(element -> entries.add(element.getAsString()));
        }
        return entries;
    }
}
