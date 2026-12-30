package fun.enoughvisuals.utils.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fun.enoughvisuals.systems.modules.modules.visual.ShaderHands;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Deferred 26.3 first-person hand accents. The old implementation sampled the
 * hand/item framebuffer; this safe port submits camera-facing highlights and
 * glass/neon accents near the first-person hand anchors instead.
 */
public final class ShaderHandsRenderer {
    private static final Identifier GLOW_TEXTURE =
            Identifier.fromNamespaceAndPath("enough", "textures/particles/glow.png");

    private ShaderHandsRenderer() {
    }

    /** Legacy hook retained for callers from older UI code. */
    public static void beginHudFrame() {
    }

    public static void captureBeforeHands() {
    }

    public static void captureAfterHands() {
    }

    public static void render(net.minecraft.client.gui.GuiGraphicsExtractor context) {
        // Screen-space mask blur is not part of the 26.3 GUI extraction stage.
    }

    public static void renderDirect() {
    }

    /** Submit hand accents near both first-person hand anchors. */
    public static void renderInWorld(LevelRenderContext context) {
        ShaderHands module = ShaderHands.active();
        Minecraft client = Minecraft.getInstance();
        if (module == null || client.player == null || client.level == null
                || context == null || context.poseStack() == null || context.submitNodeCollector() == null) return;

        Camera camera = client.gameRenderer.mainCamera();
        Vec3 cameraPosition = camera.position();
        Quaternionf rotation = new Quaternionf(camera.rotation());
        Vector3f forward = new Vector3f(0, 0, -1).rotate(rotation);
        Vector3f right = new Vector3f(1, 0, 0).rotate(rotation);
        Vector3f up = new Vector3f(0, 1, 0).rotate(rotation);
        // Stars is the largest mode: 22 particles per hand, four vertices each.
        List<GlowVertex> glow = new ArrayList<>(176);
        // Glass: one quad plus four border quads per hand.
        List<ColorVertex> glass = new ArrayList<>(40);
        float animation = (float) (System.nanoTime() / 1_000_000_000.0);
        int color = module.color.get();
        int alpha = Math.round(230.0f * (module.isWebMode()
                ? module.webOpacity.get().floatValue() : module.glowStrength.get().floatValue()));
        alpha = Mth.clamp(alpha, 12, 245);

        for (int hand = 0; hand < 2; hand++) {
            float side = hand == 0 ? -1.0f : 1.0f;
            Vector3f anchor = new Vector3f(forward).mul(0.58f)
                    .add(new Vector3f(right).mul(side * 0.34f))
                    .add(new Vector3f(up).mul(-0.30f));
            Vector3f world = new Vector3f((float) cameraPosition.x, (float) cameraPosition.y,
                    (float) cameraPosition.z).add(anchor);

            if (module.isGlassMode()) {
                appendGlass(glass, world, right, up, module.glassColor.get(),
                        module.glassZoom.get().floatValue(), hand == 0 ? 0.94f : 1.0f);
                appendParticles(glow, world, right, up, color, alpha, animation, hand, 6, .18f);
            } else if (module.isWebMode()) {
                appendParticles(glow, world, right, up, color,
                        Math.round(255.0f * module.webOpacity.get().floatValue()),
                        animation * (0.8f + module.webGlow.get().floatValue() * .25f),
                        hand, 18, .24f);
            } else {
                int count = switch (module.mode.get()) {
                    case "Aurora" -> 16;
                    case "Stars" -> 22;
                    case "Caustic" -> 18;
                    case "Clouds" -> 14;
                    default -> 12;
                };
                appendParticles(glow, world, right, up, color, alpha,
                        animation * (0.55f + module.glowStrength.get().floatValue()),
                        hand, count, module.mode.get().equals("Clouds") ? .29f : .20f);
            }
        }

        PoseStack poseStack = context.poseStack();
        SubmitNodeCollector collector = context.submitNodeCollector();
        if (!glass.isEmpty()) {
            // These per-frame lists are no longer mutated after submission.
            collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(),
                    (pose, buffer) -> emitColors(pose.pose(), buffer, glass));
        }
        if (!glow.isEmpty()) {
            collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(GLOW_TEXTURE),
                    (pose, buffer) -> emitGlow(pose.pose(), buffer, glow));
        }
    }

    private static void appendGlass(List<ColorVertex> out, Vector3f center,
                                    Vector3f right, Vector3f up, int tint,
                                    float zoom, float glowStrength) {
        float halfWidth = .15f + Mth.clamp(zoom, 0.0f, 10.0f) * .008f;
        float halfHeight = .21f + Mth.clamp(zoom, 0.0f, 10.0f) * .006f;
        int alpha = (tint >>> 24) & 255;
        int a = Math.round(alpha * .62f);
        int color = (a << 24) | (tint & 0x00FFFFFF);
        Vector3f p0 = point(center, right, up, -halfWidth, -halfHeight);
        Vector3f p1 = point(center, right, up, halfWidth, -halfHeight);
        Vector3f p2 = point(center, right, up, halfWidth, halfHeight);
        Vector3f p3 = point(center, right, up, -halfWidth, halfHeight);
        quad(out,p0,p1,p2,p3,color);

        int border = Math.round(255.0f * Mth.clamp(glowStrength, .1f, 1.0f));
        int edge = (border << 24) | 0x00A8E8FF;
        Vector3f normal = new Vector3f(right).cross(up).normalize();
        addLineQuad(out,p0,p1,normal,.008f,edge);
        addLineQuad(out,p1,p2,normal,.008f,edge);
        addLineQuad(out,p2,p3,normal,.008f,edge);
        addLineQuad(out,p3,p0,normal,.008f,edge);
    }

    private static void addLineQuad(List<ColorVertex> out, Vector3f a, Vector3f b,
                                    Vector3f normal, float width, int color) {
        Vector3f side = new Vector3f(b).sub(a).cross(normal).normalize().mul(width);
        quad(out,new Vector3f(a).sub(side),new Vector3f(b).sub(side),
                new Vector3f(b).add(side),new Vector3f(a).add(side),color);
    }

    private static void appendParticles(List<GlowVertex> out, Vector3f center,
                                        Vector3f right, Vector3f up,
                                        int color, int alpha, float phase,
                                        int hand, int count, float radius) {
        float r = Mth.clamp(radius, .08f, .4f);
        for (int i = 0; i < count; i++) {
            float t = i / (float) count;
            float angle = phase * .8f + t * (float) (Math.PI * 2.0) + hand * .27f;
            float orbit = r * (.58f + .42f * (float) Math.sin(phase * .7f + i * 1.37f));
            float x = (float) Math.cos(angle) * orbit;
            float y = (float) Math.sin(angle * 1.19f) * orbit;
            float px = center.x + right.x * x + up.x * y;
            float py = center.y + right.y * x + up.y * y;
            float pz = center.z + right.z * x + up.z * y;
            float size = .025f + .035f * (0.5f + .5f * (float) Math.sin(phase + i));
            int a = Mth.clamp(Math.round(alpha * (.5f + .5f * (float) Math.sin(phase * 1.4f + i))), 8, 255);
            int rC=(color>>16)&255, gC=(color>>8)&255, bC=color&255;
            billboard(out,px,py,pz,right,up,size,rC,gC,bC,a);
        }
    }

    private static Vector3f point(Vector3f center, Vector3f right, Vector3f up, float x, float y) {
        return new Vector3f(center).add(new Vector3f(right).mul(x)).add(new Vector3f(up).mul(y));
    }

    private static void billboard(List<GlowVertex> out,
                                  float cx, float cy, float cz,
                                  Vector3f right, Vector3f up, float size,
                                  int r, int g, int b, int a) {
        float rx = right.x * size, ry = right.y * size, rz = right.z * size;
        float ux = up.x * size, uy = up.y * size, uz = up.z * size;
        out.add(new GlowVertex(cx - rx - ux, cy - ry - uy, cz - rz - uz, 0, 1, r, g, b, a));
        out.add(new GlowVertex(cx + rx - ux, cy + ry - uy, cz + rz - uz, 1, 1, r, g, b, a));
        out.add(new GlowVertex(cx + rx + ux, cy + ry + uy, cz + rz + uz, 1, 0, r, g, b, a));
        out.add(new GlowVertex(cx - rx + ux, cy - ry + uy, cz - rz + uz, 0, 0, r, g, b, a));
    }

    private static void quad(List<ColorVertex> out, Vector3f p0, Vector3f p1,
                             Vector3f p2, Vector3f p3, int color) {
        out.add(new ColorVertex(p0.x,p0.y,p0.z,color));
        out.add(new ColorVertex(p1.x,p1.y,p1.z,color));
        out.add(new ColorVertex(p2.x,p2.y,p2.z,color));
        out.add(new ColorVertex(p3.x,p3.y,p3.z,color));
    }

    private static void emitColors(Matrix4f matrix, VertexConsumer buffer, List<ColorVertex> vertices) {
        for (ColorVertex v : vertices) buffer.addVertex(matrix,v.x,v.y,v.z).setColor(v.color);
    }

    private static void emitGlow(Matrix4f matrix, VertexConsumer buffer, List<GlowVertex> vertices) {
        for (GlowVertex v : vertices) {
            buffer.addVertex(matrix,v.x,v.y,v.z).setUv(v.u,v.v)
                    .setColor(v.red,v.green,v.blue,v.alpha)
                    .setUv1(0,0).setUv2(0xF000,0xF000).setNormal(0,1,0);
        }
    }

    public static void reset() {
        // Geometry is frame-local; there is no retained render state to clear.
    }

    private record GlowVertex(float x,float y,float z,float u,float v,int red,int green,int blue,int alpha) { }
    private record ColorVertex(float x,float y,float z,int color) { }
}
