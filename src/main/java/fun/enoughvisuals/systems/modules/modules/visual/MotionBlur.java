package fun.enoughvisuals.systems.modules.modules.visual;

import fun.enoughvisuals.systems.modules.Module;
import fun.enoughvisuals.systems.modules.api.Category;
import fun.enoughvisuals.systems.modules.api.Register;
import fun.enoughvisuals.systems.modules.settings.SliderSetting;
import fun.enoughvisuals.utils.render.images.Draw;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.DynamicTexture;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.minecraft.resources.Identifier;

import java.io.ByteArrayInputStream;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Temporal camera ghost for Minecraft 26.3.
 *
 * The previous color buffer is copied through the async GPU readback already
 * used by the virtual camera, then drawn as a low-opacity shifted GUI texture
 * behind the normal HUD. This avoids the removed immediate framebuffer path.
 */
@Register(name = "MotionBlur", id = "motion_blur",
        description = "Лёгкий шлейф движения камеры на основе предыдущего кадра, без полноценного motion-vector blur", category = Category.VISUAL)
public final class MotionBlur extends Module {
    private static MotionBlur INSTANCE;
    private static final Identifier HISTORY_TEXTURE =
            Identifier.fromNamespaceAndPath("enough", "motion_blur/history");
    private static final AtomicLong FRAME_SEQUENCE = new AtomicLong();

    private static volatile boolean textureReady;
    private static volatile float offsetX;
    private static volatile float offsetY;
    private static float lastYaw;
    private static float lastPitch;
    private static boolean cameraInitialized;

    public final SliderSetting smoothness = add(new SliderSetting(
            "Плавность", "smoothness", "", 0.68, 0.0, 1.0, 0.01));

    public MotionBlur() {
        INSTANCE = this;
    }

    public static MotionBlur active() {
        return INSTANCE != null && INSTANCE.isEnabled() ? INSTANCE : null;
    }

    public float smoothness() {
        return smoothness.get().floatValue();
    }

    @Override
    protected void onEnable() {
        cameraInitialized = false;
        textureReady = false;
        offsetX = 0.0f;
        offsetY = 0.0f;
    }

    @Override
    protected void onDisable() {
        cameraInitialized = false;
        textureReady = false;
        offsetX = 0.0f;
        offsetY = 0.0f;
        Minecraft client = Minecraft.getInstance();
        if (client != null) {
            client.execute(() -> client.getTextureManager().release(HISTORY_TEXTURE));
        }
    }

    private static final class LinearHistoryTexture extends DynamicTexture {
        private LinearHistoryTexture(NativeImage image) {
            super(() -> HISTORY_TEXTURE.toString(), image);
            // The history frame is captured at 640x360 and scaled to the GUI.
            // Nearest sampling makes that low-resolution texture visibly blocky.
            this.sampler = RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR);
        }
    }

    /** Called by the GPU readback encoder after it has encoded a world frame. */
    public static void acceptFrame(byte[] encodedJpeg) {
        if (active() == null || encodedJpeg == null || encodedJpeg.length == 0) return;
        byte[] copy = encodedJpeg.clone();
        Minecraft client = Minecraft.getInstance();
        if (client == null) return;
        long sequence = FRAME_SEQUENCE.incrementAndGet();
        client.execute(() -> {
            if (active() == null || sequence != FRAME_SEQUENCE.get()) return;
            NativeImage image = null;
            try {
                image = NativeImage.read(new ByteArrayInputStream(copy));
                client.getTextureManager().release(HISTORY_TEXTURE);
                DynamicTexture texture = new LinearHistoryTexture(image);
                image = null; // DynamicTexture now owns the image.
                client.getTextureManager().register(HISTORY_TEXTURE, texture);
                textureReady = true;
            } catch (Throwable error) {
                if (image != null) image.close();
                textureReady = false;
            }
        });
    }

    /** Sample the camera rotation once per world capture and derive a ghost offset. */
    public static void updateCameraMotion() {
        MotionBlur module = active();
        Minecraft client = Minecraft.getInstance();
        if (module == null || client == null || client.gameRenderer == null) return;
        var camera = client.gameRenderer.mainCamera();
        float yaw = camera.yRot();
        float pitch = camera.xRot();
        if (!cameraInitialized) {
            lastYaw = yaw;
            lastPitch = pitch;
            cameraInitialized = true;
            return;
        }
        float yawDelta = wrapDegrees(yaw - lastYaw);
        float pitchDelta = wrapDegrees(pitch - lastPitch);
        lastYaw = yaw;
        lastPitch = pitch;
        float gain = 2.8f + module.smoothness() * 10.0f;
        offsetX = Math.max(-18.0f, Math.min(18.0f, -yawDelta * gain));
        offsetY = Math.max(-14.0f, Math.min(14.0f, pitchDelta * gain));
    }

    private static float wrapDegrees(float value) {
        value %= 360.0f;
        if (value >= 180.0f) value -= 360.0f;
        if (value < -180.0f) value += 360.0f;
        return value;
    }

    /** Draw previous-frame ghost images before the vanilla HUD is extracted. */
    public static void renderHud(GuiGraphicsExtractor context) {
        MotionBlur module = active();
        Minecraft client = Minecraft.getInstance();
        if (module == null || !textureReady || context == null || client == null) return;
        float strength = module.smoothness();
        if (strength <= 0.005f) return;
        float width = client.getWindow().getGuiScaledWidth();
        float height = client.getWindow().getGuiScaledHeight();
        float alpha = 0.045f + strength * 0.12f;
        float dx = offsetX;
        float dy = offsetY;
        // Two low-opacity samples create a short temporal smear instead of a
        // full opaque screenshot replacement.
        Draw.image(context, HISTORY_TEXTURE, dx, dy, width, height, 640, 360, alpha);
        if (Math.abs(dx) + Math.abs(dy) > 1.0f) {
            Draw.image(context, HISTORY_TEXTURE, dx * 0.45f, dy * 0.45f,
                    width, height, 640, 360, alpha * 0.42f);
        }
    }

    /** Legacy API retained for callers from older modules. */
    public static void captureWorldMatrices(org.joml.Matrix4f position,
                                             org.joml.Matrix4f projection) {
    }

    /** Legacy API retained for callers from older modules. */
    public static void renderExact() {
    }
}
