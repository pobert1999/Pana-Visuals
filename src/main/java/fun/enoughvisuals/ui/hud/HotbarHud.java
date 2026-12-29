package fun.enoughvisuals.ui.hud;

import fun.enoughvisuals.systems.hud.HudDesign;
import fun.enoughvisuals.systems.hud.HudElement;
import fun.enoughvisuals.systems.modules.settings.BooleanSetting;
import fun.enoughvisuals.systems.modules.settings.SliderSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Layout and user-facing settings for the custom liquid-glass hotbar. */
public final class HotbarHud extends HudElement {
    public static final float BASE_WIDTH = 214f;
    public static final float BASE_HEIGHT = 22f;

    public final SliderSetting scale = addSetting(HudDesign.scaleSetting());
    public final SliderSetting slotSize = addSetting(new SliderSetting(
            "Размер ячейки", "slot_size", "Размер слота хотбара", 22, 18, 28, 1, " px"));
    public final SliderSetting slotGap = addSetting(new SliderSetting(
            "Расстояние между ячейками", "slot_gap", "Расстояние между слотами", 2, 0, 7, 1, " px"));
    public final SliderSetting opacity = addSetting(new SliderSetting(
            "Прозрачность стекла", "opacity", "Прозрачность фона слотов", 92, 45, 100, 5, "%"));
    public final SliderSetting animationSpeed = addSetting(new SliderSetting(
            "Скорость анимации", "animation_speed", "Скорость перемещения выделения и появления предметов", 100, 50, 180, 10, "%"));
    public final SliderSetting itemScale = addSetting(new SliderSetting(
            "Размер предметов", "item_scale", "Размер иконок предметов", 100, 80, 120, 5, "%"));
    public final SliderSetting rounding = addSetting(new SliderSetting(
            "Скругление", "rounding", "Скругление стеклянных ячеек", 7.5, 4, 11, 0.5, " px"));

    public final BooleanSetting itemPop = addSetting(new BooleanSetting(
            "Анимация предметов", "item_pop", "Плавное увеличение при выборе слота и получении предмета", true));
    public final BooleanSetting smoothSelection = addSetting(new BooleanSetting(
            "Плавная смена слота", "smooth_selection", "Пружинное перемещение рамки выбранного слота", true));
    public final BooleanSetting selectionPulse = addSetting(new BooleanSetting(
            "Пульсация выделения", "selection_pulse", "Мягкий световой пульс активной ячейки", true));
    public final BooleanSetting selectionGlow = addSetting(new BooleanSetting(
            "Подсветка выбранного слота", "selection_glow", "Серебристая подсветка выбранной ячейки", true));
    public final BooleanSetting showOffhand = addSetting(new BooleanSetting(
            "Показывать вторую руку", "show_offhand", "Показывать предмет во второй руке рядом с хотбаром", true));
    public final BooleanSetting showAttackIndicator = addSetting(new BooleanSetting(
            "Индикатор атаки", "attack_indicator", "Показывать перезарядку атаки в крайнем слоте", true));
    public final BooleanSetting showSlotNumbers = addSetting(new BooleanSetting(
            "Номера слотов", "slot_numbers", "Показывать небольшие номера 1–9 на ячейках", false));

    public HotbarHud(float x, float y) {
        super(x, y, BASE_WIDTH, BASE_HEIGHT);
    }

    @Override
    protected void update(float delta) {
        float value = renderScale();
        float slot = slotSizeValue();
        float gap = slotGapValue();
        setWidth((slot * 9f + gap * 8f) * value);
        setHeight(slot * value);
    }

    public float renderScale() {
        return HudDesign.scale(scale);
    }

    public float slotSizeValue() {
        return slotSize.get().floatValue();
    }

    public float slotGapValue() {
        return slotGap.get().floatValue();
    }

    public float opacityValue() {
        return opacity.get().floatValue() / 100f;
    }

    public float animationSpeedValue() {
        return animationSpeed.get().floatValue() / 100f;
    }

    public float itemScaleValue() {
        return itemScale.get().floatValue() / 100f;
    }

    public float roundingValue() {
        return rounding.get().floatValue();
    }

    public boolean itemPopEnabled() { return itemPop.get(); }
    public boolean smoothSelectionEnabled() { return smoothSelection.get(); }
    public boolean selectionPulseEnabled() { return selectionPulse.get(); }
    public boolean selectionGlowEnabled() { return selectionGlow.get(); }
    public boolean showOffhandEnabled() { return showOffhand.get(); }
    public boolean showAttackIndicatorEnabled() { return showAttackIndicator.get(); }
    public boolean showSlotNumbersEnabled() { return showSlotNumbers.get(); }

    @Override
    protected void renderContent(GuiGraphicsExtractor ctx, float x, float y, float w, float h,
                                 float delta, float alpha) {
        // Actual item rendering happens at the vanilla hotbar stage so the
        // item renderer, overlays and attack indicator preserve their order.
    }
}
