package fun.enoughvisuals.ui.hud;

import fun.enoughvisuals.systems.hud.HudDesign;
import fun.enoughvisuals.systems.hud.HudElement;
import fun.enoughvisuals.systems.modules.settings.BooleanSetting;
import fun.enoughvisuals.systems.modules.settings.SliderSetting;
import fun.enoughvisuals.utils.font.CustomFontRenderer;
import fun.enoughvisuals.utils.font.CustomFontRenderer.FontWeight;
import fun.enoughvisuals.utils.render.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/**
 * Compact liquid-glass vital bars: health, food, experience and armor points.
 * Each row is independently toggleable from the HUD editor context menu.
 */
public final class VitalsHud extends HudElement {
    private static final float BASE_WIDTH = 174f;
    private static final float PAD_X = 8f;
    private static final float PAD_Y = 7f;
    private static final float ROW_HEIGHT = 16f;
    private static final float ROW_GAP = 2.5f;

    private final float[] animatedProgress = {1f, 1f, 0f, 0f};

    public final SliderSetting scale = addSetting(HudDesign.scaleSetting());
    public final SliderSetting opacity = addSetting(new SliderSetting(
            "Прозрачность", "opacity", "Прозрачность стеклянной панели и шкал", 92, 45, 100, 5, "%"));
    public final SliderSetting animationSpeed = addSetting(new SliderSetting(
            "Скорость шкал", "animation_speed", "Скорость плавной интерполяции значений", 100, 50, 180, 10, "%"));

    public final BooleanSetting health = addSetting(new BooleanSetting(
            "Здоровье", "health", "Показывать полосу здоровья и поглощения", true));
    public final BooleanSetting hunger = addSetting(new BooleanSetting(
            "Голод", "hunger", "Показывать уровень сытости", true));
    public final BooleanSetting experience = addSetting(new BooleanSetting(
            "Опыт", "experience", "Показывать текущий уровень и прогресс опыта", true));
    public final BooleanSetting armor = addSetting(new BooleanSetting(
            "Броня", "armor", "Показывать очки брони", true));
    public final BooleanSetting smooth = addSetting(new BooleanSetting(
            "Сглаживание", "smooth", "Плавно анимировать изменения полос", true));
    public final BooleanSetting showValues = addSetting(new BooleanSetting(
            "Числовые значения", "show_values", "Показывать значения справа от шкал", true));
    public final BooleanSetting showIcons = addSetting(new BooleanSetting(
            "Иконки", "show_icons", "Показывать короткие подписи HP / FOOD / XP / ARM", true));

    public VitalsHud(float x, float y) {
        super(x, y, BASE_WIDTH, 4f * ROW_HEIGHT + 3f * ROW_GAP + PAD_Y * 2f);
    }

    @Override
    protected void update(float delta) {
        int count = visibleRowCount();
        float s = HudDesign.scale(scale);
        setWidth(BASE_WIDTH * s);
        setHeight((PAD_Y * 2f + count * ROW_HEIGHT
                + Math.max(0, count - 1) * ROW_GAP) * s);
        setContentVisibleTarget(count > 0);
    }

    @Override
    protected void renderContent(GuiGraphicsExtractor ctx, float x, float y, float w, float h,
                                 float delta, float alpha) {
        Minecraft client = Minecraft.getInstance();
        Player player = client.player;
        if (player == null) return;

        int rowCount = visibleRowCount();
        if (rowCount == 0) return;

        float s = HudDesign.scale(scale);
        float panelAlpha = alpha * Mth.clamp(opacity.get().floatValue() / 100f, 0.45f, 1f);
        float speed = Mth.clamp(animationSpeed.get().floatValue() / 100f, 0.5f, 1.8f);
        float rowY = y + PAD_Y * s;
        float trackX = x + (showIcons.get() ? 43f : 12f) * s;
        float valueWidth = showValues.get() ? 34f * s : 5f * s;
        float trackWidth = Math.max(8f * s, w - (trackX - x) - valueWidth - 10f * s);

        HudDesign.drawRounderPanel(ctx, x, y, w, h, 9.5f * s, panelAlpha);

        if (health.get()) {
            float max = Math.max(1f, player.getMaxHealth());
            float current = Math.max(0f, player.getHealth());
            float absorption = Math.max(0f, player.getAbsorptionAmount());
            float ratio = ratio(current + absorption, max + absorption);
            String value = Math.round(current) + "/" + Math.round(max);
            drawRow(ctx, "HP", value, ratio, 0, trackX, trackWidth, rowY,
                    s, panelAlpha, delta, speed);
            rowY += (ROW_HEIGHT + ROW_GAP) * s;
        }

        if (hunger.get()) {
            int food = player.getFoodData().getFoodLevel();
            float ratio = ratio(food, 20f);
            drawRow(ctx, "FOOD", food + "/20", ratio, 1, trackX, trackWidth, rowY,
                    s, panelAlpha, delta, speed);
            rowY += (ROW_HEIGHT + ROW_GAP) * s;
        }

        if (experience.get()) {
            float ratio = Mth.clamp(client.player.experienceProgress, 0f, 1f);
            drawRow(ctx, "XP", "LV " + Math.max(0, client.player.experienceLevel), ratio, 2,
                    trackX, trackWidth, rowY, s, panelAlpha, delta, speed);
            rowY += (ROW_HEIGHT + ROW_GAP) * s;
        }

        if (armor.get()) {
            int points = player.getArmorValue();
            drawRow(ctx, "ARM", points + "/20", ratio(points, 20f), 3,
                    trackX, trackWidth, rowY, s, panelAlpha, delta, speed);
        }
    }

    private void drawRow(GuiGraphicsExtractor ctx, String label, String value, float target,
                         int index, float trackX, float trackWidth, float y, float s,
                         float alpha, float delta, float speed) {
        float progress = smooth.get()
                ? RenderUtil.animate(animatedProgress[index], target, 0.16f * speed, delta)
                : target;
        animatedProgress[index] = Mth.clamp(progress, 0f, 1f);

        if (showIcons.get()) {
            CustomFontRenderer.drawText(ctx, label, trackX - 35f * s, y + 3.2f * s,
                    6f * s, RenderUtil.withAlpha(HudDesign.TEXT_SOFT, alpha * 0.92f),
                    FontWeight.SEMIBOLD);
        }

        float trackY = y + 10.1f * s;
        float trackHeight = 2.7f * s;
        RenderUtil.drawRoundedRectAntialiased(ctx, trackX, trackY, trackWidth, trackHeight,
                trackHeight * 0.5f, RenderUtil.withAlpha(0xFF536171, alpha * 0.42f));
        float fillWidth = Math.max(0f, trackWidth * animatedProgress[index]);
        if (fillWidth > 0.2f * s) {
            RenderUtil.drawRoundedRectAntialiased(ctx, trackX, trackY, fillWidth, trackHeight,
                    trackHeight * 0.5f, RenderUtil.withAlpha(HudDesign.accent(), alpha * 0.96f));
            RenderUtil.drawRoundedRect(ctx, trackX, trackY, fillWidth, 0.55f * s,
                    0.25f * s, RenderUtil.withAlpha(0xFFF7FAFD, alpha * 0.24f));
        }

        if (showValues.get()) {
            CustomFontRenderer.drawRightText(ctx, value, trackX + trackWidth + 5f * s,
                    y + 3.1f * s, 5.8f * s,
                    RenderUtil.withAlpha(HudDesign.TEXT_SOFT, alpha * 0.94f),
                    FontWeight.MEDIUM);
        }
    }

    private int visibleRowCount() {
        return (health.get() ? 1 : 0)
                + (hunger.get() ? 1 : 0)
                + (experience.get() ? 1 : 0)
                + (armor.get() ? 1 : 0);
    }

    public static float ratio(float value, float maximum) {
        if (!Float.isFinite(value) || !Float.isFinite(maximum) || maximum <= 0f) return 0f;
        return Mth.clamp(value / maximum, 0f, 1f);
    }
}
