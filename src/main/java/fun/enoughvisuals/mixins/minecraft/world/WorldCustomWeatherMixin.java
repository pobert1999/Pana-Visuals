package fun.enoughvisuals.mixins.minecraft.world;

import fun.enoughvisuals.systems.modules.modules.visual.WorldTweaks;
import fun.enoughvisuals.systems.modules.modules.visual.Ambience;
import fun.enoughvisuals.systems.modules.modules.visual.NoRender;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.Level;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public class WorldCustomWeatherMixin {

    @Inject(method = "getRainLevel", at = @At("HEAD"), cancellable = true)
    private void enough$customRainGradient(float delta, CallbackInfoReturnable<Float> cir) {
        if (!((Object) this instanceof ClientLevel)) return;
        NoRender noRender = NoRender.INSTANCE;
        if (noRender != null && noRender.isEnabled() && noRender.weather.get()) {
            cir.setReturnValue(0.0f);
            return;
        }
        WorldTweaks wt = WorldTweaks.active();
        if (wt != null && wt.overridesWeather()) {
            float g = wt.rainGradient();
            if (g >= 0f) {
                cir.setReturnValue(g);
                return;
            }
        }
        Ambience ambience = Ambience.INSTANCE;
        if (ambience != null && ambience.shouldWeather()) {
            // Keep a subtle atmospheric response for custom snowfall without
            // asking Minecraft to spawn its own vanilla particle field.
            cir.setReturnValue(ambience.shouldSnow() ? 0.22f : 0.82f);
        }
    }

    @Inject(method = "getThunderLevel", at = @At("HEAD"), cancellable = true)
    private void enough$customThunderGradient(float delta, CallbackInfoReturnable<Float> cir) {
        if (!((Object) this instanceof ClientLevel)) return;
        NoRender noRender = NoRender.INSTANCE;
        if (noRender != null && noRender.isEnabled() && noRender.weather.get()) {
            cir.setReturnValue(0.0f);
            return;
        }
        WorldTweaks wt = WorldTweaks.active();
        if (wt != null && wt.overridesWeather()) {
            float g = wt.thunderGradient();
            if (g >= 0f) {
                cir.setReturnValue(g);
                return;
            }
        }
        Ambience ambience = Ambience.INSTANCE;
        if (ambience != null && ambience.shouldWeather()) cir.setReturnValue(0.0f);
    }

    @Inject(method = "precipitationAt", at = @At("HEAD"), cancellable = true)
    private void enough$ambiencePrecipitation(BlockPos pos,
            CallbackInfoReturnable<Biome.Precipitation> cir) {
        if (!((Object) this instanceof ClientLevel)) return;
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
            // Native rain/snow particles are replaced by AmbienceWeatherRenderer.
            cir.setReturnValue(Biome.Precipitation.NONE);
        }
    }
}
