package fun.enoughvisuals.utils.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fun.enoughvisuals.systems.modules.modules.visual.Ambience;
import fun.enoughvisuals.systems.modules.modules.visual.NoRender;
import fun.enoughvisuals.systems.modules.modules.visual.WorldTweaks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class AmbienceWeatherRenderer {
    private static final Identifier WHITE_TEXTURE = Identifier.fromNamespaceAndPath(
            "minecraft", "textures/misc/white.png");
    private static final RenderType PARTICLES = RenderTypes.entityTranslucent(WHITE_TEXTURE);
    private static final int BASE_RAIN_DROPS = 210;
    private static final int BASE_SNOW_FLAKES = 88;
    private static final float WEATHER_RADIUS = 13.0f;

    private AmbienceWeatherRenderer() {
    }

    /**
     * Draws a bounded, camera-relative custom weather field. Vanilla precipitation
     * is suppressed by Ambience while this renderer owns the visual layer.
     * All geometry is submitted to the 26.3 deferred collector; no raw GL state
     * or per-particle objects are created.
     */
    public static void render(PoseStack poseStack, LevelRenderState levelState,
                              SubmitNodeCollector collector) {
        Ambience ambience = Ambience.INSTANCE;
        Minecraft client = Minecraft.getInstance();
        if (ambience == null || !ambience.usesCustomWeather()
                || poseStack == null || levelState == null || collector == null
                || client.player == null || client.level == null) {
            return;
        }

        NoRender noRender = NoRender.INSTANCE;
        if (noRender != null && noRender.isEnabled() && noRender.weather.get()) return;

        WorldTweaks worldTweaks = WorldTweaks.active();
        if (worldTweaks != null && worldTweaks.overridesWeather()) return;

        CameraRenderState camera = levelState.cameraRenderState;
        if (camera == null || camera.pos == null || camera.orientation == null) return;

        Vec3 cameraPosition = camera.pos;
        Quaternionf orientation = camera.orientation;
        Vector3f right = new Vector3f(1f, 0f, 0f).rotate(orientation).normalize();
        Vector3f up = new Vector3f(0f, 1f, 0f).rotate(orientation).normalize();
        Vector3f forward = new Vector3f(0f, 0f, -1f).rotate(orientation).normalize();

        float delta = client.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        double time = client.level.getGameTime() + delta;
        float density = ambience.weatherDensity();
        int rainCount = ambience.rain.get()
                ? Ambience.scaledParticleCount(BASE_RAIN_DROPS, density) : 0;
        int snowCount = ambience.snow.get()
                ? Ambience.scaledParticleCount(BASE_SNOW_FLAKES, density) : 0;
        if (rainCount == 0 && snowCount == 0) return;

        final float cx = (float) cameraPosition.x;
        final float cy = (float) cameraPosition.y;
        final float cz = (float) cameraPosition.z;
        final float rx = right.x, ry = right.y, rz = right.z;
        final float ux = up.x, uy = up.y, uz = up.z;
        final float fx = forward.x, fy = forward.y, fz = forward.z;
        final float frameTime = (float) (time / 20.0); // level time is measured in ticks; particle motion uses seconds.
        final int finalRainCount = rainCount;
        final int finalSnowCount = snowCount;

        collector.submitCustomGeometry(poseStack, PARTICLES, (pose, vertices) -> {
            var matrix = pose.pose();

            for (int i = 0; i < finalRainCount; i++) {
                float a = random01(i, 11) * (float) (Math.PI * 2.0);
                float r = (float) Math.sqrt(random01(i, 29)) * WEATHER_RADIUS;
                float phase = fract(frameTime * 0.92f + random01(i, 47));
                float drift = (float) Math.sin(frameTime * 0.73f + random01(i, 61) * 6.2831853f);
                float x = cx + (float) Math.cos(a) * r + drift * 0.52f - cx;
                float z = cz + (float) Math.sin(a) * r + drift * 0.24f - cz;
                float y = cy + 10.0f - phase * 19.0f - cy;
                float length = 0.34f + random01(i, 83) * 0.36f;
                float windX = 0.055f + drift * 0.025f;
                float windZ = 0.018f;

                // Wide translucent edge and a bright narrow core create a readable
                // streak rather than a single thin vanilla-looking rain line.
                emitRainStreak(vertices, matrix, x, y, z,
                        x + windX * length, y - length, z + windZ * length,
                        rx, ry, rz, fx, fy, fz, 0.0105f,
                        0x6382B7E8);
                emitRainStreak(vertices, matrix, x, y, z,
                        x + windX * length, y - length, z + windZ * length,
                        rx, ry, rz, fx, fy, fz, 0.0028f,
                        0xBFE4F5FF);
            }

            for (int i = 0; i < finalSnowCount; i++) {
                float a = random01(i, 131) * (float) (Math.PI * 2.0);
                float r = (float) Math.sqrt(random01(i, 149)) * WEATHER_RADIUS;
                float phase = fract(frameTime * 0.105f + random01(i, 167));
                float drift = (float) Math.sin(frameTime * 0.82f + random01(i, 181) * 6.2831853f);
                float x = (float) Math.cos(a) * r + drift * 0.75f;
                float z = (float) Math.sin(a) * r + drift * 0.35f;
                float y = 9.0f - phase * 18.0f;
                float size = 0.026f + random01(i, 199) * 0.024f;
                int alpha = 0xA0 + Math.round(random01(i, 211) * 0x50);
                int color = (alpha << 24) | 0x00E8F5FF;

                emitSnowFlake(vertices, matrix,
                        x, y, z, rx, ry, rz, ux, uy, uz, fx, fy, fz,
                        size, color);
            }
        });
    }

    private static void emitRainStreak(VertexConsumer out, org.joml.Matrix4f matrix,
                                       float x0, float y0, float z0,
                                       float x1, float y1, float z1,
                                       float rx, float ry, float rz,
                                       float nx, float ny, float nz,
                                       float halfWidth, int color) {
        float ox = rx * halfWidth;
        float oy = ry * halfWidth;
        float oz = rz * halfWidth;

        // Winding faces the camera: down-vector cross camera-right.
        vertex(out, matrix, x0 - ox, y0 - oy, z0 - oz, 0f, 0f, color, nx, ny, nz);
        vertex(out, matrix, x1 - ox, y1 - oy, z1 - oz, 0f, 1f, color, nx, ny, nz);
        vertex(out, matrix, x1 + ox, y1 + oy, z1 + oz, 1f, 1f, color, nx, ny, nz);
        vertex(out, matrix, x0 + ox, y0 + oy, z0 + oz, 1f, 0f, color, nx, ny, nz);
    }

    private static void emitSnowFlake(VertexConsumer out, org.joml.Matrix4f matrix,
                                      float x, float y, float z,
                                      float rx, float ry, float rz,
                                      float ux, float uy, float uz,
                                      float nx, float ny, float nz,
                                      float size, int color) {
        float ax = rx * size, ay = ry * size, az = rz * size;
        float bx = ux * size, by = uy * size, bz = uz * size;
        emitBillboardBar(out, matrix,
                x - ax, y - ay, z - az,
                x + ax, y + ay, z + az,
                bx * 0.28f, by * 0.28f, bz * 0.28f,
                nx, ny, nz, color);
        // The second bar is rotated by 90 degrees. Reverse its width vector
        // so both translucent quads keep a front-facing winding.
        emitBillboardBar(out, matrix,
                x - bx, y - by, z - bz,
                x + bx, y + by, z + bz,
                -ax * 0.28f, -ay * 0.28f, -az * 0.28f,
                nx, ny, nz, color);
    }

    private static void emitBillboardBar(VertexConsumer out, org.joml.Matrix4f matrix,
                                         float x0, float y0, float z0,
                                         float x1, float y1, float z1,
                                         float ox, float oy, float oz,
                                         float nx, float ny, float nz, int color) {
        vertex(out, matrix, x0 - ox, y0 - oy, z0 - oz, 0f, 0f, color, nx, ny, nz);
        vertex(out, matrix, x1 - ox, y1 - oy, z1 - oz, 0f, 1f, color, nx, ny, nz);
        vertex(out, matrix, x1 + ox, y1 + oy, z1 + oz, 1f, 1f, color, nx, ny, nz);
        vertex(out, matrix, x0 + ox, y0 + oy, z0 + oz, 1f, 0f, color, nx, ny, nz);
    }

    private static void vertex(VertexConsumer out, org.joml.Matrix4f matrix,
                               float x, float y, float z, float u, float v,
                               int color, float nx, float ny, float nz) {
        out.addVertex(matrix, x, y, z)
                .setUv(u, v)
                .setColor(color)
                .setUv1(0, 0)
                .setUv2(0xF000, 0xF000)
                .setNormal(nx, ny, nz);
    }

    private static float random01(int index, int salt) {
        int value = index * 0x45d9f3b + salt * 0x119de1f3;
        value ^= value >>> 16;
        value *= 0x45d9f3b;
        value ^= value >>> 16;
        return (value & 0x00FFFFFF) * (1.0f / 16777216.0f);
    }

    private static float fract(float value) {
        return value - (float) Math.floor(value);
    }
}
