package fun.enoughvisuals.mixins.minecraft.client.gui.screen;

import fun.enoughvisuals.systems.modules.modules.client.CustomTheme;
import fun.enoughvisuals.ui.mainmenu.MenuBackgroundManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenBackgroundMixin {
    /**
     * Reuses the selected Enough Visuals gallery image for every ordinary
     * screen background. Container screens own their own background pass and
     * are intentionally excluded here so their slot/player-preview layers
     * remain intact.
     */
    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void enough$useSharedBackground(GuiGraphicsExtractor context, int mouseX, int mouseY,
                                            float delta, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.getWindow() == null
                || !CustomTheme.glassScreensEnabled()
                || client.gui.screen() instanceof AbstractContainerScreen<?>) {
            return;
        }

        MenuBackgroundManager.initialize(client);
        MenuBackgroundManager.drawSelectedBackground(context,
                client.getWindow().getGuiScaledWidth(),
                client.getWindow().getGuiScaledHeight());
        ci.cancel();
    }

    /**
     * In-game screens can ask for a transparent background separately.
     * Keep the shared visual identity, but let the normal container renderer
     * handle inventory and handled-screen contents.
     */
    @Inject(method = "extractTransparentBackground", at = @At("HEAD"),
            cancellable = true, require = 0)
    private void enough$useSharedTransparentBackground(GuiGraphicsExtractor context, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.getWindow() == null
                || client.level == null
                || !CustomTheme.glassScreensEnabled()
                || client.gui.screen() instanceof AbstractContainerScreen<?>) {
            return;
        }

        MenuBackgroundManager.initialize(client);
        MenuBackgroundManager.drawSelectedBackground(context,
                client.getWindow().getGuiScaledWidth(),
                client.getWindow().getGuiScaledHeight());
        ci.cancel();
    }
}
