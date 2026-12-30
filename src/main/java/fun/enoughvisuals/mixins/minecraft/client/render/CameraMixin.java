package fun.enoughvisuals.mixins.minecraft.client.render;

import fun.enoughvisuals.systems.modules.modules.visual.Animations;
import fun.enoughvisuals.systems.modules.modules.visual.AspectRatio;
import fun.enoughvisuals.systems.modules.modules.visual.FreeLook;
import fun.enoughvisuals.systems.modules.modules.visual.NoFluid;
import fun.enoughvisuals.systems.modules.modules.visual.Zoom;
import fun.enoughvisuals.systems.modules.api.ModuleManager;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.level.material.FogType;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class CameraMixin {

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void enough$updatePerspectiveAnimation(CameraRenderState cameraState,
                                                   DeltaTracker deltaTracker,
                                                   CallbackInfo ci) {
        Animations animations = Animations.active();
        Minecraft client = Minecraft.getInstance();
        if (animations != null && animations.perspectiveAnimation.get()
                && client != null && client.options != null) {
            animations.updatePerspective(!client.options.getCameraType().isFirstPerson());
        }
    }

    /**
     * Apply FreeLook before Camera.alignWithEntity computes the third-person
     * offset. Changing only CameraRenderState.orientation after extraction
     * rotates the rendered view in place and leaves the camera position at the
     * vanilla yaw/pitch, which is not the expected F5 orbit.
     *
     * Modifying both arguments at the camera's own rotation call lets vanilla
     * calculate the orbit and run its normal obstruction/zoom checks using the
     * FreeLook angles. EntityTurnMixin keeps the local player's body rotation
     * untouched while the key is held.
     */
    @ModifyArg(method = "alignWithEntity",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setRotation(FF)V"),
            index = 0)
    private float enough$useFreeLookCameraYaw(float vanillaYaw) {
        return FreeLook.isActive() ? FreeLook.cameraYaw() : vanillaYaw;
    }

    @ModifyArg(method = "alignWithEntity",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setRotation(FF)V"),
            index = 1)
    private float enough$useFreeLookCameraPitch(float vanillaPitch) {
        return FreeLook.isActive() ? FreeLook.cameraPitch() : vanillaPitch;
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void enough$applyAspectProjection(CameraRenderState cameraState,
                                               DeltaTracker deltaTracker,
                                               CallbackInfo ci) {
        enough$applyAspectProjection(cameraState.projectionMatrix);
    }

    @Inject(method = "createProjectionMatrixForCulling", at = @At("RETURN"))
    private void enough$applyAspectToCullingProjection(CallbackInfoReturnable<Matrix4f> cir) {
        enough$applyAspectProjection(cir.getReturnValue());
    }

    private static void enough$applyAspectProjection(Matrix4f projectionMatrix) {
        if (projectionMatrix == null) return;

        AspectRatio aspect = ModuleManager.getInstance().get(AspectRatio.class);
        Minecraft client = Minecraft.getInstance();
        if (aspect == null || !aspect.isEnabled() || client == null || client.getWindow() == null) {
            return;
        }

        int height = client.getWindow().getHeight();
        if (height <= 0) return;

        float currentAspect = client.getWindow().getWidth() / (float) height;
        float projectionScale = AspectRatio.projectionScale(currentAspect, aspect.getRatio());
        if (projectionScale == 1.0f) return;

        float horizontalScale = projectionMatrix.m00();
        if (Float.isFinite(horizontalScale)) {
            projectionMatrix.m00(horizontalScale * projectionScale);
        }
    }

    @ModifyArg(method = "alignWithEntity",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"),
            index = 0)
    private float enough$animatePerspectiveDistance(float distance) {
        Animations animations = Animations.active();
        Minecraft client = Minecraft.getInstance();
        if (animations == null || !animations.perspectiveAnimation.get()
                || client == null || client.options == null
                || client.options.getCameraType().isFirstPerson()) {
            return distance;
        }
        return animations.perspectiveDistance(distance);
    }

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void enough$applyZoom(CallbackInfoReturnable<Float> cir) {
        Zoom zoom = Zoom.getInstance();
        if (zoom != null) {
            cir.setReturnValue(cir.getReturnValue() * zoom.getFovMultiplier(1.0f));
        }
    }

    @Inject(method = "getFluidInCamera", at = @At("RETURN"), cancellable = true)
    private void enough$rewriteSubmersionType(CallbackInfoReturnable<FogType> cir) {
        NoFluid mod = NoFluid.getInstance();
        if (mod == null || !mod.isEnabled()) {
            return;
        }
        FogType type = cir.getReturnValue();
        if (type == FogType.WATER && mod.shouldHideWater()) {
            cir.setReturnValue(FogType.NONE);
        } else if (type == FogType.LAVA && mod.shouldHideLava()) {
            cir.setReturnValue(FogType.NONE);
        }
    }
}
