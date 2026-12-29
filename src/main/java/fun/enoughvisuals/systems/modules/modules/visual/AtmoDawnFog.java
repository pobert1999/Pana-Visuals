package fun.enoughvisuals.systems.modules.modules.visual;

import fun.enoughvisuals.systems.modules.Module;
import fun.enoughvisuals.systems.modules.api.Category;
import fun.enoughvisuals.systems.modules.api.Register;
import fun.enoughvisuals.systems.modules.modules.client.CustomTheme;
import fun.enoughvisuals.systems.modules.settings.BooleanSetting;
import fun.enoughvisuals.systems.modules.settings.ColorSetting;
import fun.enoughvisuals.systems.modules.settings.ModeSetting;
import fun.enoughvisuals.systems.modules.settings.SliderSetting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.world.level.material.FogType;
import org.joml.Matrix4f;

@Register(name = "Atmosphere", id = "atmo_dawn_fog", description = "Кинематографичная атмосфера", category = Category.VISUAL)
public final class AtmoDawnFog extends Module {
    private static AtmoDawnFog INSTANCE;
    private static final Matrix4f WORLD_POSITION = new Matrix4f();
    private static final Matrix4f WORLD_PROJECTION = new Matrix4f();
    private static boolean matricesReady;
    private static final Identifier RAY_TEXTURE =
            Identifier.fromNamespaceAndPath("enough", "textures/particles/glow.png");

    public final ModeSetting mode = add(new ModeSetting("Режим", "mode", "", "Рассвет", "Рассвет", "Сумерки", "Тема"));
    public final SliderSetting density = add(new SliderSetting("Плотность", "density", "", 0.35, 0.05, 0.8, 0.01));
    public final SliderSetting scatterHeight = add(new SliderSetting("Высота рассеивания", "scatter_height", "", 76.0, 60.0, 120.0, 1.0));
    public final SliderSetting godRays = add(new SliderSetting("Лучи света", "god_rays", "", 0.75, 0.0, 1.0, 0.01));
    public final SliderSetting softness = add(new SliderSetting("Мягкость", "softness", "", 0.6, 0.0, 1.0, 0.01));
    public final BooleanSetting rainbow = add(new BooleanSetting("Радуга", "rainbow", "", true));
    public final SliderSetting rainbowBrightness = add(new SliderSetting("Яркость радуги", "rainbow_brightness", "", 0.55, 0.1, 1.0, 0.01));
    public final SliderSetting rainbowSize = add(new SliderSetting("Размер радуги", "rainbow_size", "", 54.0, 46.0, 60.0, 0.5));
    public final ColorSetting dawnColor = add(new ColorSetting("Цвет зари", "dawn_color", "", 0xFFFFAD7A));

    private final float[] palette = new float[18];

    public AtmoDawnFog() {
        INSTANCE = this;
        rainbowBrightness.visibleWhen(rainbow::get);
        rainbowSize.visibleWhen(rainbow::get);
        dawnColor.visibleWhen(() -> mode.is("Рассвет"));
    }

    public static AtmoDawnFog active() {
        return INSTANCE != null && INSTANCE.isEnabled() ? INSTANCE : null;
    }

    @Override
    protected void onEnable() {
    }

    @Override
    protected void onDisable() {
        matricesReady = false;
    }

    public static void captureWorldMatrices(Matrix4f position, Matrix4f projection) {
        if (active() == null || position == null || projection == null) return;
        WORLD_POSITION.set(position);
        WORLD_PROJECTION.set(projection);
        matricesReady = true;
    }

    /**
     * Applies the atmospheric palette at Minecraft's FogRenderer setup stage.
     * This is a safe deferred-render compatible fallback: no framebuffer or GL state
     * is touched, and vanilla fluid/blindness fog remains owned by the game.
     */
    public static void applyFog(FogData fog, Camera camera) {
        AtmoDawnFog module = active();
        if (module == null || fog == null || camera == null
                || camera.getFluidInCamera() != FogType.NONE) return;

        float[] colors = module.palette();
        float cameraHeight = (float) camera.position().y;
        float scatter = Mth.clamp((module.scatterHeight() - cameraHeight + 48.0f) / 96.0f, 0.0f, 1.0f);
        float softness = module.softness();
        float density = module.density();

        float lowR = colors[0], lowG = colors[1], lowB = colors[2];
        float midR = colors[9], midG = colors[10], midB = colors[11];
        float highR = colors[15], highG = colors[16], highB = colors[17];
        float blend = Mth.clamp(scatter * (0.65f + softness * 0.35f), 0.0f, 1.0f);

        float red = Mth.lerp(blend, lowR, midR);
        float green = Mth.lerp(blend, lowG, midG);
        float blue = Mth.lerp(blend, lowB, midB);
        red = Mth.lerp(softness * 0.42f, red, highR);
        green = Mth.lerp(softness * 0.42f, green, highG);
        blue = Mth.lerp(softness * 0.42f, blue, highB);

        float rainbowAmount = module.rainbowBrightness() * 0.14f;
        if (rainbowAmount > 0.001f) {
            float phase = (System.nanoTime() / 1_000_000_000.0f) * 0.07f;
            float hue = phase + (cameraHeight / Math.max(1.0f, module.rainbowSize())) * 0.18f;
            float rr = 0.5f + 0.5f * (float) Math.sin(hue * 6.2831853f);
            float gg = 0.5f + 0.5f * (float) Math.sin((hue + 0.3333333f) * 6.2831853f);
            float bb = 0.5f + 0.5f * (float) Math.sin((hue + 0.6666667f) * 6.2831853f);
            red = Mth.lerp(rainbowAmount, red, rr);
            green = Mth.lerp(rainbowAmount, green, gg);
            blue = Mth.lerp(rainbowAmount, blue, bb);
        }

        // Blend over the scene's original fog so dimension-specific color and weather
        // continue to contribute instead of being replaced by a flat overlay.
        float atmosphereMix = Mth.clamp(0.38f + density * 0.48f, 0.0f, 0.82f);
        fog.color.set(
                Mth.lerp(atmosphereMix, fog.color.x, Mth.clamp(red, 0.0f, 1.0f)),
                Mth.lerp(atmosphereMix, fog.color.y, Mth.clamp(green, 0.0f, 1.0f)),
                Mth.lerp(atmosphereMix, fog.color.z, Mth.clamp(blue, 0.0f, 1.0f)),
                fog.color.w
        );

        float end = 150.0f - density * 70.0f;
        float start = end * (0.48f + softness * 0.34f);
        fog.renderDistanceStart = Math.max(0.0f, start);
        fog.renderDistanceEnd = Math.max(fog.renderDistanceStart + 1.0f, end);
        fog.skyEnd = Math.min(fog.skyEnd, fog.renderDistanceEnd + 24.0f);
        fog.cloudEnd = Math.min(fog.cloudEnd, fog.renderDistanceEnd + 32.0f);
    }

    /** Retained as a compatibility hook for older call sites. */
    public static void renderInWorld() {
    }

    /**
     * Screen-facing soft light shafts. They are intentionally low-opacity and
     * depth-tested; this is a lightweight 26.3 approximation, not volumetric
     * shadowed scattering.
     */
    public static void renderInWorld(LevelRenderContext context) {
        AtmoDawnFog module = active();
        Minecraft client = Minecraft.getInstance();
        if (module == null || client == null || client.level == null || client.player == null
                || context == null || context.poseStack() == null || context.submitNodeCollector() == null) return;

        float intensity = module.godRays();
        if (intensity <= 0.005f) return;
        Camera camera = client.gameRenderer.mainCamera();
        Vec3 cameraPosition = camera.position();
        Quaternionf rotation = new Quaternionf(camera.rotation());
        Vector3f right = new Vector3f(1, 0, 0).rotate(rotation);
        Vector3f up = new Vector3f(0, 1, 0).rotate(rotation);
        Vector3f forward = new Vector3f(0, 0, -1).rotate(rotation);
        float[] colors = module.palette();
        long now = System.nanoTime();
        List<RayVertex> rays = new ArrayList<>(7 * 4);

        for (int i = 0; i < 7; i++) {
            float t = (i - 3) / 3.0f;
            float drift = (float) Math.sin(now / 5_000_000_000.0 + i * 0.7) * 0.06f;
            Vector3f center = new Vector3f((float) cameraPosition.x, (float) cameraPosition.y,
                    (float) cameraPosition.z)
                    .add(new Vector3f(forward).mul(16.0f))
                    .add(new Vector3f(up).mul(5.5f + Math.abs(t) * 1.4f))
                    .add(new Vector3f(right).mul(t * 3.5f + drift));
            Vector3f direction = new Vector3f(up).mul(-1.0f)
                    .add(new Vector3f(right).mul(t * 0.18f)).normalize();
            Vector3f side = new Vector3f(direction).cross(forward).normalize()
                    .mul(0.20f + (1.0f - Math.abs(t)) * 0.24f);

            Vector3f p0 = new Vector3f(center).sub(side);
            Vector3f p1 = new Vector3f(center).add(side);
            Vector3f p2 = new Vector3f(center).add(new Vector3f(direction).mul(17.0f)).add(side);
            Vector3f p3 = new Vector3f(center).add(new Vector3f(direction).mul(17.0f)).sub(side);

            int paletteIndex = (i % 2 == 0) ? 3 : 9;
            int red = Math.round(Mth.clamp(colors[paletteIndex], 0.0f, 1.0f) * 255.0f);
            int green = Math.round(Mth.clamp(colors[paletteIndex + 1], 0.0f, 1.0f) * 255.0f);
            int blue = Math.round(Mth.clamp(colors[paletteIndex + 2], 0.0f, 1.0f) * 255.0f);
            int alpha = Math.round(72.0f * intensity * (0.55f + module.softness() * 0.45f));
            alpha = Mth.clamp(alpha, 0, 72);
            rays.add(new RayVertex((float)(p0.x-cameraPosition.x),(float)(p0.y-cameraPosition.y),(float)(p0.z-cameraPosition.z),0,1,red,green,blue,alpha));
            rays.add(new RayVertex((float)(p1.x-cameraPosition.x),(float)(p1.y-cameraPosition.y),(float)(p1.z-cameraPosition.z),1,1,red,green,blue,alpha));
            rays.add(new RayVertex((float)(p2.x-cameraPosition.x),(float)(p2.y-cameraPosition.y),(float)(p2.z-cameraPosition.z),1,0,red,green,blue,alpha));
            rays.add(new RayVertex((float)(p3.x-cameraPosition.x),(float)(p3.y-cameraPosition.y),(float)(p3.z-cameraPosition.z),0,0,red,green,blue,alpha));
        }

        List<RayVertex> submitted = List.copyOf(rays);
        PoseStack poseStack = context.poseStack();
        SubmitNodeCollector collector = context.submitNodeCollector();
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(RAY_TEXTURE),
                (pose, buffer) -> emitRays(pose.pose(), buffer, submitted));
    }

    private static void emitRays(Matrix4f matrix, VertexConsumer buffer, List<RayVertex> vertices) {
        for (RayVertex vertex : vertices) {
            buffer.addVertex(matrix, vertex.x, vertex.y, vertex.z)
                    .setUv(vertex.u, vertex.v)
                    .setColor(vertex.red, vertex.green, vertex.blue, vertex.alpha)
                    .setUv1(0, 0)
                    .setUv2(0xF000, 0xF000)
                    .setNormal(0.0f, 1.0f, 0.0f);
        }
    }

    private record RayVertex(float x, float y, float z, float u, float v,
                             int red, int green, int blue, int alpha) {
    }

        public float density() { return Mth.clamp(density.get().floatValue(), 0.05F, 0.8F); }
    public float scatterHeight() { return scatterHeight.get().floatValue(); }
    public float godRays() { return Mth.clamp(godRays.get().floatValue(), 0.0F, 1.0F); }
    public float softness() { return Mth.clamp(softness.get().floatValue(), 0.0F, 1.0F); }
    public float rainbowBrightness() { return rainbow.get() ? Mth.clamp(rainbowBrightness.get().floatValue(), 0.0F, 1.0F) : 0.0F; }
    public float rainbowSize() { return Mth.clamp(rainbowSize.get().floatValue(), 40.0F, 64.0F); }
    public float sunPhase() { return mode.is("Сумерки") ? -0.045F : mode.is("Тема") ? 0.13F : 0.11F; }

    public float[] palette() {
        float r = dawnColor.getRedF();
        float g = dawnColor.getGreenF();
        float b = dawnColor.getBlueF();
        if (mode.is("Сумерки")) {
            put(0, .135F, .125F, .3F); put(3, .89F, .46F, .55F); put(6, .38F, .35F, .56F);
            put(9, .8F, .52F, .62F); put(12, .47F, .44F, .64F); put(15, .92F, .56F, .72F);
        } else if (mode.is("Тема")) {
            int theme = CustomTheme.hudAccent();
            float tr = ((theme >> 16) & 255) / 255F, tg = ((theme >> 8) & 255) / 255F, tb = (theme & 255) / 255F;
            mix(0, .085F, .1F, .2F, tr, tg, tb, .3F); mix(3, tr, tg, tb, 1F, .93F, .82F, .35F);
            mix(6, .52F, .58F, .74F, tr, tg, tb, .28F); mix(9, tr, tg, tb, .97F, .93F, .88F, .45F);
            mix(12, .58F, .63F, .76F, tr, tg, tb, .35F); mix(15, tr, tg, tb, 1F, .96F, .88F, .3F);
        } else {
            mix(0, .16F, .19F, .38F, r, g, b, .14F); put(3, clamp(r * 1.12F), clamp(g * .88F), clamp(b * .62F));
            put(6, .56F, .62F, .8F); mix(9, r, g, b, .95F, .55F, .63F, .42F);
            put(12, .6F, .67F, .82F); put(15, clamp(r * 1.08F), clamp(g * .94F), clamp(b * .72F));
        }
        return palette;
    }

    private void put(int i, float r, float g, float b) { palette[i] = r; palette[i + 1] = g; palette[i + 2] = b; }
    private void mix(int i, float r, float g, float b, float r2, float g2, float b2, float t) {
        put(i, r + (r2 - r) * t, g + (g2 - g) * t, b + (b2 - b) * t);
    }
    private static float clamp(float value) { return Mth.clamp(value, 0.0F, 1.0F); }
}
