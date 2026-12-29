package fun.enoughvisuals.mixins.minecraft.client.gui.screen;
import fun.enoughvisuals.utils.render.blur.GlassUtil;

import fun.enoughvisuals.ui.mainmenu.MenuBackgroundManager;
import fun.enoughvisuals.systems.modules.modules.client.CustomTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin {
    /**
     * TitleScreen overrides Screen.extractBackground, so the generic Screen
     * background mixin cannot replace its vanilla panorama. Draw the selected
     * EnoughVisuals background here while keeping vanilla title widgets intact.
     */
    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void enough$replaceTitlePanorama(GuiGraphicsExtractor graphics,
                                             int mouseX, int mouseY, float delta,
                                             CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.getWindow() == null
                || !CustomTheme.glassScreensEnabled()) return;

        MenuBackgroundManager.initialize(client);
        MenuBackgroundManager.drawSelectedBackground(graphics,
                client.getWindow().getGuiScaledWidth(),
                client.getWindow().getGuiScaledHeight());
        GlassUtil.requestBackdropBlur(graphics);
        ci.cancel();
    }
}
