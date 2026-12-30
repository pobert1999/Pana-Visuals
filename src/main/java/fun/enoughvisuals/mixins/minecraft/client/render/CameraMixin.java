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
import org.joml.Quaternionf;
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

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void enough$applyCameraOnlyFreeLookAndAspect(CameraRenderState cameraState,
                                                         DeltaTracker deltaTracker,
                                                         CallbackInfo ci) {
        if (FreeLook.isActive()) {
            float yaw = FreeLook.cameraYaw();
            float pitch = FreeLook.cameraPitch();
            Quaternionf orientation = new Quaternionf().rotationYXZ(
                    (float) Math.PI - yaw * ((float) Math.PI / 180.0f),
                    -pitch * ((float) Math.PI / 180.0f), 0.0f);
            cameraState.yRot = yaw;
            cameraState.xRot = pitch;
            cameraState.orientation.set(orientation);
            cameraState.viewRotationMatrix.rotation(new Quaternionf(orientation).conjugate());
        }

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
