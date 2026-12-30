package fun.enoughvisuals.port;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regression guards for visual defects reported during the 26.3 port. */
final class VisualFeatureRegressionTest {
    private static final Path JAVA = Path.of("src/main/java/fun/enoughvisuals");

    @Test
    void atmosphereDisablesUnblendedDebugQuadsUntilTranslucentPipelineExists() throws IOException {
        String source = Files.readString(JAVA.resolve(
                "systems/modules/modules/visual/AtmoDawnFog.java"));
        assertTrue(source.contains("godRays.visibleWhen(() -> false)"));
        assertTrue(source.contains("public static void renderInWorld(LevelRenderContext context)"));
        assertFalse(source.contains("RenderTypes.debugQuads()"));
        assertTrue(source.contains("applyFog(FogData fog, Camera camera)"),
                "The fog color/distance atmosphere must remain active");
    }

    @Test
    void hitRangeSubmitsCirclesForOtherPlayersAndRespectsDistanceAndNearestFilters() throws IOException {
        String hook = Files.readString(JAVA.resolve("mixins/minecraft/client/render/WorldRendererMixin.java"));
        String renderer = Files.readString(JAVA.resolve("utils/render/HitRangeCircleRenderer.java"));
        assertTrue(hook.contains("config.nearestOnly.get()"));
        assertTrue(hook.contains("config.maxDistance.get()"));
        assertTrue(hook.contains("client.level.getEntity(avatarState.id)"));
        assertTrue(hook.contains("HitRangeCircleRenderer.drawCircle"));
        assertTrue(renderer.contains("ensureAnglesCurrent()"),
                "Loaded circle radius/segments must refresh after config load");
    }

    @Test
    void hitColorReplacesVanillaHurtOverlayAndSupportsArmorLayerTinting() throws IOException {
        String body = Files.readString(JAVA.resolve("mixins/minecraft/client/render/LivingEntityRendererHitColorMixin.java"));
        String armor = Files.readString(JAVA.resolve("mixins/minecraft/client/render/LivingEntityEquipmentHitColorMixin.java"));
        String config = Files.readString(Path.of("src/main/resources/enoughvisuals.mixins.json"));
        assertTrue(body.contains("OverlayTexture.pack(overlayCoords & 0xFFFF, OverlayTexture.WHITE_OVERLAY_V)"));
        assertTrue(body.contains("module.shouldColorBody()"));
        assertTrue(armor.contains("module.shouldColorArmor()"));
        assertTrue(config.contains("minecraft.client.render.LivingEntityEquipmentHitColorMixin"));
    }

    @Test
    void itemLightTreatsLegacyEmptySelectionAsShowAll() throws IOException {
        String source = Files.readString(JAVA.resolve(
                "systems/modules/modules/visual/ItemLight.java"));
        assertTrue(source.contains("boolean filterSelection = shouldFilterSelection(showEveryItem, selected)"));
        assertTrue(source.contains("if (filterSelection)"));
        assertTrue(source.contains("if (!selected.contains(itemId)) continue"));
    }

    @Test
    void colorPickerPreviewAppliesStoredAlphaExactlyOnce() throws IOException {
        String source = Files.readString(JAVA.resolve(
                "ui/clickgui/components/ColorPickerPopup.java"));
        assertTrue(source.contains("RenderUtil.drawRoundedCheckerboard(ctx, previewX, previewY, previewW, previewH"));
        assertTrue(source.contains("RenderUtil.withAlpha(setting.get() & 0x00FFFFFF, alpha * selectedAlpha)"));
        assertFalse(source.contains("RenderUtil.withAlpha(MenuScreen.INSET_BG, alpha)"));
        assertFalse(source.contains("RenderUtil.withAlpha(setting.get(), alpha * selectedAlpha)"));
    }

    @Test
    void itemLightShowsItemsByDefaultWhenItsSelectionListIsEmpty() throws IOException {
        String source = Files.readString(JAVA.resolve(
                "systems/modules/modules/visual/ItemLight.java"));
        assertTrue(source.contains("new BooleanSetting(\"Показать все\", \"show_all\", \"Показывать все предметы\", true)"));
    }

    @Test
    void targetEspUsesTheCompleteLineVertexContractWithoutPerEdgeAllocation() throws IOException {
        String source = Files.readString(JAVA.resolve(
                "systems/modules/modules/visual/TargetESP.java"));
        assertTrue(source.contains(".setNormal(0.0f, 1.0f, 0.0f)"));
        assertTrue(source.contains(".setLineWidth(1.5f)"));
        assertTrue(source.contains("private static void emitBox"));
        assertFalse(source.contains("new ArrayList<>(12)"));
        assertFalse(source.contains("new Segment("));
    }

    @Test
    void swingAnimationDoesNotApplyTheVanillaItemArmBaseTranslationTwice() throws IOException {
        String source = Files.readString(JAVA.resolve(
                "systems/modules/modules/visual/SwingAnimation.java"));
        assertTrue(source.contains("lift.get().floatValue()"));
        assertTrue(source.contains("already applied the vanilla"));
        assertFalse(source.contains("matrices.translate(side*.67F,-.32F,-1)"));
        assertFalse(source.contains("matrices.translate(side*.56F,-.42F,-.72F)"));
    }

    @Test
    void itemPhysicsUsesSimulatedVelocityAndPreservesVanillaBobAndSpin() throws IOException {
        String itemMixin = Files.readString(JAVA.resolve(
                "mixins/minecraft/client/render/entity/ItemEntityRendererMixin.java"));
        String physics = Files.readString(JAVA.resolve(
                "systems/modules/modules/visual/ItemPhysics.java"));
        assertTrue(itemMixin.contains("enoughvisuals$captureItemVelocity"));
        assertTrue(itemMixin.contains("getDeltaMovement()"));
        assertFalse(itemMixin.contains("state.ageInTicks = 0.0f"));
        assertFalse(itemMixin.contains("state.bobOffset = 0.0f"));
        assertTrue(physics.contains("velocityY"));
        assertTrue(physics.contains("Axis.ZP"));
    }

    @Test
    void jumpEffectWritesArgbColorsDirectlyWithoutPerBlockRgbaArrays() throws IOException {
        String source = Files.readString(JAVA.resolve(
                "systems/modules/modules/visual/JumpEffect.java"));
        assertTrue(source.contains("private void colorBox(VertexBuffer buffer"));
        assertTrue(source.contains("buffer.addArgb(ax, ay, az, color)"));
        assertTrue(source.contains("private static float channel(int color, int shift)"));
        assertFalse(source.contains("private float[] rgba(int color)"));
        assertFalse(source.contains("float[] fill = rgba(fillColor)"));
    }

    @Test
    void jumpEffectReusesPrimitiveVertexBuffersInsteadOfAllocatingVertexRecords() throws IOException {
        String source = Files.readString(JAVA.resolve(
                "systems/modules/modules/visual/JumpEffect.java"));
        assertTrue(source.contains("private final VertexBuffer fillVertices"));
        assertTrue(source.contains("private final VertexBuffer lineVertices"));
        assertTrue(source.contains("private static final class VertexBuffer"));
        assertTrue(source.contains("float[] snapshot()"));
        assertFalse(source.contains("new ColoredVertex"));
    }

    @Test
    void jumpEffectScansOnlyTheActiveWaveAnnulusInsteadOfTheFullRadiusSquare() throws IOException {
        String source = Files.readString(JAVA.resolve(
                "systems/modules/modules/visual/JumpEffect.java"));
        assertTrue(source.contains("double outerSquared = outerRadius * outerRadius"));
        assertTrue(source.contains("double innerSquared = innerRadius * innerRadius"));
        assertTrue(source.contains("renderZRange"));
        assertTrue(source.contains("Math.sqrt(outerSquared - xSquared)"));
        assertFalse(source.contains("for (int z = -searchRadius; z <= searchRadius"));
    }

    @Test
    void jumpCircleIsRenderedByOnlyOneWorldSubmitCallback() throws IOException {
        String module = Files.readString(JAVA.resolve(
                "systems/modules/modules/visual/JumpCircle.java"));
        String core = Files.readString(JAVA.resolve("EnoughCore.java"));
        assertFalse(module.contains("LevelRenderEvents.COLLECT_SUBMITS.register"));
        assertTrue(core.contains("safeRender(\"jump-circle\", () -> JumpCircle.renderInWorld(context))"));
    }

    @Test
    void crosshairCirclesUseSubpixelCoverageInsteadOfIntegerSteppedSegments() throws IOException {
        String source = Files.readString(JAVA.resolve("utils/render/RenderUtil.java"));
        assertTrue(source.contains("private static void drawSupersampledRing"));
        assertTrue(source.contains("int samples = 4"));
        assertTrue(source.contains("covered * sampleWeight"));
        assertTrue(source.contains("drawSupersampledRing(ctx, cx, cy, radius, lineWidth"));
    }

    @Test
    void blockOverlayOnlyOffersTexturesThatActuallyExist() throws IOException {
        String source = Files.readString(JAVA.resolve(
                "systems/modules/modules/visual/BlockOverlay.java"));
        int settingStart = source.indexOf("public final ModeSetting texture");
        int settingEnd = source.indexOf("public final ColorSetting shaderColor", settingStart);
        assertTrue(settingStart >= 0 && settingEnd > settingStart,
                "Block Overlay texture setting must exist");
        String setting = source.substring(settingStart, settingEnd);
        assertTrue(setting.contains("Cosmos") && setting.contains("Fog Nebula"),
                "Both shipped Block Overlay textures must remain selectable");
        for (String missing : new String[]{"Web", "Plasma", "Aurora", "Stars", "Snow", "Glow", "Caustic", "Clouds"}) {
            assertFalse(setting.contains("\"" + missing + "\""),
                    () -> "Unimplemented Block Overlay texture must not be advertised: " + missing);
        }
        assertTrue(source.contains("SHADER_SCALE = 1.0f"),
                "Shader mode must sample the full texture instead of a small cropped patch");
        assertTrue(source.contains("appendShader") || source.contains("pulse"),
                "Shader mode must retain a visible animated distinction from the normal fill");
    }

    @Test
    void attackEffectUsesTheImpactDirectionForBothModes() throws IOException {
        String source = Files.readString(JAVA.resolve(
                "systems/modules/modules/visual/AttackEffect.java"));
        assertTrue(source.contains("basis(effect.direction())"),
                "Impact geometry must be oriented by the incoming hit direction");
        assertTrue(source.contains("appendOrientedRing"),
                "The torus mode must draw directional impact rings");
        assertTrue(source.contains("private static void appendPlasma"),
                "The plasma mode must remain available after the renderer rewrite");
        assertTrue(source.contains("normal.cross(reference)"),
                "The impact plane basis must be derived safely from the hit normal");
    }

    @Test
    void itemTooltipUsesCompactDarkGrayGlass() throws IOException {
        String source = Files.readString(JAVA.resolve(
                "mixins/minecraft/client/gui/tooltip/TooltipRenderUtilMixin.java"));
        assertTrue(source.contains("0x252B34"),
                "Item tooltip plate must use the requested dark-gray glass tint");
        assertTrue(source.contains("x - 4f, y - 4f")
                        && source.contains("width + 8f, height + 8f"),
                "Tooltip glass must stay close to the description instead of oversized padding");

        String mixinConfig;
        try {
            mixinConfig = Files.readString(Path.of("src/main/resources/enoughvisuals.mixins.json"));
        } catch (IOException exception) {
            throw new AssertionError("Mixin config is required for tooltip styling", exception);
        }
        assertTrue(mixinConfig.contains("minecraft.client.gui.tooltip.TooltipRenderUtilMixin"),
                "Tooltip styling mixin must be registered, not merely compiled");
    }

    @Test
    void optimizationNeverRaisesRenderDistanceAboveThePlayersOriginalValue() throws IOException {
        String source = Files.readString(JAVA.resolve(
                "systems/modules/modules/utils/Optimization.java"));
        assertTrue(source.contains("int viewDistance = capRenderDistance(")
                        && source.contains("mc.options.renderDistance().get(), chunkDistance.get().intValue()"),
                "The cap must use the current render distance, not the original snapshot");
        assertFalse(source.contains("baselineViewDistance = originalViewDistance"),
                "A stale original value must not raise a render distance the player lowered while Optimization is active");
        assertTrue(source.contains("capRenderDistance("),
                "Optimization must only lower render distance, never increase the user's chosen value");
        assertTrue(source.contains("не повышает значение, выставленное игроком"),
                "The setting description must explain its upper-bound behavior");
    }


    @Test
    void optimizationNeverCapturesOrRestoresPlayerOwnedFpsAndVsyncSettings() throws IOException {
        String source = Files.readString(JAVA.resolve(
                "systems/modules/modules/utils/Optimization.java"));
        assertFalse(source.contains("originalMaxFps"),
                "FPS limit is not changed by Optimization and must not be restored from a stale snapshot");
        assertFalse(source.contains("originalVsync"),
                "VSync is not changed by Optimization and must not be restored from a stale snapshot");
        assertFalse(source.contains("framerateLimit().set("),
                "Optimization must leave the player's frame-rate limit untouched");
        assertFalse(source.contains("enableVsync().set("),
                "Optimization must leave the player's VSync setting untouched");
    }


    @Test
    void optimizationOnlySnapshotsMinecraftOptionsWhileItsSettingToggleIsEnabled() throws IOException {
        String source = Files.readString(JAVA.resolve(
                "systems/modules/modules/utils/Optimization.java"));
        int enable = source.indexOf("protected void onEnable()");
        int apply = source.indexOf("private void applyMinecraftSettings()");
        int earlyReturn = source.indexOf("if (!minecraftSettings.get() || mc.options == null) return;", apply);
        int capture = source.indexOf("captureOriginalOptions();", apply);

        assertTrue(enable >= 0 && apply > enable, "Optimization lifecycle methods must remain present");
        assertTrue(source.substring(enable, apply).contains(
                        "if (minecraftSettings.get()) captureOriginalOptions();"),
                "Enabling Optimization with Minecraft settings disabled must not snapshot player options");
        assertTrue(earlyReturn > apply && capture > earlyReturn,
                "Periodic updates must return before recapturing options when the setting toggle is disabled");
    }


    @Test
    void optimizationOnlySnapshotsFastGraphicsOptionsWhileFastGraphicsIsEnabled() throws IOException {
        String source = Files.readString(JAVA.resolve(
                "systems/modules/modules/utils/Optimization.java"));
        int capture = source.indexOf("private void captureOriginalOptions()");
        int fastGuard = source.indexOf("if (fastGraphics.get())", capture);
        int originalAo = source.indexOf("originalAo == null", capture);
        int restore = source.indexOf("private void restoreFastGraphicsSettings()");
        int clearSnapshots = source.indexOf("originalPresetOptions.clear();", restore);
        int resetPreset = source.indexOf("originalGraphicsPreset = null;", clearSnapshots);
        int resetAo = source.indexOf("originalAo = null;", clearSnapshots);

        assertTrue(capture >= 0 && fastGuard > capture && originalAo > fastGuard,
                "FAST-only options must be captured only while Fast Graphics owns them");
        assertTrue(restore >= 0 && clearSnapshots > restore && resetPreset > clearSnapshots && resetAo > resetPreset,
                "Fast Graphics snapshots must be cleared immediately after restoring them");
    }


    @Test
    void optimizationOnlySnapshotsParticleModeWhileMinimumParticlesIsEnabled() throws IOException {
        String source = Files.readString(JAVA.resolve(
                "systems/modules/modules/utils/Optimization.java"));
        int capture = source.indexOf("private void captureOriginalOptions()");
        int particleSnapshot = source.indexOf(
                "if (minimalParticles.get() && originalParticlesMode == null)", capture);
        int particleHandler = source.indexOf("minimalParticles.onChange");
        int particleRestore = source.indexOf("mc.options.particles().set(originalParticlesMode)", particleHandler);
        int snapshotClear = source.indexOf("originalParticlesMode = null;", particleHandler);
        int nextSetting = source.indexOf("chunkDistance.onChange", particleHandler);

        assertTrue(capture >= 0 && particleSnapshot > capture,
                "Particle mode must only be snapshotted while Minimum Particles owns the setting");
        assertTrue(particleHandler >= 0 && particleRestore > particleHandler
                        && snapshotClear > particleRestore && snapshotClear < nextSetting,
                "Disabling Minimum Particles must restore and immediately release its snapshot");
    }

    @Test
    void pushWorkflowBuildsTheActualHeadCommit() throws IOException {
        String workflow = Files.readString(Path.of(".github/workflows/port-26.3-compile.yml"));
        assertTrue(workflow.contains("github.event.pull_request.head.sha || github.sha"),
                "Push builds must checkout github.sha rather than the fixed base branch");
        assertFalse(workflow.contains("|| 'port/mc-26.3'"),
                "A push event must not silently compile the base branch instead of its own commit");
    }

    @Test
    void liquidGlassButtonsReuseThePanelFilmAndRimInsteadOfDrawingDuplicateLayers() throws IOException {
        String source = Files.readString(JAVA.resolve("utils/render/blur/GlassUtil.java"));
        int start = source.indexOf("public static void drawLiquidGlassButton(");
        int end = source.indexOf("private static void drawRoundedLayer", start);
        assertTrue(start >= 0 && end > start, "Liquid-glass button renderer must remain present");
        String button = source.substring(start, end);
        assertEquals(1, button.split("drawLiquidGlassPanel\\(", -1).length - 1,
                "The button must reuse one shared glass panel material pass");
        assertTrue(button.split("drawRoundedLayer\\(", -1).length - 1 <= 2,
                "The button must not redraw the panel's pearl film or metal rim");
    }
    @Test
    void customCrosshairUsesASmootherDefaultStroke() throws IOException {
        String source = Files.readString(JAVA.resolve(
                "systems/modules/modules/visual/Crosshair.java"));
        assertTrue(source.contains("\"cross_thickness\", \"Толщина лучей\", 1.5"),
                "A 1.5px default avoids a fragile one-pixel raster line");
        assertTrue(source.contains("crossOutlineWidth"));
    }

    @Test
    void tooltipDoesNotBlurTheWholeGameOnHover() throws IOException {
        String source = Files.readString(JAVA.resolve(
                "mixins/minecraft/client/gui/tooltip/TooltipRenderUtilMixin.java"));
        assertFalse(source.contains("requestBackdropBlur"),
                "Tooltips must not request the shared full-screen blur stage");
        assertTrue(source.contains("drawLiquidGlassPanel"),
                "Tooltips still use their own translucent glass plate");
    }

    @Test
    void liquidGlassUsesAnOceanTintAndVisiblePearlFilm() throws IOException {
        String source = Files.readString(JAVA.resolve("utils/render/blur/GlassUtil.java"));
        assertTrue(source.contains("0xFF071A2A"));
        assertTrue(source.contains("iridescence * surfaceAlpha * 0.46f"));
        assertTrue(source.contains("0xFF67DDF5"));
        assertTrue(source.contains("0xFFB5A0FF"));
        assertTrue(source.contains("drawLiquidGlassButton"),
                "The material upgrade must preserve the shared optimized button renderer");
    }

    @Test
    void chinaHatUsesItsCustomShaderAnd26_3GlobalUniformsInBothPasses() throws IOException {
        String pipeline = Files.readString(JAVA.resolve("port/ChinaHatRenderLayer.java"));
        String vertex = Files.readString(Path.of(
                "src/main/resources/assets/enoughfx/shaders/core/chinahat.vsh"));
        String fragment = Files.readString(Path.of(
                "src/main/resources/assets/enoughfx/shaders/core/chinahat.fsh"));

        assertTrue(pipeline.contains("withVertexShader(CHINA_HAT_SHADER)"));
        assertTrue(pipeline.contains("withFragmentShader(CHINA_HAT_SHADER)"));
        assertTrue(pipeline.contains("withBindGroupLayout(BindGroupLayouts.GLOBALS)"));
        assertTrue(vertex.contains("#include <minecraft:dynamictransforms.glsl>"));
        assertTrue(vertex.contains("#include <minecraft:projection.glsl>"));
        assertTrue(vertex.contains("layout(location = 5) in vec3 Normal;"));
        assertTrue(fragment.contains("#include <minecraft:dynamictransforms.glsl>"));
        assertTrue(fragment.contains("#include <minecraft:globals.glsl>"));
        assertTrue(fragment.contains("float time = GameTime;"));
        assertTrue(fragment.contains("* ColorModulator"));
    }

}
