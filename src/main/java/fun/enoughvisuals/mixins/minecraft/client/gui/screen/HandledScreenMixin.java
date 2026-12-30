package fun.enoughvisuals.mixins.minecraft.client.gui.screen;

import fun.enoughvisuals.systems.modules.modules.utils.LockSlot;
import fun.enoughvisuals.mixins.accessors.HandledScreenAccessor;
import fun.enoughvisuals.ui.screen.ContainerScreenStyle;
import fun.enoughvisuals.systems.modules.modules.visual.Cooldowns;
import fun.enoughvisuals.systems.modules.modules.visual.MouseParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import com.mojang.blaze3d.platform.InputConstants;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class HandledScreenMixin {

    @Shadow
    protected Slot hoveredSlot;

    @Shadow protected int titleLabelX;
    @Shadow protected int titleLabelY;
    @Shadow protected int inventoryLabelX;
    @Shadow protected int inventoryLabelY;
    @Shadow @Final protected net.minecraft.network.chat.Component playerInventoryTitle;

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void enough$renderCooldowns(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
        ContainerScreenStyle.renderFrame(context, screen);
        Cooldowns.renderInventoryOverlay(context, delta, screen);
        MouseParticles.renderScreen(context, mouseX, mouseY, delta);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void onMouseClicked(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        int button = event.button();
        LockSlot module = LockSlot.getInstance();
        if (module != null && module.isEnabled() && button == InputConstants.MOUSE_BUTTON_MIDDLE) {

            // Получаем настоящий индекс
            int trueIndex = module.getTruePlayerSlotIndex(this.hoveredSlot);

            if (trueIndex != -1) {
                module.toggleLock(trueIndex);
                cir.setReturnValue(true); // Отменяем ванильный клик
            }
        }
    }

    @Inject(method = "extractLabels", at = @At("HEAD"), cancellable = true, require = 0)
    private void enough$drawSilverContainerLabels(GuiGraphicsExtractor context, int mouseX,
                                                   int mouseY, CallbackInfo ci) {
        if (!fun.enoughvisuals.systems.modules.modules.client.CustomTheme.glassScreensEnabled()
                || (!fun.enoughvisuals.systems.modules.modules.client.CustomTheme.containerGlassBackgroundEnabled()
                && !fun.enoughvisuals.systems.modules.modules.client.CustomTheme.containerSlotFramesEnabled())) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        context.text(client.font, ((AbstractContainerScreen<?>) (Object) this).getTitle(),
                titleLabelX, titleLabelY, 0xFFE7EDF4, true);
        context.text(client.font, playerInventoryTitle,
                inventoryLabelX, inventoryLabelY, 0xFFAEB9C7, true);
        ci.cancel();
    }

    @Inject(method = "extractSlot", at = @At("HEAD"))
    private void enough$drawGlassSlotBackground(GuiGraphicsExtractor context, Slot slot,
                                                 int mouseX, int mouseY, CallbackInfo ci) {
        ContainerScreenStyle.renderSlotBackground(context,
                (AbstractContainerScreen<?>) (Object) this,
                slot.x, slot.y, slot == hoveredSlot);
    }

    // Рисуем красный оверлей на заблокированных слотах
    @Inject(method = "extractSlot", at = @At("TAIL"))
    private void onDrawSlot(GuiGraphicsExtractor context, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
        LockSlot module = LockSlot.getInstance();
        boolean isLocked = false;
        if (module != null && module.isEnabled()) {
            int trueIndex = module.getTruePlayerSlotIndex(slot);
            if (trueIndex != -1 && module.isLocked(trueIndex)) {
                context.pose().pushMatrix();
                context.pose().translate(0f, 0f); // Рисуем поверх предмета в креативе
                context.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, 0x60FF0000);
                context.pose().popMatrix();
                isLocked = true;
            }
        }

        if (!isLocked) {
            net.minecraft.world.item.ItemStack stack = slot.getItem();
            if (stack != null && !stack.isEmpty()) {
                fun.enoughvisuals.systems.modules.modules.utils.HealingHelper healingHelper = fun.enoughvisuals.systems.modules.modules.utils.HealingHelper.getInstance();
                if (healingHelper != null && healingHelper.isEnabled()) {
                    int color = healingHelper.colorForStack(stack);
                    if ((color & 0xFF000000) != 0) {
                        context.pose().pushMatrix();
                        context.pose().translate(0f, 0f);
                        context.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, color);
                        context.pose().popMatrix();
                    }
                }

                fun.enoughvisuals.systems.modules.modules.visual.MaceIndicator maceIndicator = fun.enoughvisuals.systems.modules.modules.visual.MaceIndicator.getInstance();
                if (maceIndicator != null && maceIndicator.isEnabled()) {
                    int color = maceIndicator.colorForStack(stack);
                    if ((color & 0xFF000000) != 0) {
                        context.pose().pushMatrix();
                        context.pose().translate(0f, 0f);
                        context.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, color);
                        context.pose().popMatrix();
                    }
                }
            }
        }
        ContainerScreenStyle.renderSlot(context, (AbstractContainerScreen<?>) (Object) this,
                slot.x, slot.y, slot == hoveredSlot);
    }

    @Inject(method = "extractSlotHighlightBack", at = @At("HEAD"), cancellable = true, require = 0)
    private void enough$replaceVanillaSlotHighlightBack(GuiGraphicsExtractor context, CallbackInfo ci) {
        if (ContainerScreenStyle.replaceVanillaSlotHighlight()) {
            ci.cancel();
        }
    }

    @Inject(method = "extractSlotHighlightFront", at = @At("HEAD"), cancellable = true, require = 0)
    private void enough$replaceVanillaSlotHighlightFront(GuiGraphicsExtractor context, CallbackInfo ci) {
        if (ContainerScreenStyle.replaceVanillaSlotHighlight()) {
            ci.cancel();
        }
    }

    @Inject(method = "extractTooltip", at = @At("HEAD"), cancellable = true)
    private void enough$suppressShulkerVanillaTooltip(GuiGraphicsExtractor context, int mouseX, int mouseY, CallbackInfo ci) {
        fun.enoughvisuals.systems.modules.modules.visual.ShulkerPreview module = fun.enoughvisuals.systems.modules.modules.visual.ShulkerPreview.getInstance();
        if (module == null || !module.isEnabled() || !module.shouldShow()) {
            return;
        }
        if (hoveredSlot == null) {
            return;
        }
        net.minecraft.world.item.ItemStack stack = hoveredSlot.getItem();
        net.minecraft.world.item.component.ItemContainerContents container = module.extractContainer(stack);
        if (container == null) {
            return;
        }
        ci.cancel();
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void enough$drawShulkerPreview(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        fun.enoughvisuals.systems.modules.modules.visual.ShulkerPreview module = fun.enoughvisuals.systems.modules.modules.visual.ShulkerPreview.getInstance();
        if (module == null || !module.isEnabled() || !module.shouldShow()) {
            return;
        }
        if (hoveredSlot == null) {
            return;
        }
        net.minecraft.world.item.ItemStack stack = hoveredSlot.getItem();
        net.minecraft.world.item.component.ItemContainerContents container = module.extractContainer(stack);
        if (container == null) {
            return;
        }
        module.renderPreview(context, mouseX, mouseY, container, stack);
    }

    // Keep the slot-lock hint anchored to the active container instead of a
    // fixed 515x220 coordinate that disappears at common GUI scales.
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void enough$renderResponsiveLockHint(GuiGraphicsExtractor context,
                                                   int mouseX, int mouseY, float delta,
                                                   CallbackInfo ci) {
        LockSlot module = LockSlot.getInstance();
        if (context == null || module == null || !module.isEnabled()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
        HandledScreenAccessor accessor = (HandledScreenAccessor) screen;
        int textWidth = mc.font.width("СКМ — блокировка слота");
        int x = ContainerScreenStyle.centeredHintX(
                mc.getWindow().getGuiScaledWidth(),
                accessor.enough$getX(), accessor.enough$getImageWidth(), textWidth);
        int y = ContainerScreenStyle.boundedHintY(
                mc.getWindow().getGuiScaledHeight(),
                accessor.enough$getY(), accessor.enough$getImageHeight(), mc.font.lineHeight);
        context.text(mc.font, "СКМ — блокировка слота", x, y, 0xFFE5EBF2);
    }
}
