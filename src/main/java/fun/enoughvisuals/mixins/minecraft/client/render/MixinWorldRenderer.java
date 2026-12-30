package fun.enoughvisuals.mixins.minecraft.client.render;

import com.mojang.blaze3d.framegraph.FrameGraphBuilder;
import fun.enoughvisuals.systems.modules.modules.visual.NoRender;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public class MixinWorldRenderer {

    @Inject(method = "addWeatherPass", at = @At("HEAD"), cancellable = true)
    private void onRenderWeather(FrameGraphBuilder frameGraphBuilder, Vec3 pos, float tickDelta, FogData fog, CallbackInfo ci) {
        if (NoRender.INSTANCE != null && NoRender.INSTANCE.isEnabled() && NoRender.INSTANCE.weather.get()) {
            ci.cancel();
        }
    }
}
