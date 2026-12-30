package fun.enoughvisuals.utils.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fun.enoughvisuals.systems.modules.modules.visual.ShaderPlayer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Deferred 26.3 replacement for the old silhouette framebuffer shader.
 *
 * It renders soft, camera-facing glow sprites and animated smoke motes around
 * selected living entities, with an optional thin AABB contour. All geometry
 * is submitted through SubmitNodeCollector; no framebuffer swaps or raw GL.
 */
public final class ShaderEspRenderer {
    private static final int MAX_AURA_TARGETS = 32;
    private static final int MAX_GLOW_VERTICES_PER_TARGET = 160;

    private static final Identifier GLOW_TEXTURE =
            Identifier.fromNamespaceAndPath("enough", "textures/particles/glow.png");

    private ShaderEspRenderer() {
    }

    public static void beginWorldFrame(Object context) {
        // Entity states are collected directly from the client level in 26.3.
    }

    public static void captureLiving(Object... ignored) {
        // No per-entity framebuffer capture is needed by the deferred aura pass.
    }

    public static void renderInWorld(Object value) {
        if (!(value instanceof LevelRenderContext context)) return;
        ShaderPlayer module = ShaderPlayer.active();
        Minecraft client = Minecraft.getInstance();
        if (module == null || client.level == null || client.player == null
                || context.poseStack() == null || context.submitNodeCollector() == null) return;

        ShaderPlayerRenderer.Settings settings = module.settings();
        if (!settings.glow() && !settings.smoke() && !settings.thinOutline()) return;

        Camera camera = client.gameRenderer.mainCamera();
        Vec3 cameraPosition = camera.position();
        double maximumDistance = Math.sqrt(module.distanceSquared());
        AABB searchBounds = client.player.getBoundingBox().inflate(maximumDistance);
        List<LivingEntity> entities = client.level.getEntitiesOfClass(LivingEntity.class, searchBounds);
        // Bound temporary geometry independently of how many mobs happen to
        // be loaded in a farm or a crowded multiplayer area.
        List<GlowVertex> glowVertices = new ArrayList<>(
                MAX_AURA_TARGETS * MAX_GLOW_VERTICES_PER_TARGET);
        List<LineSegment> outlineVertices = new ArrayList<>(MAX_AURA_TARGETS * 12);
        BillboardBasis billboard = billboardBasis(camera);
        long now = System.nanoTime();
        int processedTargets = 0;

        for (LivingEntity entity : entities) {
            if (entity == null || entity.isRemoved() || !entity.isAlive() || entity.isInvisible()) continue;
            if (entity == client.player) {
                if (!module.self()) continue;
            } else if (entity instanceof Player) {
                if (!module.targets.isSelected(ShaderPlayer.PLAYERS)) continue;
            } else if (!module.targets.isSelected(ShaderPlayer.MOBS)) {
                continue;
            }

            double distanceSquared = entity.distanceToSqr(client.player);
            if (distanceSquared > module.distanceSquared()) continue;
            float distanceFade = Mth.clamp(1.0f - (float) Math.sqrt(distanceSquared)
                    / (float) maximumDistance, 0.0f, 1.0f);
            float alpha = Mth.clamp(settings.alpha() * distanceFade, 0.0f, 1.0f);
            if (alpha <= 0.01f) continue;

            AABB box = entity.getBoundingBox();
            appendAura(glowVertices, box, billboard, cameraPosition, settings, alpha, now);
            if (settings.thinOutline()) {
                appendOutline(outlineVertices, box, cameraPosition, settings.primary(), alpha);
            }
            if (++processedTargets >= MAX_AURA_TARGETS) {
                break;
            }
        }

        if (!glowVertices.isEmpty()) {
            List<GlowVertex> submitted = List.copyOf(glowVertices);
            PoseStack poseStack = context.poseStack();
            SubmitNodeCollector collector = context.submitNodeCollector();
            collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(GLOW_TEXTURE),
                    (pose, buffer) -> emitGlow(pose.pose(), buffer, submitted));
        }
        if (!outlineVertices.isEmpty()) {
            List<LineSegment> submitted = List.copyOf(outlineVertices);
            PoseStack poseStack = context.poseStack();
            SubmitNodeCollector collector = context.submitNodeCollector();
            collector.submitCustomGeometry(poseStack, RenderTypes.linesTranslucentNoDepthWrite(),
                    (pose, buffer) -> emitLines(pose.pose(), buffer, submitted));
        }
    }

    private static void appendAura(List<GlowVertex> out, AABB box, BillboardBasis billboard,
                                   Vec3 cameraPosition, ShaderPlayerRenderer.Settings settings,
                                   float entityAlpha, long now) {
        double height = Math.max(0.65, box.maxY - box.minY);
        double width = Math.max(0.35, box.maxX - box.minX);
        double depth = Math.max(0.35, box.maxZ - box.minZ);
        double radius = Math.max(width, depth) * 0.55 + settings.glowStrength() * 0.0045;
        float speed = settings.speed();
        float intensity = Mth.clamp(settings.intensity(), 0.1f, 2.0f);

        if (settings.glow()) {
            int count = 18;
            for (int i = 0; i < count; i++) {
                float t = i / (float) count;
                double angle = now * 0.00000034 * Math.max(0.15f, speed)
                        + t * Math.PI * 2.0;
                double y = box.minY + height * (0.12 + 0.76 * (0.5 + 0.5 * Math.sin(angle * 0.47)));
                double x = (box.minX + box.maxX) * 0.5 + Math.cos(angle) * radius;
                double z = (box.minZ + box.maxZ) * 0.5 + Math.sin(angle) * radius;
                float size = (float) (0.11 + settings.glowStrength() * 0.008);
                float alpha = Mth.clamp(entityAlpha * intensity * 0.70f, 0.0f, 1.0f);
                int color = gradientColor(settings, t);
                appendBillboard(out, billboard, x - cameraPosition.x, y - cameraPosition.y,
                        z - cameraPosition.z, size, color, alpha);
            }
        }

        if (settings.smoke()) {
            int count = 22;
            float phase = (now / 1_000_000_000.0f) * (0.18f + speed * 0.28f);
            for (int i = 0; i < count; i++) {
                float seed = i / (float) count;
                float rise = (seed + phase) % 1.0f;
                double angle = seed * Math.PI * 2.0 + phase * 1.7;
                double spiralRadius = radius * (0.62 + rise * 0.34);
                double x = (box.minX + box.maxX) * 0.5 + Math.cos(angle) * spiralRadius;
                double y = box.minY + height * (0.08 + rise * 0.94);
                double z = (box.minZ + box.maxZ) * 0.5 + Math.sin(angle) * spiralRadius;
                float size = (float) (0.10 + rise * 0.16 + settings.glowStrength() * 0.003);
                float alpha = Mth.clamp(entityAlpha * (1.0f - rise * 0.66f)
                        * intensity * 0.58f, 0.0f, 0.88f);
                int color = gradientColor(settings, rise);
                appendBillboard(out, billboard, x - cameraPosition.x, y - cameraPosition.y,
                        z - cameraPosition.z, size, color, alpha);
            }
        }
    }

    private static void appendBillboard(List<GlowVertex> out, BillboardBasis basis,
                                        double x, double y, double z, float size,
                                        int color, float alpha) {
        // Camera-facing right/up vectors are computed once per world frame.
        // Avoid allocating and rotating four Vector3f instances for each mote.
        float rx = basis.rightX * size;
        float ry = basis.rightY * size;
        float rz = basis.rightZ * size;
        float ux = basis.upX * size;
        float uy = basis.upY * size;
        float uz = basis.upZ * size;
        float px = (float) x;
        float py = (float) y;
        float pz = (float) z;
        int a = Math.round(255.0f * alpha * ((color >>> 24) & 255) / 255.0f);
        int r = (color >>> 16) & 255;
        int g = (color >>> 8) & 255;
        int b = color & 255;

        out.add(new GlowVertex(px - rx - ux, py - ry - uy, pz - rz - uz, 0, 1, r, g, b, a));
        out.add(new GlowVertex(px + rx - ux, py + ry - uy, pz + rz - uz, 1, 1, r, g, b, a));
        out.add(new GlowVertex(px + rx + ux, py + ry + uy, pz + rz + uz, 1, 0, r, g, b, a));
        out.add(new GlowVertex(px - rx + ux, py - ry + uy, pz - rz + uz, 0, 0, r, g, b, a));
    }

    private static BillboardBasis billboardBasis(Camera camera) {
        Quaternionf rotation = camera.rotation();
        Vector3f right = new Vector3f(1.0f, 0.0f, 0.0f).rotate(rotation);
        Vector3f up = new Vector3f(0.0f, 1.0f, 0.0f).rotate(rotation);
        return new BillboardBasis(
                right.x, right.y, right.z,
                up.x, up.y, up.z);
    }

    private static int gradientColor(ShaderPlayerRenderer.Settings settings, float amount) {
        int from = settings.primary();
        int to = settings.gradient() ? settings.secondary() : from;
        float t = Mth.clamp(amount, 0.0f, 1.0f);
        int a = Math.round(((from >>> 24) & 255) * (1.0f - t) + ((to >>> 24) & 255) * t);
        int r = Math.round(((from >>> 16) & 255) * (1.0f - t) + ((to >>> 16) & 255) * t);
        int g = Math.round(((from >>> 8) & 255) * (1.0f - t) + ((to >>> 8) & 255) * t);
        int b = Math.round((from & 255) * (1.0f - t) + (to & 255) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static void appendOutline(List<LineSegment> out, AABB box, Vec3 camera, int color, float alpha) {
        int a = Math.round(((color >>> 24) & 255) * alpha);
        int argb = (a << 24) | (color & 0x00FFFFFF);
        float x1 = (float) (box.minX - camera.x), x2 = (float) (box.maxX - camera.x);
        float y1 = (float) (box.minY - camera.y), y2 = (float) (box.maxY - camera.y);
        float z1 = (float) (box.minZ - camera.z), z2 = (float) (box.maxZ - camera.z);
        line(out, x1,y1,z1, x2,y1,z1,argb); line(out, x2,y1,z1, x2,y1,z2,argb);
        line(out, x2,y1,z2, x1,y1,z2,argb); line(out, x1,y1,z2, x1,y1,z1,argb);
        line(out, x1,y2,z1, x2,y2,z1,argb); line(out, x2,y2,z1, x2,y2,z2,argb);
        line(out, x2,y2,z2, x1,y2,z2,argb); line(out, x1,y2,z2, x1,y2,z1,argb);
        line(out, x1,y1,z1, x1,y2,z1,argb); line(out, x2,y1,z1, x2,y2,z1,argb);
        line(out, x2,y1,z2, x2,y2,z2,argb); line(out, x1,y1,z2, x1,y2,z2,argb);
    }

    private static void line(List<LineSegment> out, float x1, float y1, float z1,
                             float x2, float y2, float z2, int color) {
        out.add(new LineSegment(x1, y1, z1, x2, y2, z2, color));
    }

    private static void emitGlow(Matrix4f matrix, VertexConsumer buffer, List<GlowVertex> vertices) {
        for (GlowVertex vertex : vertices) {
            buffer.addVertex(matrix, vertex.x, vertex.y, vertex.z)
                    .setUv(vertex.u, vertex.v)
                    .setColor(vertex.red, vertex.green, vertex.blue, vertex.alpha)
                    .setUv1(0, 0)
                    .setUv2(0xF000, 0xF000)
                    .setNormal(0.0f, 1.0f, 0.0f);
        }
    }

    private static void emitLines(Matrix4f matrix, VertexConsumer buffer, List<LineSegment> vertices) {
        for (LineSegment vertex : vertices) {
            buffer.addVertex(matrix, vertex.x1, vertex.y1, vertex.z1)
                    .setColor(vertex.color)
                    .setNormal(0.0f, 1.0f, 0.0f)
                    .setLineWidth(1.0f);
            buffer.addVertex(matrix, vertex.x2, vertex.y2, vertex.z2)
                    .setColor(vertex.color)
                    .setNormal(0.0f, 1.0f, 0.0f)
                    .setLineWidth(1.0f);
        }
    }

    public static void reset() {
        // All effects are rebuilt from current entity positions each frame.
    }

    private record GlowVertex(float x, float y, float z, float u, float v,
                              int red, int green, int blue, int alpha) {
    }

    private record LineSegment(float x1, float y1, float z1, float x2, float y2, float z2, int color) {
    }

    private record BillboardBasis(float rightX, float rightY, float rightZ,
                                   float upX, float upY, float upZ) {
    }
}}
