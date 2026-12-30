package fun.enoughvisuals.mixins.minecraft.client.world;

import fun.enoughvisuals.systems.modules.modules.visual.Ambience;
import fun.enoughvisuals.systems.modules.modules.visual.NoRender;
import fun.enoughvisuals.systems.modules.modules.visual.WorldTweaks;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Minecraft 26.3 routes client weather particles through
 * ClientLevel#getPrecipitationAt. Level#precipitationAt alone does not cover
 * this client-specific override.
 */
@Mixin(ClientLevel.class)
public abstract class ClientLevelPrecipitationMixin {

    @Inject(method = "getPrecipitationAt", at = @At("HEAD"), cancellable = true)
    private void enough$overrideClientPrecipitation(
            BlockPos pos,
            CallbackInfoReturnable<Biome.Precipitation> cir) {
        NoRender noRender = NoRender.INSTANCE;
        if (noRender != null && noRender.isEnabled() && noRender.weather.get()) {
            cir.setReturnValue(Biome.Precipitation.NONE);
            return;
        }

        WorldTweaks worldTweaks = WorldTweaks.active();
        if (worldTweaks != null && worldTweaks.overridesWeather()) {
            cir.setReturnValue(worldTweaks.precipitationType());
            return;
        }

        Ambience ambience = Ambience.INSTANCE;
        if (ambience != null && ambience.shouldWeather()) {
            cir.setReturnValue(ambience.precipitationType());
        }
    }
}
