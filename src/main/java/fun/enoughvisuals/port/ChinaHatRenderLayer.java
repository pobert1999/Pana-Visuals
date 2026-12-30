package fun.enoughvisuals.port;

import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

/**
 * Two independent deferred passes for the China Hat.
 *
 * The 1.21.4 implementation had a translucent shell/rim pass and a separate
 * additive corona pass. Combining both geometries into one entityTranslucent
 * submission in the 26.3 port removed the additive rim and changed the
 * translucent sorting. These pipelines restore that separation while keeping
 * culling disabled and the secondary pass depth-tested but depth-write-free.
 */
public final class ChinaHatRenderLayer {
    private static final Identifier CHINA_HAT_SHADER = Identifier.fromNamespaceAndPath(
            "enoughfx", "core/chinahat");

    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(
            "minecraft", "textures/misc/white.png");

    private static final RenderPipeline SHELL_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET)
                    .withLocation(id("pipeline/chinahat_shell"))
                    .withVertexShader(CHINA_HAT_SHADER)
                    .withFragmentShader(CHINA_HAT_SHADER)
                    .withBindGroupLayout(BindGroupLayouts.GLOBALS)
                    .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                    .withCull(false)
                    .build());

    private static final RenderPipeline CORONA_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET)
                    .withLocation(id("pipeline/chinahat_corona"))
                    .withVertexShader(CHINA_HAT_SHADER)
                    .withFragmentShader(CHINA_HAT_SHADER)
                    .withBindGroupLayout(BindGroupLayouts.GLOBALS)
                    .withColorTargetState(new ColorTargetState(BlendFunction.ADDITIVE))
                    .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
                    .withCull(false)
                    .build());

    private static final RenderType RENDER_LAYER = RenderType.create(
            "enoughvisuals:chinahat_shell",
            RenderSetup.builder(SHELL_PIPELINE)
                    .withTexture("Sampler0", TEXTURE)
                    .useLightmap()
                    .useOverlay()
                    .sortOnUpload()
                    .createRenderSetup());

    private static final RenderType RENDER_LAYER_2 = RenderType.create(
            "enoughvisuals:chinahat_corona",
            RenderSetup.builder(CORONA_PIPELINE)
                    .withTexture("Sampler0", TEXTURE)
                    .useLightmap()
                    .useOverlay()
                    .sortOnUpload()
                    .createRenderSetup());

    private ChinaHatRenderLayer() {
    }

    /** Forces pipeline registration before Minecraft compiles render pipelines. */
    public static void initialize() {
        // Calling this method initializes the static pipeline fields.
    }

    public static void invoke() {
        initialize();
    }

    public static RenderType getRENDER_LAYER() {
        return RENDER_LAYER;
    }

    public static RenderType getRENDER_LAYER_2() {
        return RENDER_LAYER_2;
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("enoughvisuals", path);
    }
}
