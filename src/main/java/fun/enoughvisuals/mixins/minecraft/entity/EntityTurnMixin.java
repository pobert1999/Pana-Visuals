package fun.enoughvisuals.mixins.minecraft.entity;

import fun.enoughvisuals.systems.modules.modules.visual.FreeLook;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Captures look deltas at the player entity rather than redirecting a call
 * inside MouseHandler, whose implementation can change between Minecraft versions.
 */
@Mixin(Entity.class)
public abstract class EntityTurnMixin {
    @Inject(method = "turn(DD)V", at = @At("HEAD"), cancellable = true)
    private void enough$captureLocalPlayerLook(double yawDelta, double pitchDelta, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.player == null || (Object) this != client.player) return;

        if (FreeLook.handleLookDelta(yawDelta, pitchDelta)) {
            ci.cancel();
        }
    }
}
