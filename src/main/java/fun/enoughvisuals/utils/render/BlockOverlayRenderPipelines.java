package fun.enoughvisuals.utils.render;

import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.oit.OitPipelineSet;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * RenderPearl pipelines used by Block Overlay's textured shader mode.
 *
 * The visible and through-walls variants share Minecraft's entity/line
 * snippets and the same vertex contract. The latter disables depth testing
 * in both the regular and OIT render paths.
 */
public final class BlockOverlayRenderPipelines {
    private static final Identifier FRAGMENT_SHADER =
            Identifier.fromNamespaceAndPath("enoughvisuals", "core/block_overlay");

    private static final RenderPipeline DEPTH_CHECKED_PIPELINE =
            createEntityPipeline("pipeline/block_overlay", false);

    private static final RenderPipeline THROUGH_WALL_PIPELINE =
            createEntityPipeline("pipeline/block_overlay_through_walls", true);

    private static final OitPipelineSet DEPTH_CHECKED_OIT =
            registerEntityOit("block_overlay", false);

    private static final OitPipelineSet THROUGH_WALL_OIT =
            registerEntityOit("block_overlay_through_walls", true);

    private static final RenderPipeline THROUGH_WALL_OUTLINE_PIPELINE =
            RenderPipelines.register(RenderPipeline.builder(RenderPipelines.LINES_SNIPPET)
                    .withLocation(id("pipeline/block_overlay_outline_through_walls"))
                    .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                    .withDepthStencilState(Optional.empty())
                    .build());

    private static final OitPipelineSet THROUGH_WALL_OUTLINE_OIT =
            RenderPipelines.register(OitPipelineSet.builder(
                            "block_overlay_outline_through_walls",
                            RenderPipeline.builder(RenderPipelines.OIT_LINES_SNIPPET))
                    .withoutDepthTest()
                    .build());

    private static final RenderType THROUGH_WALL_OUTLINE =
            RenderType.create("enoughvisuals:block_overlay_outline_through_walls",
                    RenderSetup.builder(THROUGH_WALL_OUTLINE_PIPELINE)
                            .setOitPipelines(THROUGH_WALL_OUTLINE_OIT)
                            .createRenderSetup());

    private static final Map<Identifier, RenderType> DEPTH_CHECKED_TYPES = new HashMap<>();
    private static final Map<Identifier, RenderType> THROUGH_WALL_TYPES = new HashMap<>();

    private BlockOverlayRenderPipelines() {
    }

    /**
     * Forces static registration during the client mod initializer, before the
     * renderer starts compiling its pipeline registry.
     */
    public static void initialize() {
        // Intentionally empty. Calling this method initializes the class.
    }

    public static RenderType shader(Identifier texture, boolean throughWalls) {
        Map<Identifier, RenderType> cache = throughWalls
                ? THROUGH_WALL_TYPES
                : DEPTH_CHECKED_TYPES;
        return cache.computeIfAbsent(texture, key -> createShaderType(key, throughWalls));
    }

    public static RenderType outline(boolean throughWalls) {
        return throughWalls ? THROUGH_WALL_OUTLINE : RenderTypes.linesTranslucentNoDepthWrite();
    }

    private static RenderPipeline createEntityPipeline(String path, boolean throughWalls) {
        RenderPipeline.Builder builder = RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET)
                .withLocation(id(path))
                .withShaderDefine("ALPHA_CUTOUT", 0.1F)
                .withShaderDefine("PER_FACE_LIGHTING")
                .withBindGroupLayout(BindGroupLayouts.SAMPLER1)
                .withFragmentShader(FRAGMENT_SHADER)
                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                .withCull(false);
        if (throughWalls) {
            builder.withDepthStencilState(Optional.empty());
        }
        return RenderPipelines.register(builder.build());
    }

    private static OitPipelineSet registerEntityOit(String suffix, boolean throughWalls) {
        OitPipelineSet.Builder builder = OitPipelineSet.builder(
                        suffix,
                        RenderPipeline.builder(RenderPipelines.OIT_ENTITY_SNIPPET)
                                .withFragmentShader(FRAGMENT_SHADER)
                                .withCull(false))
                .withAccumulateModifier(accumulate -> accumulate
                        .withShaderDefine("PER_FACE_LIGHTING")
                        .withBindGroupLayout(BindGroupLayouts.SAMPLER1)
                        .withBindGroupLayout(BindGroupLayouts.SAMPLER2));
        if (throughWalls) {
            builder.withoutDepthTest();
        }
        return RenderPipelines.register(builder.build());
    }

    private static RenderType createShaderType(Identifier texture, boolean throughWalls) {
        RenderPipeline pipeline = throughWalls ? THROUGH_WALL_PIPELINE : DEPTH_CHECKED_PIPELINE;
        OitPipelineSet oit = throughWalls ? THROUGH_WALL_OIT : DEPTH_CHECKED_OIT;
        String suffix = throughWalls ? "through_walls/" : "depth_checked/";

        RenderSetup setup = RenderSetup.builder(pipeline)
                .withTexture("Sampler0", texture)
                .useLightmap()
                .useOverlay()
                .sortOnUpload()
                .setOitPipelines(oit)
                .createRenderSetup();
        return RenderType.create("enoughvisuals:block_overlay/" + suffix + texture, setup);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("enoughvisuals", path);
    }
}
