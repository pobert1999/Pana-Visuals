package fun.enoughvisuals.systems.modules.modules.visual;

import fun.enoughvisuals.systems.modules.Module;
import fun.enoughvisuals.systems.modules.api.Category;
import fun.enoughvisuals.systems.modules.api.Register;
import fun.enoughvisuals.systems.modules.settings.ColorSetting;
import fun.enoughvisuals.systems.modules.settings.SliderSetting;
import fun.enoughvisuals.utils.render.RenderUtil;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

@Register(name = "Jump Effect", id = "jump_effect", description = "Wave over blocks when you jump", category = Category.VISUAL)
public class JumpEffect extends Module {

    private static final float SHAPE_OFFSET = 0.003f;
    private static final float BAND_WIDTH = 2.5f;
    private static final int MAX_RENDERED_PER_FRAME = 6000;

    private static JumpEffect INSTANCE;

    public final SliderSetting radius = add(new SliderSetting("Radius", "radius", "Wave radius", 5.0, 5.0, 100.0, 1.0));
    public final SliderSetting speed = add(new SliderSetting("Speed", "speed", "Animation duration in ms", 800.0, 300.0, 2000.0, 10.0, "ms"));
    public final ColorSetting color1 = add(new ColorSetting("Color 1", "color_1", "First wave color", 0xFF64C8FF));
    public final ColorSetting color2 = add(new ColorSetting("Color 2", "color_2", "Second wave color", 0xFFFF64C8));

    private final List<WaveEffect> waveEffects = new ArrayList<>();
    private final VertexBuffer fillVertices = new VertexBuffer(16_384);
    private final VertexBuffer lineVertices = new VertexBuffer(8_192);

    public JumpEffect() {
        INSTANCE = this;
    }

    public static void renderInWorld(LevelRenderContext context) {
        if (INSTANCE == null || !INSTANCE.isEnabled() || context == null) return;
        if (mc.player == null || mc.level == null) return;
        INSTANCE.render(context);
    }

    public static void onLocalPlayerJump() {
        if (INSTANCE == null || !INSTANCE.isEnabled()) return;
        if (mc.player == null || mc.level == null) return;

        BlockPos pos = mc.player.blockPosition().below().immutable();
        INSTANCE.waveEffects.add(INSTANCE.new WaveEffect(
                pos,
                System.currentTimeMillis(),
                INSTANCE.speed.get().longValue(),
                INSTANCE.radius.get()
        ));
    }

    @Override
    protected void onDisable() {
        waveEffects.clear();
    }

    @Override
    public void onTick() {
        if (!isInGame()) {
            waveEffects.clear();
            return;
        }
        waveEffects.removeIf(WaveEffect::isExpired);
    }

    private void render(LevelRenderContext context) {
        if (waveEffects.isEmpty()) return;

        PoseStack poseStack = context.poseStack();
        SubmitNodeCollector collector = context.submitNodeCollector();
        if (poseStack == null || collector == null) return;

        Vec3 camera = mc.gameRenderer.mainCamera().position();
        fillVertices.clear();
        lineVertices.clear();

        Iterator<WaveEffect> iterator = waveEffects.iterator();
        while (iterator.hasNext()) {
            WaveEffect wave = iterator.next();
            if (wave.isExpired()) {
                iterator.remove();
                continue;
            }
            wave.render(camera, fillVertices, lineVertices);
        }

        if (!fillVertices.isEmpty()) {
            float[] snapshot = fillVertices.snapshot();
            collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(),
                    (pose, vertexConsumer) -> emitVertices(vertexConsumer, pose.pose(), snapshot));
        }
        if (!lineVertices.isEmpty()) {
            float[] snapshot = lineVertices.snapshot();
            collector.submitCustomGeometry(poseStack, RenderTypes.linesTranslucentNoDepthWrite(),
                    (pose, vertexConsumer) -> emitLineVertices(vertexConsumer, pose.pose(), snapshot));
        }
    }

    private static void emitVertices(VertexConsumer consumer, org.joml.Matrix4f matrix,
                                     float[] vertices) {
        for (int i = 0; i < vertices.length; i += VertexBuffer.STRIDE) {
            consumer.addVertex(matrix, vertices[i], vertices[i + 1], vertices[i + 2])
                    .setColor(vertices[i + 3], vertices[i + 4], vertices[i + 5], vertices[i + 6]);
        }
    }

    private static void emitLineVertices(VertexConsumer consumer, org.joml.Matrix4f matrix,
                                         float[] vertices) {
        for (int i = 0; i < vertices.length; i += VertexBuffer.STRIDE) {
            consumer.addVertex(matrix, vertices[i], vertices[i + 1], vertices[i + 2])
                    .setColor(vertices[i + 3], vertices[i + 4], vertices[i + 5], vertices[i + 6])
                    .setNormal(0.0f, 1.0f, 0.0f)
                    .setLineWidth(1.5f);
        }
    }

    /** Reused CPU vertex storage; each deferred node captures one compact primitive snapshot. */
    private static final class VertexBuffer {
        private static final int STRIDE = 7;
        private float[] data;
        private int size;

        private VertexBuffer(int initialVertices) {
            data = new float[Math.max(STRIDE, initialVertices * STRIDE)];
        }

        private boolean isEmpty() { return size == 0; }
        private void clear() { size = 0; }

        private void add(float x, float y, float z,
                         float red, float green, float blue, float alpha) {
            ensureCapacity(size + STRIDE);
            data[size++] = x;
            data[size++] = y;
            data[size++] = z;
            data[size++] = red;
            data[size++] = green;
            data[size++] = blue;
            data[size++] = alpha;
        }

        private void ensureCapacity(int required) {
            if (required <= data.length) return;
            data = java.util.Arrays.copyOf(data, Math.max(required, data.length + (data.length >> 1)));
        }

        private float[] snapshot() {
            return java.util.Arrays.copyOf(data, size);
        }
    }


    private final class WaveEffect {
        private final BlockPos centerPos;
        private final long startTime;
        private final long durationMs;
        private final double maxRadius;
        private final int searchRadius;

        private WaveEffect(BlockPos centerPos, long startTime, long durationMs, double maxRadius) {
            this.centerPos = centerPos;
            this.startTime = startTime;
            this.durationMs = Math.max(1L, durationMs);
            this.maxRadius = maxRadius;
            this.searchRadius = (int) Math.ceil(maxRadius);
        }

        private boolean isExpired() {
            return System.currentTimeMillis() - startTime > durationMs;
        }

        private void render(Vec3 camera, VertexBuffer fillVertices, VertexBuffer lineVertices) {
            long elapsed = System.currentTimeMillis() - startTime;
            float progress = Math.min(1.0f, Math.max(0.0f, elapsed / (float) durationMs));
            float currentRadius = easeOutCubic(progress) * (float) maxRadius;
            float globalAlpha = progress < 0.15f
                    ? progress / 0.15f
                    : progress >= 0.75f ? 1.0f - easeInCubic((progress - 0.75f) / 0.25f) : 1.0f;

            int rendered = 0;
            float outerRadius = currentRadius + 0.5f;
            float innerRadius = Math.max(0.0f, currentRadius - BAND_WIDTH);
            double outerSquared = outerRadius * outerRadius;
            double innerSquared = innerRadius * innerRadius;
            int maxOffset = Math.min(searchRadius, (int) Math.ceil(outerRadius));

            // Visit only integer block coordinates inside the narrow annulus.
            // The former square scan performed O(radius^2) distance checks per
            // frame even though only a 2.5-block-wide ring was ever rendered.
            for (int x = -maxOffset; x <= maxOffset && rendered < MAX_RENDERED_PER_FRAME; x++) {
                double xSquared = (double) x * x;
                if (xSquared > outerSquared) continue;
                int outerZ = (int) Math.floor(Math.sqrt(outerSquared - xSquared));
                if (xSquared >= innerSquared) {
                    rendered += renderZRange(x, -outerZ, outerZ, currentRadius,
                            progress, globalAlpha, camera, fillVertices, lineVertices,
                            MAX_RENDERED_PER_FRAME - rendered);
                } else {
                    int innerZ = (int) Math.floor(Math.sqrt(innerSquared - xSquared)) + 1;
                    if (innerZ > outerZ) continue;
                    rendered += renderZRange(x, -outerZ, -innerZ, currentRadius,
                            progress, globalAlpha, camera, fillVertices, lineVertices,
                            MAX_RENDERED_PER_FRAME - rendered);
                    if (rendered < MAX_RENDERED_PER_FRAME) {
                        rendered += renderZRange(x, innerZ, outerZ, currentRadius,
                                progress, globalAlpha, camera, fillVertices, lineVertices,
                                MAX_RENDERED_PER_FRAME - rendered);
                    }
                }
            }
        }

        private int renderZRange(int x, int minZ, int maxZ, float currentRadius,
                                 float progress, float globalAlpha, Vec3 camera,
                                 VertexBuffer fillVertices, VertexBuffer lineVertices,
                                 int remainingBudget) {
            if (minZ > maxZ || remainingBudget <= 0) return 0;
            int rendered = 0;
            for (int z = minZ; z <= maxZ && rendered < remainingBudget; z++) {
                double distance = Math.sqrt((double) x * x + (double) z * z);
                BlockPos blockPos = centerPos.offset(x, 0, z);
                BlockState state = mc.level.getBlockState(blockPos);
                if (state.isAir()) continue;

                VoxelShape shape = state.getShape(mc.level, blockPos, CollisionContext.of(mc.player));
                if (shape.isEmpty()) continue;

                float waveProgress = (float) (distance / Math.max(0.001, maxRadius));
                float localAlpha = 1.0f - Math.abs((float) distance - currentRadius) / BAND_WIDTH;
                localAlpha = Math.max(0.0f, Math.min(1.0f, localAlpha));
                float pulse = (float) Math.sin(progress * Math.PI * 4.0 - waveProgress * 2.0f);
                localAlpha *= 0.5f + ((pulse + 1.0f) * 0.5f) * 0.5f;
                localAlpha *= globalAlpha;
                if (localAlpha <= 0.02f) continue;

                int gradientColor = RenderUtil.lerpColor(color1.get(), color2.get(),
                        (float) (Math.sin((waveProgress - 0.5f) * Math.PI) * 0.5f + 0.5f));
                drawWaveShape(camera, blockPos, shape, fillVertices, lineVertices,
                        RenderUtil.withAlphaInt(gradientColor, (int) (localAlpha * 110.0f)),
                        RenderUtil.withAlphaInt(gradientColor, (int) (localAlpha * 180.0f)));
                rendered++;
            }
            return rendered;
        }

        private float easeOutCubic(float x) {
            return 1.0f - (float) Math.pow(1.0f - x, 3.0f);
        }

        private float easeInCubic(float x) {
            return x * x * x;
        }
    }

    private void drawWaveShape(Vec3 camera, BlockPos pos, VoxelShape shape,
                               VertexBuffer fillVertices, VertexBuffer lineVertices,
                               int fillColor, int outlineColor) {
        float[] fill = rgba(fillColor);
        float[] line = rgba(outlineColor);
        double dx = pos.getX() - camera.x;
        double dy = pos.getY() - camera.y;
        double dz = pos.getZ() - camera.z;

        shape.forAllBoxes((minX, minY, minZ, maxX, maxY, maxZ) -> {
            float x1 = (float) (dx + minX) - SHAPE_OFFSET;
            float y1 = (float) (dy + minY) - SHAPE_OFFSET;
            float z1 = (float) (dz + minZ) - SHAPE_OFFSET;
            float x2 = (float) (dx + maxX) + SHAPE_OFFSET;
            float y2 = (float) (dy + maxY) + SHAPE_OFFSET;
            float z2 = (float) (dz + maxZ) + SHAPE_OFFSET;
            colorBox(fillVertices, x1, y1, z1, x2, y2, z2, fill);
        });
        shape.forAllEdges((x1, y1, z1, x2, y2, z2) ->
                line(lineVertices, dx, dy, dz, x1, y1, z1, x2, y2, z2, line));
    }

    private void colorBox(VertexBuffer buffer, float x1, float y1, float z1,
                          float x2, float y2, float z2, float[] color) {
        colorQuad(buffer, x1, y2, z1, x1, y2, z2, x2, y2, z2, x2, y2, z1, color);
        colorQuad(buffer, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2, color);
        colorQuad(buffer, x1, y1, z1, x1, y2, z1, x2, y2, z1, x2, y1, z1, color);
        colorQuad(buffer, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2, color);
        colorQuad(buffer, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1, color);
        colorQuad(buffer, x2, y1, z1, x2, y2, z1, x2, y2, z2, x2, y1, z2, color);
    }

    private void colorQuad(VertexBuffer buffer,
                           float ax, float ay, float az, float bx, float by, float bz,
                           float cx, float cy, float cz, float dx, float dy, float dz,
                           float[] color) {
        buffer.add(ax, ay, az, color[0], color[1], color[2], color[3]);
        buffer.add(bx, by, bz, color[0], color[1], color[2], color[3]);
        buffer.add(cx, cy, cz, color[0], color[1], color[2], color[3]);
        buffer.add(dx, dy, dz, color[0], color[1], color[2], color[3]);
    }

    private void line(VertexBuffer buffer, double dx, double dy, double dz,
                      double x1, double y1, double z1, double x2, double y2, double z2,
                      float[] color) {
        buffer.add((float) (dx + x1), (float) (dy + y1), (float) (dz + z1),
                color[0], color[1], color[2], color[3]);
        buffer.add((float) (dx + x2), (float) (dy + y2), (float) (dz + z2),
                color[0], color[1], color[2], color[3]);
    }

    private float[] rgba(int color) {
        return new float[]{
                ((color >> 16) & 0xFF) / 255f,
                ((color >> 8) & 0xFF) / 255f,
                (color & 0xFF) / 255f,
                ((color >> 24) & 0xFF) / 255f
        };
    }
}
