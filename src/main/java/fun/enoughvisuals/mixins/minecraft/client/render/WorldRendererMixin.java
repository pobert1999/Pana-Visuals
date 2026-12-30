package fun.enoughvisuals.mixins.minecraft.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import fun.enoughvisuals.systems.modules.modules.visual.HitRange;
import fun.enoughvisuals.utils.render.HitRangeCircleRenderer;
import fun.enoughvisuals.utils.render.AmbienceWeatherRenderer;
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
    private void enough$drawCustomAmbienceWeather(
            PoseStack poseStack,
            LevelRenderState levelRenderState,
            SubmitNodeCollector submitNodeCollector,
            CallbackInfo ci
    ) {
        AmbienceWeatherRenderer.render(poseStack, levelRenderState, submitNodeCollector);
    }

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
        Vec3 cameraPos = levelRenderState.cameraRenderState.pos;
        boolean selfRendered = false;
        double maxDistance = config.maxDistance.get().doubleValue();
        double maxDistanceSquared = maxDistance * maxDistance;

        for (var entityState : levelRenderState.entityRenderStates) {
            if (!(entityState instanceof AvatarRenderState avatarState)) continue;
            boolean self = avatarState.id == selfId;
            if (self) {
                if (!config.showSelf.get()) continue;
                selfRendered = true;
            } else {
                Entity entity = client.level.getEntity(avatarState.id);
                if (!(entity instanceof Player target)) continue;
                if (config.nearestOnly.get()
                        && (nearest == null || target.getId() != nearest.getId())) continue;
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

        // First-person camera can omit the local avatar render state. Use its
        // interpolated live position so the self marker does not disappear.
        if (config.showSelf.get() && !selfRendered) {
            float tickDelta = client.getDeltaTracker().getGameTimeDeltaPartialTick(true);
            Vec3 selfPosition = new Vec3(
                    net.minecraft.util.Mth.lerp(tickDelta, client.player.xo, client.player.getX()),
                    net.minecraft.util.Mth.lerp(tickDelta, client.player.yo, client.player.getY()),
                    net.minecraft.util.Mth.lerp(tickDelta, client.player.zo, client.player.getZ())
            );
            poseStack.pushPose();
            try {
                poseStack.translate(
                        selfPosition.x - cameraPos.x,
                        selfPosition.y - cameraPos.y,
                        selfPosition.z - cameraPos.z
                );
                HitRangeCircleRenderer.drawCircleAt(
                        poseStack, submitNodeCollector, selfPosition,
                        selfId, client.player.getName().getString(), false);
            } finally {
                poseStack.popPose();
            }
        }
    }
}
