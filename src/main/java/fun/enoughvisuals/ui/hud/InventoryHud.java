package fun.enoughvisuals.ui.hud;

import fun.enoughvisuals.systems.hud.HudDesign;
import fun.enoughvisuals.systems.modules.api.ModuleManager;
import fun.enoughvisuals.systems.modules.modules.client.HUD;
import fun.enoughvisuals.systems.hud.HudElement;
import fun.enoughvisuals.systems.modules.settings.BooleanSetting;
import fun.enoughvisuals.systems.modules.settings.SliderSetting;
import fun.enoughvisuals.utils.render.GuiAlphaLayer;
import fun.enoughvisuals.utils.render.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Configurable liquid-glass 9-column inventory preview for the in-game HUD. */
public final class InventoryHud extends HudElement {
    private static final float SLOT = 22f;
    private static final float GAP = 2f;
    private static final float BASE_WIDTH = SLOT * 9f + GAP * 8f;

    private final float[] itemReveal = new float[36];
    private boolean revealInitialized;

    public final SliderSetting scale = addSetting(HudDesign.scaleSetting());
    public final SliderSetting slotSize = addSetting(new SliderSetting(
            "Размер ячейки", "slot_size", "Размер слота инвентаря", 22, 18, 28, 1, " px"));
    public final SliderSetting slotGap = addSetting(new SliderSetting(
            "Расстояние", "slot_gap", "Промежуток между ячейками", 2, 0, 7, 1, " px"));
    public final SliderSetting opacity = addSetting(new SliderSetting(
            "Прозрачность", "opacity", "Прозрачность стеклянных слотов", 90, 40, 100, 5, "%"));
    public final SliderSetting animationSpeed = addSetting(new SliderSetting(
            "Скорость анимации", "animation_speed", "Скорость появления предметов", 100, 50, 180, 10, "%"));

    public final BooleanSetting hotbar = addSetting(new BooleanSetting(
            "Показывать хотбар", "hotbar", "Добавляет четвёртый ряд хотбара", false));
    public final BooleanSetting showEmptySlots = addSetting(new BooleanSetting(
            "Пустые ячейки", "show_empty_slots", "Показывать пустые стеклянные ячейки", true));
    public final BooleanSetting itemAnimations = addSetting(new BooleanSetting(
            "Анимация предметов", "item_animations", "Плавное появление и увеличение предметов", true));
    public final BooleanSetting highlightSelectedHotbar = addSetting(new BooleanSetting(
            "Выделять выбранный слот", "highlight_selected", "Подсвечивать выбранный слот в четвёртом ряду", true));

    public InventoryHud(float x, float y) {
        super(x, y, BASE_WIDTH, SLOT * 3f + GAP * 2f);
    }

    @Override
    protected void update(float delta) {
        float s = HudDesign.scale(scale);
        float slot = slotSizeValue();
        float gap = slotGapValue();
        int rows = hotbar.get() ? 4 : 3;
        setWidth((slot * 9f + gap * 8f) * s);
        setHeight((slot * rows + gap * (rows - 1)) * s);
    }

    @Override
    protected void renderContent(GuiGraphicsExtractor ctx, float x, float y, float w, float h,
                                 float delta, float alpha) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) return;

        float s = HudDesign.scale(scale);
        float slot = slotSizeValue();
        float gap = slotGapValue();
        float opacityFactor = Mth.clamp(opacity.get().floatValue() / 100f, 0.40f, 1f);
        float speed = Mth.clamp(animationSpeed.get().floatValue() / 100f, 0.5f, 1.8f);
        HUD hudModule = ModuleManager.getInstance().get(HUD.class);
        boolean globalAnimations = hudModule == null || hudModule.inventoryAnimations.get();
        boolean animateItems = itemAnimations.get() && globalAnimations;
        int rows = hotbar.get() ? 4 : 3;
        Inventory inventory = client.player.getInventory();

        if (!revealInitialized) {
            java.util.Arrays.fill(itemReveal, 1f);
            revealInitialized = true;
        }

        // Update only 36 cheap scalar animation values; item drawing remains one
        // batched GUI alpha layer, avoiding a separate framebuffer/layer per slot.
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < 9; column++) {
                int index = row < 3 ? 9 + row * 9 + column : column;
                float target = inventory.getItem(index).isEmpty() ? 0f : 1f;
                itemReveal[index] = animateItems
                        ? RenderUtil.animate(itemReveal[index], target, 0.20f * speed, delta)
                        : target;
            }
        }

        int selectedSlot = inventory.getSelectedSlot();
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < 9; column++) {
                int index = row < 3 ? 9 + row * 9 + column : column;
                ItemStack stack = inventory.getItem(index);
                boolean selected = row == 3 && highlightSelectedHotbar.get() && column == selectedSlot;
                float slotX = x + column * (slot + gap) * s;
                float slotY = y + row * (slot + gap) * s;
                boolean visible = showEmptySlots.get() || !stack.isEmpty()
                        || itemReveal[index] > 0.02f || selected;
                if (!visible) continue;

                float cellAlpha = alpha * opacityFactor;
                HudDesign.drawItemSlot(ctx, slotX, slotY, slot * s, cellAlpha, true);
                if (selected) {
                    HudDesign.drawRounderRect(ctx, slotX + 0.6f * s, slotY + 0.6f * s,
                            slot * s - 1.2f * s, slot * s - 1.2f * s,
                            Math.max(2f, slot * 0.32f) * s,
                            RenderUtil.withAlpha(HudDesign.accent(), cellAlpha * 0.12f));
                    HudDesign.drawRounderOutline(ctx, slotX + 0.55f * s, slotY + 0.55f * s,
                            slot * s - 1.1f * s, slot * s - 1.1f * s,
                            Math.max(2f, slot * 0.32f) * s, 0.8f * s,
                            RenderUtil.withAlpha(RenderUtil.lighten(HudDesign.accent(), 0.25f), cellAlpha * 0.58f));
                }
            }
        }

        GuiAlphaLayer.render(ctx, alpha * opacityFactor, () -> {
            for (int row = 0; row < rows; row++) {
                for (int column = 0; column < 9; column++) {
                    int index = row < 3 ? 9 + row * 9 + column : column;
                    ItemStack stack = inventory.getItem(index);
                    float reveal = itemReveal[index];
                    if (stack.isEmpty() || reveal <= 0.02f) continue;
                    float slotX = x + column * (slot + gap) * s;
                    float slotY = y + row * (slot + gap) * s;
                    float pop = animateItems ? RenderUtil.easeOutBack(reveal) : 1f;
                    float itemScale = 0.86f + 0.14f * pop;
                    drawStack(ctx, client, stack, slotX + slot * 0.5f * s,
                            slotY + slot * 0.5f * s, s * itemScale);
                }
            }
        });
    }

    private float slotSizeValue() {
        return Mth.clamp(slotSize.get().floatValue(), 18f, 28f);
    }

    private float slotGapValue() {
        return Mth.clamp(slotGap.get().floatValue(), 0f, 7f);
    }

    private static void drawStack(GuiGraphicsExtractor ctx, Minecraft client, ItemStack stack,
                                  float centerX, float centerY, float scale) {
        ctx.pose().pushMatrix();
        try {
            ctx.pose().translate(centerX, centerY);
            ctx.pose().scale(scale, scale);
            ctx.pose().translate(-8f, -8f);
            ctx.item(stack, 0, 0);
            ctx.itemDecorations(client.font, stack, 0, 0);
        } finally {
            ctx.pose().popMatrix();
        }
    }
}
