package fun.enoughvisuals.systems.modules.modules.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fun.enoughvisuals.systems.modules.Module;
import fun.enoughvisuals.systems.modules.api.Category;
import fun.enoughvisuals.systems.modules.api.Register;
import fun.enoughvisuals.systems.modules.modules.client.CustomTheme;
import fun.enoughvisuals.systems.modules.settings.BooleanSetting;
import fun.enoughvisuals.systems.modules.settings.ModeSetting;
import fun.enoughvisuals.systems.modules.settings.SliderSetting;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Hit effects for Minecraft 26.3. The old post-process/refraction framebuffer
 * is replaced with short-lived world geometry submitted to RenderPearl.
 */
@Register(name = "Attack Effect", id = "attack_effect",
        description = "Эффект в точке удара", category = Category.VISUAL)
public final class AttackEffect extends Module {
    private static AttackEffect INSTANCE;
    private static final List<HitEffect> EFFECTS = new CopyOnWriteArrayList<>();
    private static final int MAX_EFFECTS = 6;
    private static final int MAX_VERTICES_PER_EFFECT = 900;

    public final ModeSetting mode = add(new ModeSetting("Режим", "mode", "",
            "Торус", "Торус", "Плазма"));
    public final SliderSetting waveRadius = add(new SliderSetting(
            "Радиус волны", "wave_radius", "", 1.8, .1, 3.5, .05));
    public final SliderSetting refraction = add(new SliderSetting(
            "Ширина импульса", "refraction",
            "Толщина спектральной кромки волны; экранное преломление ещё не реализовано", .06, .01, .16, .001));
    public final SliderSetting duration = add(new SliderSetting(
            "Длительность", "duration", "", 420, 200, 1600, 10, "ms"));
    public final BooleanSetting spectral = add(new BooleanSetting(
            "Спектральная дисперсия", "spectral", "", true));
    public final SliderSetting plasmaRadius = add(new SliderSetting(
            "Радиус плазмы", "plasma_radius", "", 1.4, 1, 3, .05));
    public final SliderSetting temperature = add(new SliderSetting(
            "Температура плазмы", "temperature", "", 1, .5, 2, .05));
    public final SliderSetting brightness = add(new SliderSetting(
            "Яркость плазмы", "brightness", "", .8, .3, 1.6, .02));
    public final SliderSetting plasmaDuration = add(new SliderSetting(
            "Длительность плазмы", "plasma_duration", "", 480, 220, 900, 10, "ms"));

    public AttackEffect() {
        INSTANCE = this;
        waveRadius.visibleWhen(() -> mode.is("Торус"));
        refraction.visibleWhen(() -> mode.is("Торус"));
        duration.visibleWhen(() -> mode.is("Торус"));
        spectral.visibleWhen(() -> mode.is("Торус"));
        plasmaRadius.visibleWhen(() -> mode.is("Плазма"));
        temperature.visibleWhen(() -> mode.is("Плазма"));
        brightness.visibleWhen(() -> mode.is("Плазма"));
        plasmaDuration.visibleWhen(() -> mode.is("Плазма"));
    }

    @Override
    protected void onDisable() {
        EFFECTS.clear();
    }

    public static void onAttack(Entity entity) {
        AttackEffect module = INSTANCE;
        Minecraft client = Minecraft.getInstance();
        if (module == null || !module.isEnabled() || entity == null || entity.isInvisible()
                || client.player == null || client.level == null || entity == client.player) return;

        Vec3 eye = client.player.getEyePosition();
        Vec3 view = client.player.getViewVector(1.0f).normalize();
        Vec3 position = entity.getBoundingBox().clip(eye, eye.add(view.scale(9.0)))
                .orElse(entity.getBoundingBox().getCenter());
        if (client.hitResult instanceof EntityHitResult hit && hit.getEntity() == entity) {
            position = hit.getLocation();
        }
        Vec3 direction = position.subtract(eye);
        if (direction.lengthSqr() < 1.0E-6) direction = view;
        else direction = direction.normalize();
        long now = System.currentTimeMillis();
        long lifetime = module.mode.is("Плазма")
                ? Math.round(module.plasmaDuration.get().doubleValue())
                : Math.round(module.duration.get().doubleValue());
        int themeColor = CustomTheme.hudAccent() & 0x00FFFFFF;
        int seed = entity.getId() * 31 + (int) (now & 0x7FFFFFFF);
        EFFECTS.add(new HitEffect(position, direction, now, lifetime, seed, themeColor,
                module.mode.is("Плазма")));
        while (EFFECTS.size() > MAX_EFFECTS) EFFECTS.remove(0);
    }

    /** Compatibility with the previous matrix capture hook. */
    public static void captureWorldMatrices(Matrix4f position, Matrix4f projection) {
    }

    /** Compatibility with older callers. */
    public static void renderInWorld() {
    }

    public static void renderInWorld(LevelRenderContext context) {
        AttackEffect module = INSTANCE;
        Minecraft client = Minecraft.getInstance();
        if (module == null || !module.isEnabled() || context == null
                || context.poseStack() == null || context.submitNodeCollector() == null
                || client.level == null || client.player == null) return;

        long now = System.currentTimeMillis();
        EFFECTS.removeIf(effect -> now - effect.startedAt() >= effect.lifetimeMs());
        if (EFFECTS.isEmpty()) return;

        Vec3 camera = client.gameRenderer.mainCamera().position();
        List<ColorVertex> vertices = new ArrayList<>(EFFECTS.size() * MAX_VERTICES_PER_EFFECT);
        for (HitEffect effect : EFFECTS) {
            float progress = Mth.clamp((now - effect.startedAt()) / (float) effect.lifetimeMs(), 0.0f, 1.0f);
            float fadeIn = Mth.clamp(progress * 7.0f, 0.0f, 1.0f);
            float fadeOut = progress > 0.72f ? (1.0f - progress) / 0.28f : 1.0f;
            float alpha = Mth.clamp(fadeIn * fadeOut, 0.0f, 1.0f);
            if (alpha <= 0.005f) continue;
            if (effect.plasma()) {
                appendPlasma(vertices, effect, camera, progress, alpha, now, module);
            } else {
                appendTorus(vertices, effect, camera, progress, alpha, now, module);
            }
        }
        if (vertices.isEmpty()) return;

        List<ColorVertex> submitted = List.copyOf(vertices);
        SubmitNodeCollector collector = context.submitNodeCollector();
        PoseStack poseStack = context.poseStack();
        collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(),
                (pose, buffer) -> emit(pose.pose(), buffer, submitted));
    }

    private static void appendTorus(List<ColorVertex> out, HitEffect effect, Vec3 camera,
                                    float progress, float alpha, long now, AttackEffect module) {
        Basis basis = basis(effect.direction());
        double centerX = effect.position().x - camera.x;
        double centerY = effect.position().y - camera.y;
        double centerZ = effect.position().z - camera.z;
        double radius = Math.max(0.08, module.waveRadius.get().doubleValue()
                * (0.10 + progress * 0.90));
        double thickness = 0.095 + module.refraction.get().doubleValue() * 0.68;
        double normalOffset = 0.035 + progress * 0.070;
        float rotation = (float) (now * 0.00055 + effect.seed() * 0.013);
        int segments = 80;
        int mainAlpha = Math.round(228.0f * alpha);
        int echoAlpha = Math.round(128.0f * alpha * (1.0f - progress * 0.25f));

        // A radial flash fills the hit plane behind the shockwave instead of leaving only wire-like rings.
        int flashAlpha = Math.round(92.0f * alpha * (1.0f - progress * 0.42f));
        appendImpactFlash(out, centerX, centerY, centerZ, basis,
                radius * 0.48, rotation, normalOffset * 0.70,
                (flashAlpha << 24) | 0x00E8F4FF, 48);

        // Main impact ring expands in the plane facing the incoming hit vector,
        // not on the ground. This gives it a proper hit-wave silhouette.
        appendOrientedRing(out, centerX, centerY, centerZ, basis,
                radius, thickness, rotation, normalOffset,
                (mainAlpha << 24) | (effect.color() & 0x00FFFFFF), segments);

        // A tighter, brighter inner echo creates a layered glass/plasma edge.
        appendOrientedRing(out, centerX, centerY, centerZ, basis,
                radius * 0.66, thickness * 0.48, rotation - 0.52,
                normalOffset + 0.012,
                (echoAlpha << 24) | ((module.spectral.get()
                        ? spectralColor(0.24f, effect.color()) : 0xFFEAF6FF) & 0x00FFFFFF), segments);

        // Short radial sparks break up the perfect circle and make the impact
        // read as a burst rather than a flat selection halo.
        int sparkCount = 14;
        for (int i = 0; i < sparkCount; i++) {
            double angle = rotation + Math.PI * 2.0 * i / sparkCount;
            double dx = basis.tx * Math.cos(angle) + basis.bx * Math.sin(angle);
            double dy = basis.ty * Math.cos(angle) + basis.by * Math.sin(angle);
            double dz = basis.tz * Math.cos(angle) + basis.bz * Math.sin(angle);
            double px = -basis.tx * Math.sin(angle) + basis.bx * Math.cos(angle);
            double py = -basis.ty * Math.sin(angle) + basis.by * Math.cos(angle);
            double pz = -basis.tz * Math.sin(angle) + basis.bz * Math.cos(angle);
            double inner = radius * (0.78 + (i % 3) * 0.035);
            double outer = inner + radius * (0.10 + (i % 4) * 0.035);
            double halfWidth = thickness * (2.1 + (i % 3) * 0.55);
            double x0 = centerX + dx * inner + basis.nx * normalOffset;
            double y0 = centerY + dy * inner + basis.ny * normalOffset;
            double z0 = centerZ + dz * inner + basis.nz * normalOffset;
            double x1 = centerX + dx * outer + basis.nx * normalOffset;
            double y1 = centerY + dy * outer + basis.ny * normalOffset;
            double z1 = centerZ + dz * outer + basis.nz * normalOffset;
            int color = module.spectral.get()
                    ? spectralColor(i / (float) sparkCount, effect.color()) : 0xFFEAF4FF;
            int a = Math.round((145.0f + (i % 4) * 18.0f) * alpha);
            int argb = (a << 24) | (color & 0x00FFFFFF);
            quad(out,
                    (float)(x0 - px * halfWidth), (float)(y0 - py * halfWidth), (float)(z0 - pz * halfWidth),
                    (float)(x0 + px * halfWidth), (float)(y0 + py * halfWidth), (float)(z0 + pz * halfWidth),
                    (float)(x1 + px * halfWidth * 0.45), (float)(y1 + py * halfWidth * 0.45), (float)(z1 + pz * halfWidth * 0.45),
                    (float)(x1 - px * halfWidth * 0.45), (float)(y1 - py * halfWidth * 0.45), (float)(z1 - pz * halfWidth * 0.45),
                    argb);
        }
    }

    private static void appendOrientedRing(List<ColorVertex> out,
                                           double cx, double cy, double cz,
                                           Basis basis, double radius, double thickness,
                                           double rotation, double normalOffset,
                                           int color, int segments) {
        for (int i = 0; i < segments; i++) {
            double a0 = rotation + Math.PI * 2.0 * i / segments;
            double a1 = rotation + Math.PI * 2.0 * (i + 1) / segments;
            double c0 = Math.cos(a0), s0 = Math.sin(a0);
            double c1 = Math.cos(a1), s1 = Math.sin(a1);
            double ix0 = cx + basis.tx * c0 * (radius - thickness) + basis.bx * s0 * (radius - thickness) + basis.nx * normalOffset;
            double iy0 = cy + basis.ty * c0 * (radius - thickness) + basis.by * s0 * (radius - thickness) + basis.ny * normalOffset;
            double iz0 = cz + basis.tz * c0 * (radius - thickness) + basis.bz * s0 * (radius - thickness) + basis.nz * normalOffset;
            double ox0 = cx + basis.tx * c0 * (radius + thickness) + basis.bx * s0 * (radius + thickness) + basis.nx * normalOffset;
            double oy0 = cy + basis.ty * c0 * (radius + thickness) + basis.by * s0 * (radius + thickness) + basis.ny * normalOffset;
            double oz0 = cz + basis.tz * c0 * (radius + thickness) + basis.bz * s0 * (radius + thickness) + basis.nz * normalOffset;
            double ix1 = cx + basis.tx * c1 * (radius - thickness) + basis.bx * s1 * (radius - thickness) + basis.nx * normalOffset;
            double iy1 = cy + basis.ty * c1 * (radius - thickness) + basis.by * s1 * (radius - thickness) + basis.ny * normalOffset;
            double iz1 = cz + basis.tz * c1 * (radius - thickness) + basis.bz * s1 * (radius - thickness) + basis.nz * normalOffset;
            double ox1 = cx + basis.tx * c1 * (radius + thickness) + basis.bx * s1 * (radius + thickness) + basis.nx * normalOffset;
            double oy1 = cy + basis.ty * c1 * (radius + thickness) + basis.by * s1 * (radius + thickness) + basis.ny * normalOffset;
            double oz1 = cz + basis.tz * c1 * (radius + thickness) + basis.bz * s1 * (radius + thickness) + basis.nz * normalOffset;
            quad(out, (float)ix0, (float)iy0, (float)iz0,
                    (float)ox0, (float)oy0, (float)oz0,
                    (float)ox1, (float)oy1, (float)oz1,
                    (float)ix1, (float)iy1, (float)iz1, color);
        }
    }

    private static void appendImpactFlash(List<ColorVertex> out,
                                           double cx, double cy, double cz,
                                           Basis basis, double radius,
                                           double rotation, double normalOffset,
                                           int innerColor, int segments) {
        int outerColor = innerColor & 0x00FFFFFF;
        double innerRadius = Math.max(0.008, radius * 0.035);
        for (int i = 0; i < segments; i++) {
            double a0 = rotation + Math.PI * 2.0 * i / segments;
            double a1 = rotation + Math.PI * 2.0 * (i + 1) / segments;
            double c0 = Math.cos(a0), s0 = Math.sin(a0);
            double c1 = Math.cos(a1), s1 = Math.sin(a1);

            double ix0 = cx + basis.tx * c0 * innerRadius + basis.bx * s0 * innerRadius + basis.nx * normalOffset;
            double iy0 = cy + basis.ty * c0 * innerRadius + basis.by * s0 * innerRadius + basis.ny * normalOffset;
            double iz0 = cz + basis.tz * c0 * innerRadius + basis.bz * s0 * innerRadius + basis.nz * normalOffset;
            double ox0 = cx + basis.tx * c0 * radius + basis.bx * s0 * radius + basis.nx * normalOffset;
            double oy0 = cy + basis.ty * c0 * radius + basis.by * s0 * radius + basis.ny * normalOffset;
            double oz0 = cz + basis.tz * c0 * radius + basis.bz * s0 * radius + basis.nz * normalOffset;
            double ix1 = cx + basis.tx * c1 * innerRadius + basis.bx * s1 * innerRadius + basis.nx * normalOffset;
            double iy1 = cy + basis.ty * c1 * innerRadius + basis.by * s1 * innerRadius + basis.ny * normalOffset;
            double iz1 = cz + basis.tz * c1 * innerRadius + basis.bz * s1 * innerRadius + basis.nz * normalOffset;
            double ox1 = cx + basis.tx * c1 * radius + basis.bx * s1 * radius + basis.nx * normalOffset;
            double oy1 = cy + basis.ty * c1 * radius + basis.by * s1 * radius + basis.ny * normalOffset;
            double oz1 = cz + basis.tz * c1 * radius + basis.bz * s1 * radius + basis.nz * normalOffset;

            out.add(new ColorVertex((float) ix0, (float) iy0, (float) iz0, innerColor));
            out.add(new ColorVertex((float) ox0, (float) oy0, (float) oz0, outerColor));
            out.add(new ColorVertex((float) ox1, (float) oy1, (float) oz1, outerColor));
            out.add(new ColorVertex((float) ix1, (float) iy1, (float) iz1, innerColor));
        }
    }

    private static Basis basis(Vec3 direction) {
        Vec3 normal = direction.normalize();
        Vec3 reference = Math.abs(normal.y) > 0.88 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 tangent = normal.cross(reference).normalize();
        Vec3 bitangent = normal.cross(tangent).normalize();
        return new Basis(normal.x, normal.y, normal.z,
                tangent.x, tangent.y, tangent.z,
                bitangent.x, bitangent.y, bitangent.z);
    }

    private static void appendPlasma(List<ColorVertex> out, HitEffect effect, Vec3 camera,
                                     float progress, float alpha, long now, AttackEffect module) {
        Basis basis = basis(effect.direction());
        double cx = effect.position().x - camera.x;
        double cy = effect.position().y - camera.y;
        double cz = effect.position().z - camera.z;
        double radius = module.plasmaRadius.get().doubleValue() * (0.30 + progress * 0.70);
        double length = 0.42 + module.plasmaRadius.get().doubleValue() * 0.42;
        double spin = now * 0.0014 * module.temperature.get().doubleValue()
                + effect.seed() * 0.017;
        int segments = 48;

        // A tapered helical plasma ribbon aligned to the impact direction.
        // This replaces the old upright world-Y flame and floor ring.
        for (int i = 0; i < segments; i++) {
            double t0 = i / (double) segments;
            double t1 = (i + 1) / (double) segments;
            double a0 = spin + t0 * Math.PI * 4.2;
            double a1 = spin + t1 * Math.PI * 4.2;
            double r0 = radius * (0.24 + 0.76 * t0);
            double r1 = radius * (0.24 + 0.76 * t1);
            double axial0 = (t0 - 0.48) * length;
            double axial1 = (t1 - 0.48) * length;
            double c0 = Math.cos(a0), s0 = Math.sin(a0);
            double c1 = Math.cos(a1), s1 = Math.sin(a1);

            double x0 = cx + basis.nx * axial0 + basis.tx * c0 * r0 + basis.bx * s0 * r0;
            double y0 = cy + basis.ny * axial0 + basis.ty * c0 * r0 + basis.by * s0 * r0;
            double z0 = cz + basis.nz * axial0 + basis.tz * c0 * r0 + basis.bz * s0 * r0;
            double x1 = cx + basis.nx * axial1 + basis.tx * c1 * r1 + basis.bx * s1 * r1;
            double y1 = cy + basis.ny * axial1 + basis.ty * c1 * r1 + basis.by * s1 * r1;
            double z1 = cz + basis.nz * axial1 + basis.tz * c1 * r1 + basis.bz * s1 * r1;

            double side0x = -basis.tx * s0 + basis.bx * c0;
            double side0y = -basis.ty * s0 + basis.by * c0;
            double side0z = -basis.tz * s0 + basis.bz * c0;
            double side1x = -basis.tx * s1 + basis.bx * c1;
            double side1y = -basis.ty * s1 + basis.by * c1;
            double side1z = -basis.tz * s1 + basis.bz * c1;
            double width0 = 0.040 + 0.085 * (1.0 - t0);
            double width1 = 0.040 + 0.085 * (1.0 - t1);

            float brightness = module.brightness.get().floatValue();
            int color0 = plasmaColor((float)t0, brightness, effect.color());
            int color1 = plasmaColor((float)t1, brightness, effect.color());
            float fade0 = (float)(0.60 + 0.40 * Math.sin(t0 * Math.PI));
            float fade1 = (float)(0.60 + 0.40 * Math.sin(t1 * Math.PI));
            int alpha0 = Math.round(220.0f * alpha * fade0);
            int alpha1 = Math.round(220.0f * alpha * fade1);
            int argb0 = (alpha0 << 24) | (color0 & 0x00FFFFFF);
            int argb1 = (alpha1 << 24) | (color1 & 0x00FFFFFF);

            out.add(new ColorVertex((float)(x0-side0x*width0),(float)(y0-side0y*width0),(float)(z0-side0z*width0),argb0));
            out.add(new ColorVertex((float)(x0+side0x*width0),(float)(y0+side0y*width0),(float)(z0+side0z*width0),argb0));
            out.add(new ColorVertex((float)(x1+side1x*width1),(float)(y1+side1y*width1),(float)(z1+side1z*width1),argb1));
            out.add(new ColorVertex((float)(x1-side1x*width1),(float)(y1-side1y*width1),(float)(z1-side1z*width1),argb1));
        }

        int plasmaFlashAlpha = Math.round(118.0f * alpha * (1.0f - progress * 0.48f));
        appendImpactFlash(out, cx, cy, cz, basis,
                radius * 0.54, spin * 0.35, 0.028,
                (plasmaFlashAlpha << 24) | 0x00EAF7FF, 48);
        int coreColor = (Math.round(188.0f * alpha) << 24) | (0x00EAF7FF);
        appendOrientedRing(out, cx, cy, cz, basis, radius * 0.58, 0.052,
                spin * 0.35, 0.038, coreColor, 56);
    }

    private static int spectralColor(float t, int base) {
        float phase = t * 6.2831853f;
        int r = Math.round(128 + 110 * (float) Math.sin(phase));
        int g = Math.round(128 + 110 * (float) Math.sin(phase + 2.094f));
        int b = Math.round(128 + 110 * (float) Math.sin(phase + 4.188f));
        return ((base >>> 24) << 24) | (r << 16) | (g << 8) | b;
    }

    private static int plasmaColor(float t, float brightness, int base) {
        float heat = Mth.clamp((float) (t * .7 + brightness * .15), 0.0f, 1.0f);
        int r = Math.round(Mth.lerp(heat, 82.0f, 255.0f));
        int g = Math.round(Mth.lerp(heat, 190.0f, 235.0f));
        int b = Math.round(Mth.lerp(heat, 255.0f, 148.0f));
        int br = (base >>> 16) & 255, bg=(base >>> 8)&255, bb=base&255;
        float tint = .34f;
        r=Math.round(Mth.lerp(tint,r,br)); g=Math.round(Mth.lerp(tint,g,bg)); b=Math.round(Mth.lerp(tint,b,bb));
        return (r<<16)|(g<<8)|b;
    }

    private static void quad(List<ColorVertex> out,
                             float x0,float y0,float z0,float x1,float y1,float z1,
                             float x2,float y2,float z2,float x3,float y3,float z3,int color) {
        out.add(new ColorVertex(x0,y0,z0,color));
        out.add(new ColorVertex(x1,y1,z1,color));
        out.add(new ColorVertex(x2,y2,z2,color));
        out.add(new ColorVertex(x3,y3,z3,color));
    }

    private static void emit(Matrix4f matrix, VertexConsumer consumer, List<ColorVertex> vertices) {
        for (ColorVertex vertex : vertices) {
            consumer.addVertex(matrix, vertex.x(), vertex.y(), vertex.z()).setColor(vertex.color());
        }
    }

    private record Basis(double nx, double ny, double nz,
                         double tx, double ty, double tz,
                         double bx, double by, double bz) {
    }

    private record HitEffect(Vec3 position, Vec3 direction, long startedAt, long lifetimeMs,
                             int seed, int color, boolean plasma) {
    }

    private record ColorVertex(float x, float y, float z, int color) {
    }
}
