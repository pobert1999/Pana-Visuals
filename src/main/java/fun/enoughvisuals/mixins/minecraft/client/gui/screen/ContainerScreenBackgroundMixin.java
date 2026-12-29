package fun.enoughvisuals.mixins.minecraft.client.gui.screen;
import fun.enoughvisuals.utils.render.blur.GlassUtil;

import fun.enoughvisuals.ui.screen.ContainerScreenStyle;
import fun.enoughvisuals.systems.modules.modules.client.CustomTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.gui.screens.inventory.BeaconScreen;
import net.minecraft.client.gui.screens.inventory.BrewingStandScreen;
import net.minecraft.client.gui.screens.inventory.CartographyTableScreen;
import net.minecraft.client.gui.screens.inventory.CrafterScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.DispenserScreen;
import net.minecraft.client.gui.screens.inventory.GrindstoneScreen;
import net.minecraft.client.gui.screens.inventory.HopperScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.LoomScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.client.gui.screens.inventory.SmithingScreen;
import net.minecraft.client.gui.screens.inventory.StonecutterScreen;
import net.minecraft.client.gui.screens.inventory.AbstractFurnaceScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Safe presentation layer for concrete Minecraft container screens.
 *
 * <p>Plain texture-only screens use a full custom glass background. Screens
 * which draw important extras (player preview, tabs, progress indicators,
 * rename fields) retain those vanilla pieces and receive a subtle glass glaze.</p>
 */
@Mixin({
        ContainerScreen.class,
        ShulkerBoxScreen.class,
        DispenserScreen.class,
        HopperScreen.class,
        CraftingScreen.class,
        InventoryScreen.class,
        CreativeModeInventoryScreen.class,
        AnvilScreen.class,
        BeaconScreen.class,
        BrewingStandScreen.class,
        CartographyTableScreen.class,
        CrafterScreen.class,
        GrindstoneScreen.class,
        LoomScreen.class,
        MerchantScreen.class,
        SmithingScreen.class,
        StonecutterScreen.class,
        AbstractFurnaceScreen.class
})
public abstract class ContainerScreenBackgroundMixin {
    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true, require = 0)
    private void enough$replacePlainContainerBackground(GuiGraphicsExtractor context,
                                                          int mouseX, int mouseY,
                                                          float delta, CallbackInfo ci) {
        AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
        if (ContainerScreenStyle.replaceBackground(context, screen)) {
            GlassUtil.requestBackdropBlur(context);
            ci.cancel();
        }
    }

    @Inject(method = "extractBackground", at = @At("TAIL"), require = 0)
    private void enough$glazeSpecialContainerBackground(GuiGraphicsExtractor context,
                                                          int mouseX, int mouseY,
                                                          float delta, CallbackInfo ci) {
        AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
        if (CustomTheme.glassScreensEnabled() && CustomTheme.containerGlassBackgroundEnabled()) {
            ContainerScreenStyle.renderBackgroundOverlay(context, screen);
            GlassUtil.requestBackdropBlur(context);
        }
    }
}
