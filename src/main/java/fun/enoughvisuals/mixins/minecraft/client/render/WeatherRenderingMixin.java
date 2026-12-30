package fun.enoughvisuals.mixins.minecraft.client.render;

import fun.enoughvisuals.systems.modules.modules.visual.Ambience;
import fun.enoughvisuals.systems.modules.modules.visual.NoRender;
import fun.enoughvisuals.systems.modules.modules.visual.WorldTweaks;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WeatherEffectRenderer.class)
public class WeatherRenderingMixin {

    @Inject(method = "getPrecipitationAt", at = @At("HEAD"), cancellable = true)
    private void onGetPrecipitationAt(Level world, BlockPos pos,
                                      CallbackInfoReturnable<Biome.Precipitation> cir) {
        NoRender noRender = NoRender.INSTANCE;
        if (noRender != null && noRender.isEnabled() && noRender.weather.get()) {
            cir.setReturnValue(Biome.Precipitation.NONE);
            return;
        }

        // World Tweaks has precedence over Ambience. If it is not controlling the
        // weather, Ambience owns precipitation and supplies its own geometry.
        WorldTweaks worldTweaks = WorldTweaks.active();
        if (worldTweaks != null && worldTweaks.overridesWeather()) {
            cir.setReturnValue(worldTweaks.precipitationType());
            return;
        }

        Ambience ambience = Ambience.INSTANCE;
        if (ambience != null && ambience.shouldWeather()) {
            cir.setReturnValue(Biome.Precipitation.NONE);
        }
    }
}
