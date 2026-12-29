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
import java.util.Iterator;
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
    private static final int MAX_EFFECTS = 12;

    public final ModeSetting mode = add(new ModeSetting("Режим", "mode", "",
            "Торус", "Торус", "Плазма"));
    public final SliderSetting waveRadius = add(new SliderSetting(
            "Радиус волны", "wave_radius", "", 1.8, .1, 3.5, .05));
    public final SliderSetting refraction = add(new SliderSetting(
            "Сила преломления", "refraction", "", .06, .01, .16, .001));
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

        Vec3 position = entity.getBoundingBox().getCenter();
        if (client.hitResult instanceof EntityHitResult hit && hit.getEntity() == entity) {
            position = hit.getLocation();
        }
        Vec3 direction = client.player.getViewVector(1.0f).normalize();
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
        List<ColorVertex> vertices = new ArrayList<>(EFFECTS.size() * 1024);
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
        double baseRadius = module.waveRadius.get().doubleValue();
        double radius = Math.max(.08, baseRadius * (0.12 + progress * 0.88));
        double thickness = .025 + module.refraction.get().doubleValue() * .45;
        double x = effect.position().x - camera.x;
        double y = effect.position().y - camera.y - .15 + progress * .08;
        double z = effect.position().z - camera.z;
        float rotation = (float) (now * 0.0007 + effect.seed() * 0.013);
        int segments = 72;
        for (int i = 0; i < segments; i++) {
            double a0 = rotation + Math.PI * 2.0 * i / segments;
            double a1 = rotation + Math.PI * 2.0 * (i + 1) / segments;
            float u = i / (float) segments;
            int color = module.spectral.get() ? spectralColor(u, effect.color()) : effect.color();
            int a = Math.round(220.0f * alpha);
            int argb = (a << 24) | (color & 0x00FFFFFF);
            float ix0 = (float) (x + Math.cos(a0) * (radius - thickness));
            float iz0 = (float) (z + Math.sin(a0) * (radius - thickness));
            float ox0 = (float) (x + Math.cos(a0) * (radius + thickness));
            float oz0 = (float) (z + Math.sin(a0) * (radius + thickness));
            float ix1 = (float) (x + Math.cos(a1) * (radius - thickness));
            float iz1 = (float) (z + Math.sin(a1) * (radius - thickness));
            float ox1 = (float) (x + Math.cos(a1) * (radius + thickness));
            float oz1 = (float) (z + Math.sin(a1) * (radius + thickness));
            quad(out, ix0,(float)y,iz0, ox0,(float)y,oz0, ox1,(float)y,oz1, ix1,(float)y,iz1, argb);
        }
        // A second, thinner echo ring gives the wave a spectral edge.
        double echoRadius = radius * 0.72;
        double echoThickness = thickness * 0.42;
        for (int i = 0; i < segments; i++) {
            double a0 = rotation - .8 + Math.PI * 2.0 * i / segments;
            double a1 = rotation - .8 + Math.PI * 2.0 * (i + 1) / segments;
            int color = module.spectral.get() ? 0xFFBDEAFF : 0xFFFFFFFF;
            int a = Math.round(105.0f * alpha * (1.0f - progress * .35f));
            int argb = (a << 24) | (color & 0x00FFFFFF);
            float ix0=(float)(x+Math.cos(a0)*(echoRadius-echoThickness)), iz0=(float)(z+Math.sin(a0)*(echoRadius-echoThickness));
            float ox0=(float)(x+Math.cos(a0)*(echoRadius+echoThickness)), oz0=(float)(z+Math.sin(a0)*(echoRadius+echoThickness));
            float ix1=(float)(x+Math.cos(a1)*(echoRadius-echoThickness)), iz1=(float)(z+Math.sin(a1)*(echoRadius-echoThickness));
            float ox1=(float)(x+Math.cos(a1)*(echoRadius+echoThickness)), oz1=(float)(z+Math.sin(a1)*(echoRadius+echoThickness));
            quad(out,ix0,(float)(y+.012),iz0,ox0,(float)(y+.012),oz0,ox1,(float)(y+.012),oz1,ix1,(float)(y+.012),iz1,argb);
        }
    }

    private static void appendPlasma(List<ColorVertex> out, HitEffect effect, Vec3 camera,
                                     float progress, float alpha, long now, AttackEffect module) {
        double radius = module.plasmaRadius.get().doubleValue() * (0.28 + progress * 0.72);
        double height = .45 + progress * 1.45;
        double x = effect.position().x - camera.x;
        double y = effect.position().y - camera.y - .25;
        double z = effect.position().z - camera.z;
        float spin = (float) (now * 0.0016 * module.temperature.get().doubleValue()
                + effect.seed() * .01);
        int count = 18;
        for (int i = 0; i < count; i++) {
            float t0 = i / (float) count;
            float t1 = (i + 1) / (float) count;
            double a0 = spin + t0 * Math.PI * 5.0;
            double a1 = spin + t1 * Math.PI * 5.0;
            double r0 = radius * (0.25 + .75 * t0);
            double r1 = radius * (0.25 + .75 * t1);
            double y0 = y + height * t0;
            double y1 = y + height * t1;
            double w0 = .035 + .045 * (1.0 - t0);
            double w1 = .035 + .045 * (1.0 - t1);
            int color0 = plasmaColor(t0, module.brightness.get().floatValue(), effect.color());
            int color1 = plasmaColor(t1, module.brightness.get().floatValue(), effect.color());
            int a = Math.round(220.0f * alpha);
            // Narrow ribbon segments arranged along a rising helix.
            float x0=(float)(x+Math.cos(a0)*r0), z0=(float)(z+Math.sin(a0)*r0);
            float x1=(float)(x+Math.cos(a1)*r1), z1=(float)(z+Math.sin(a1)*r1);
            float side0=(float)(Math.sin(a0)*w0), side1=(float)(Math.sin(a1)*w1);
            int c0=(a<<24)|(color0&0x00FFFFFF), c1=(a<<24)|(color1&0x00FFFFFF);
            out.add(new ColorVertex(x0-side0,(float)y0,z0+side0,c0));
            out.add(new ColorVertex(x0+side0,(float)y0,z0-side0,c0));
            out.add(new ColorVertex(x1+side1,(float)y1,z1-side1,c1));
            out.add(new ColorVertex(x1-side1,(float)y1,z1+side1,c1));
        }
        // A small expanding ground pulse anchors the plasma to the hit point.
        double ringRadius = .12 + progress * radius * .62;
        for (int i=0;i<48;i++) {
            double a0 = i * Math.PI * 2.0 / 48, a1 = (i+1) * Math.PI * 2.0 / 48;
            float thick=.018f;
            float ix0=(float)(x+Math.cos(a0)*(ringRadius-thick)), iz0=(float)(z+Math.sin(a0)*(ringRadius-thick));
            float ox0=(float)(x+Math.cos(a0)*(ringRadius+thick)), oz0=(float)(z+Math.sin(a0)*(ringRadius+thick));
            float ix1=(float)(x+Math.cos(a1)*(ringRadius-thick)), iz1=(float)(z+Math.sin(a1)*(ringRadius-thick));
            float ox1=(float)(x+Math.cos(a1)*(ringRadius+thick)), oz1=(float)(z+Math.sin(a1)*(ringRadius+thick));
            int c=(Math.round(140f*alpha)<<24)|(effect.color()&0x00FFFFFF);
            quad(out,ix0,(float)y,iz0,ox0,(float)y,oz0,ox1,(float)y,oz1,ix1,(float)y,iz1,c);
        }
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

    private record HitEffect(Vec3 position, Vec3 direction, long startedAt, long lifetimeMs,
                             int seed, int color, boolean plasma) {
    }

    private record ColorVertex(float x, float y, float z, int color) {
    }
}
