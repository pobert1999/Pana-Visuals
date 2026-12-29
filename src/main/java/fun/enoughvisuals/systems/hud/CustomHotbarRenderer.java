package fun.enoughvisuals.systems.hud;

import fun.enoughvisuals.systems.modules.api.ModuleManager;
import fun.enoughvisuals.systems.modules.modules.client.HUD;
import fun.enoughvisuals.ui.hud.HotbarHud;
import fun.enoughvisuals.systems.modules.modules.utils.HealingHelper;
import fun.enoughvisuals.systems.modules.modules.utils.LockSlot;
import fun.enoughvisuals.systems.modules.modules.visual.MaceIndicator;
import fun.enoughvisuals.utils.font.CustomFontRenderer;
import fun.enoughvisuals.utils.font.CustomFontRenderer.FontWeight;
import fun.enoughvisuals.utils.render.RenderUtil;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Inventory-HUD styled replacement for the vanilla hotbar. */
public final class CustomHotbarRenderer {
    private static final float[] ITEM_POP = new float[10];

    private static float selectedPosition;
    private static int lastSelected = -1;

    private CustomHotbarRenderer() {
    }

    public static boolean shouldRender() {
        Minecraft client = Minecraft.getInstance();
        HUD hud = ModuleManager.getInstance().get(HUD.class);
        return hud != null
                && hud.isEnabled()
                && Boolean.TRUE.equals(hud.customHotbar.get())
                && client.player != null
                && client.level != null
                && client.options != null
                && !client.gui.hud.isHidden()
                && !client.player.isSpectator()
                && layout() != null;
    }

    public static void render(GuiGraphicsExtractor context, DeltaTracker tickCounter) {
        Minecraft client = Minecraft.getInstance();
        Player player = client.player;
        if (player == null) return;

        HotbarHud layout = layout();
        if (layout == null) return;

        float frameDelta = RenderUtil.getFrameDelta();
        HUD hudModule = ModuleManager.getInstance().get(HUD.class);
        boolean globalAnimations = hudModule == null || hudModule.hotbarAnimations.get();
        float speed = Mth.clamp(layout.animationSpeedValue(), 0.5f, 1.8f);
        float slot = layout.slotSizeValue();
        float gap = layout.slotGapValue();
        float step = slot + gap;
        float width = slot * 9f + gap * 8f;
        float radius = Mth.clamp(layout.roundingValue(), 3f, slot * 0.48f);
        float alpha = layout.opacityValue();
        float scale = layout.renderScale();
        boolean animateItems = layout.itemPopEnabled() && globalAnimations;
        boolean smoothSelection = layout.smoothSelectionEnabled() && globalAnimations;
        boolean showGlow = layout.selectionGlowEnabled();

        int selected = Mth.clamp(player.getInventory().getSelectedSlot(), 0, 8);
        if (lastSelected < 0) {
            selectedPosition = selected;
        } else if (selected != lastSelected && animateItems) {
            ITEM_POP[selected] = 1f;
        }
        lastSelected = selected;
        selectedPosition = smoothSelection
                ? RenderUtil.animate(selectedPosition, selected, 0.24f * speed, frameDelta)
                : selected;
        for (int index = 0; index < ITEM_POP.length; index++) {
            ITEM_POP[index] = animateItems
                    ? RenderUtil.animate(ITEM_POP[index], 0f, 0.14f * speed, frameDelta)
                    : 0f;
        }

        float baseX = layout.getX();
        float baseY = layout.getVisualY();
        context.pose().pushMatrix();
        try {
            context.pose().translate(baseX, baseY);
            context.pose().scale(scale, scale);
            baseX = 0f;
            baseY = 0f;

            for (int index = 0; index < 9; index++) {
                drawSlot(context, index * step, baseY, slot, radius, alpha);
            }

            if (showGlow) {
                float selectionX = selectedPosition * step;
                float pulse = layout.selectionPulseEnabled() && globalAnimations
                        ? 0.5f + 0.5f * (float) Math.sin(System.currentTimeMillis() / 470.0)
                        : 1f;
                HudDesign.drawRounderRect(context, selectionX, baseY, slot, slot, radius,
                        RenderUtil.withAlpha(HudDesign.accent(), alpha * (0.10f + pulse * 0.045f)));
                HudDesign.drawRounderOutline(context, selectionX + 0.45f, baseY + 0.45f,
                        slot - 0.9f, slot - 0.9f, Math.max(2f, radius - 0.45f),
                        0.8f, RenderUtil.withAlpha(RenderUtil.lighten(HudDesign.accent(), 0.25f),
                                alpha * (0.28f + pulse * 0.20f)));
            }
            context.nextStratum();

            for (int index = 0; index < 9; index++) {
                float slotX = index * step;
                ItemStack stack = player.getInventory().getItem(index);
                drawItem(context, tickCounter, player, stack, slotX, baseY,
                        index, slot, layout.itemScaleValue(), ITEM_POP[index], animateItems);
                drawModuleOverlays(context, stack, index, slotX, baseY, slot, radius);
                if (layout.showSlotNumbersEnabled() && stack.isEmpty()) {
                    context.text(client.font, Integer.toString(index + 1),
                            Math.round(slotX + 3f), Math.round(baseY + 3f),
                            RenderUtil.withAlpha(0xFFBBC4CF, alpha * 0.60f));
                }
            }

            ItemStack offhand = player.getOffhandItem();
            HumanoidArm offhandArm = player.getMainArm().getOpposite();
            if (layout.showOffhandEnabled() && !offhand.isEmpty()) {
                float offhandX = offhandArm == HumanoidArm.LEFT ? baseX - step : baseX + width + gap;
                drawSlot(context, offhandX, baseY, slot, radius, alpha);
                drawItem(context, tickCounter, player, offhand, offhandX, baseY,
                        9, slot, layout.itemScaleValue(), ITEM_POP[9], animateItems);
                drawModuleOverlays(context, offhand, -1, offhandX, baseY, slot, radius);
            }

            if (layout.showAttackIndicatorEnabled()
                    && client.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR) {
                float progress = player.getAttackStrengthScale(0f);
                if (progress < 1f) {
                    float indicatorX = offhandArm == HumanoidArm.RIGHT
                            ? baseX - step : baseX + width + gap;
                    drawAttackIndicator(context, indicatorX, baseY, slot, radius, alpha, progress);
                }
            }
        } finally {
            context.pose().popMatrix();
        }
    }

    private static HotbarHud layout() {
        HudElement element = DragAndDrop.getInstance().getActiveElementByTypeId("custom_hotbar");
        return element instanceof HotbarHud hotbar ? hotbar : null;
    }

    private static void drawSlot(GuiGraphicsExtractor context, float x, float y,
                                 float slot, float radius, float alpha) {
        HudDesign.drawItemSlot(context, x, y, slot, alpha, true);
    }

    private static void drawItem(GuiGraphicsExtractor context, DeltaTracker tickCounter,
                                 Player player, ItemStack stack, float slotX, float slotY,
                                 int seed, float slotSize, float configuredScale,
                                 float selectionPop, boolean animateItems) {
        if (stack == null || stack.isEmpty()) return;
        float bobbing = animateItems ? Math.max(0f,
                stack.getPopTime() - tickCounter.getGameTimeDeltaPartialTick(false)) : 0f;
        float vanillaPop = Mth.clamp(bobbing / 5f, 0f, 1f);
        float pop = animateItems ? Math.max(selectionPop, vanillaPop) : 0f;
        float itemScale = Mth.clamp(configuredScale, 0.8f, 1.2f)
                * (1f + 0.13f * RenderUtil.easeOutBack(pop));
        float itemOffset = slotSize * 0.5f;

        context.pose().pushMatrix();
        try {
            context.pose().translate(slotX + itemOffset, slotY + itemOffset);
            context.pose().scale(itemScale, itemScale);
            context.pose().translate(-8f, -8f);
            context.item(player, stack, 0, 0, seed + 1);
        } finally {
            context.pose().popMatrix();
        }

        context.itemDecorations(Minecraft.getInstance().font, stack,
                Math.round(slotX + 1f), Math.round(slotY + 1f));
    }

    private static void drawModuleOverlays(GuiGraphicsExtractor context, ItemStack stack, int slot,
                                           float slotX, float slotY, float size, float radius) {
        if (stack == null || stack.isEmpty()) return;
        LockSlot lockSlot = LockSlot.getInstance();
        if (slot >= 0 && lockSlot != null && lockSlot.isEnabled() && lockSlot.isLocked(slot)) {
            drawColoredOverlay(context, slotX, slotY, size, radius, 0x60FF0000);
            return;
        }

        HealingHelper healing = HealingHelper.getInstance();
        if (healing != null && healing.isEnabled()) {
            int color = healing.colorForStack(stack);
            if ((color >>> 24) != 0) drawColoredOverlay(context, slotX, slotY, size, radius, color);
        }

        MaceIndicator mace = MaceIndicator.getInstance();
        if (mace != null && mace.isEnabled()) {
            int color = mace.colorForStack(stack);
            if ((color >>> 24) != 0) drawColoredOverlay(context, slotX, slotY, size, radius, color);
        }
    }

    private static void drawColoredOverlay(GuiGraphicsExtractor context, float slotX, float slotY,
                                           float size, float radius, int color) {
        HudDesign.drawRounderRect(context, slotX + 1f, slotY + 1f,
                size - 2f, size - 2f, Math.max(1f, radius - 1f), color);
    }

    private static void drawAttackIndicator(GuiGraphicsExtractor context, float x, float y,
                                            float size, float radius, float alpha, float progress) {
        drawSlot(context, x, y, size, radius, alpha);
        RenderUtil.drawCrispSquircleProgressOutline(context, x + 1.25f, y + 1.25f,
                size - 2.5f, size - 2.5f, Math.max(1f, radius - 0.75f),
                1.15f, Mth.clamp(progress, 0f, 1f),
                RenderUtil.withAlpha(HudDesign.accent(), alpha));
    }
}
