package fun.enoughvisuals.mixins.minecraft.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import fun.enoughvisuals.systems.modules.modules.visual.HitRange;
import fun.enoughvisuals.utils.render.HitRangeCircleRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class WorldRendererMixin {

    @Inject(method = "submitEntities", at = @At("TAIL"))
    private void enough$drawHitRangeForPlayers(
            PoseStack poseStack,
            LevelRenderState levelRenderState,
            SubmitNodeCollector submitNodeCollector,
            CallbackInfo ci
    ) {
        HitRange config = HitRange.getInstance();
        Minecraft client = Minecraft.getInstance();
        if (config == null || !config.isEnabled() || client.player == null || client.level == null
                || levelRenderState.cameraRenderState == null
                || levelRenderState.cameraRenderState.pos == null) return;

        int selfId = client.player.getId();
        Player nearest = config.nearestOnly.get() ? config.getNearest() : null;
        if (config.nearestOnly.get() && nearest == null) return;
        Vec3 cameraPos = levelRenderState.cameraRenderState.pos;
        double maxDistance = config.maxDistance.get().doubleValue();
        double maxDistanceSquared = maxDistance * maxDistance;

        for (var entityState : levelRenderState.entityRenderStates) {
            if (!(entityState instanceof AvatarRenderState avatarState)) continue;
            boolean self = avatarState.id == selfId;
            if (self) {
                if (!config.showSelf.get()) continue;
            } else {
                Entity entity = client.level.getEntity(avatarState.id);
                if (!(entity instanceof Player target)) continue;
                if (config.nearestOnly.get() && target.getId() != nearest.getId()) continue;
            }

            Vec3 entityPosition = new Vec3(avatarState.x, avatarState.y, avatarState.z);
            if (!self && cameraPos.distanceToSqr(entityPosition) > maxDistanceSquared) continue;

            poseStack.pushPose();
            try {
                poseStack.translate(
                        avatarState.x - cameraPos.x,
                        avatarState.y - cameraPos.y,
                        avatarState.z - cameraPos.z
                );
                HitRangeCircleRenderer.drawCircle(poseStack, submitNodeCollector, avatarState);
            } finally {
                poseStack.popPose();
            }
        }
    }
}
