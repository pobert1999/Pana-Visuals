package fun.enoughvisuals.mixins.minecraft.client.gui.screen;

import fun.enoughvisuals.systems.modules.modules.client.CustomTheme;
import fun.enoughvisuals.ui.mainmenu.MenuBackgroundManager;
import fun.enoughvisuals.utils.render.blur.GlassUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenBackgroundMixin {
    /**
     * Only replace known ordinary menu backgrounds. Let screens with custom
     * extraction (TitleScreen) or custom handled/container rendering retain
     * their own rendering layers.
     */
    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void enough$useSharedBackground(GuiGraphicsExtractor context, int mouseX, int mouseY,
                                            float delta, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.getWindow() == null
                || !CustomTheme.glassScreensEnabled()
                || !enough$supportsSharedBackground((Screen) (Object) this)) {
            return;
        }

        MenuBackgroundManager.initialize(client);
        MenuBackgroundManager.drawSelectedBackground(context,
                client.getWindow().getGuiScaledWidth(),
                client.getWindow().getGuiScaledHeight());
        GlassUtil.requestBackdropBlur(context);
        ci.cancel();
    }

    @Inject(method = "extractTransparentBackground", at = @At("HEAD"),
            cancellable = true, require = 0)
    private void enough$useSharedTransparentBackground(GuiGraphicsExtractor context, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.getWindow() == null
                || client.level == null
                || !CustomTheme.glassScreensEnabled()
                || !enough$supportsSharedBackground((Screen) (Object) this)) {
            return;
        }

        MenuBackgroundManager.initialize(client);
        MenuBackgroundManager.drawSelectedBackground(context,
                client.getWindow().getGuiScaledWidth(),
                client.getWindow().getGuiScaledHeight());
        GlassUtil.requestBackdropBlur(context);
        ci.cancel();
    }

    private boolean enough$supportsSharedBackground(Screen screen) {
        if (screen instanceof AbstractContainerScreen<?>) return false;
        return screen instanceof PauseScreen
                || screen instanceof OptionsScreen
                || screen instanceof OptionsSubScreen
                || screen instanceof JoinMultiplayerScreen
                || screen instanceof SelectWorldScreen
                || screen instanceof CreateWorldScreen;
    }
}
