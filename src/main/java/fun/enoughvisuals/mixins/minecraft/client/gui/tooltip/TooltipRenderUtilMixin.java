package fun.enoughvisuals.mixins.minecraft.client.gui.tooltip;

import fun.enoughvisuals.systems.modules.modules.client.CustomTheme;
import fun.enoughvisuals.utils.render.RenderUtil;
import fun.enoughvisuals.utils.render.blur.GlassUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Replaces only the tooltip backing plate; vanilla tooltip text/images remain untouched. */
@Mixin(TooltipRenderUtil.class)
public abstract class TooltipRenderUtilMixin {
    @Inject(method = "extractTooltipBackground", at = @At("HEAD"), cancellable = true)
    private static void enough$drawLiquidGlassTooltip(GuiGraphicsExtractor context,
                                                        int x, int y, int width, int height,
                                                        Identifier style, CallbackInfo ci) {
        if (!CustomTheme.glassTooltipsEnabled() || width <= 0 || height <= 0) {
            return;
        }

        float alpha = CustomTheme.tooltipOpacity();
        float padding = 2.5f;
        float radius = Math.max(3f, Math.min(6f, height * 0.18f));
        GlassUtil.drawLiquidGlassPanel(context,
                x - padding, y - padding,
                width + padding * 2f, height + padding * 2f,
                radius, 0x101720, alpha * 0.98f, 0f, alpha * 0.78f);
        RenderUtil.drawRoundedOutline(context,
                x - padding, y - padding,
                width + padding * 2f, height + padding * 2f,
                radius, 0.65f,
                RenderUtil.withAlpha(0xFFE0E7EF, alpha * 0.30f));
        ci.cancel();
    }
}
