package fun.enoughvisuals.mixins.minecraft.world;

import fun.enoughvisuals.systems.modules.modules.visual.Ambience;
import fun.enoughvisuals.systems.modules.modules.visual.WorldTweaks;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Client-side environment overrides using the Minecraft 26.3 clock API.
 * 26.3 no longer exposes Level#getDayTime(); targeting it is a fatal stale
 * injection when the Level class is transformed.
 */
@Mixin(Level.class)
public abstract class WorldAmbienceMixin {

    @Inject(method = "getOverworldClockTime", at = @At("HEAD"), cancellable = true)
    private void enough$applyClientClock(CallbackInfoReturnable<Long> cir) {
        WorldTweaks worldTweaks = WorldTweaks.active();
        if (worldTweaks != null && worldTweaks.overridesTime()) {
            cir.setReturnValue(worldTweaks.timeOfDay());
            return;
        }

        Ambience ambience = Ambience.INSTANCE;
        if (ambience != null && ambience.shouldTime()) {
            cir.setReturnValue(ambience.getWorldTime());
        }
    }
}
