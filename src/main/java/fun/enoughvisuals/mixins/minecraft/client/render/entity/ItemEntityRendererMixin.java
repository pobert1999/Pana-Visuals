package fun.enoughvisuals.mixins.minecraft.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import fun.enoughvisuals.systems.modules.modules.visual.ItemPhysics;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import fun.enoughvisuals.utils.render.ItemEntityPhysicsRenderStateAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntityRenderer.class)
public class ItemEntityRendererMixin {

    @Unique
    private boolean enoughvisuals$itemPhysicsPushed;

    @Inject(
            method = "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V",
            at = @At("TAIL")
    )
    private void enoughvisuals$captureItemVelocity(ItemEntity entity, ItemEntityRenderState state,
                                                   float partialTicks, CallbackInfo ci) {
        Vec3 velocity = entity.getDeltaMovement();
        if (state instanceof ItemEntityPhysicsRenderStateAccess motion) {
            motion.enoughvisuals$setVelocity(
                    (float) velocity.x, (float) velocity.y, (float) velocity.z);
        }
    }

    @Inject(
            method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At("HEAD")
    )
    private void enoughvisuals$applyItemPhysics(ItemEntityRenderState state, PoseStack matrices, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci) {
        ItemPhysics itemPhysics = ItemPhysics.INSTANCE;
        if (itemPhysics == null || !itemPhysics.isEnabled()
                || !(state instanceof ItemEntityPhysicsRenderStateAccess motion)) return;
        matrices.pushPose();
        itemPhysics.applyTransform(matrices,
                motion.enoughvisuals$getVelocityX(),
                motion.enoughvisuals$getVelocityY(),
                motion.enoughvisuals$getVelocityZ());
        enoughvisuals$itemPhysicsPushed = true;
    }

    @Inject(
            method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At("RETURN")
    )
    private void enoughvisuals$popItemPhysics(ItemEntityRenderState state, PoseStack matrices, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci) {
        if (!enoughvisuals$itemPhysicsPushed) return;

        enoughvisuals$itemPhysicsPushed = false;
        matrices.popPose();
    }
}
