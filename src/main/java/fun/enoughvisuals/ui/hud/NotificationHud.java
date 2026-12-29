package fun.enoughvisuals.ui.hud;

import fun.enoughvisuals.systems.hud.HudDesign;
import fun.enoughvisuals.systems.hud.HudElement;
import fun.enoughvisuals.systems.hud.HudListAnimator;
import fun.enoughvisuals.systems.hud.HudMotion;
import fun.enoughvisuals.systems.hud.HudNotificationCenter;
import fun.enoughvisuals.systems.hud.HudNotificationCenter.Notification;
import fun.enoughvisuals.systems.hud.HudNotificationCenter.Type;
import fun.enoughvisuals.systems.modules.api.ModuleManager;
import fun.enoughvisuals.systems.modules.modules.client.HUD;
import fun.enoughvisuals.systems.modules.settings.BooleanSetting;
import fun.enoughvisuals.systems.modules.settings.SliderSetting;
import fun.enoughvisuals.utils.font.CustomFontRenderer;
import fun.enoughvisuals.utils.font.CustomFontRenderer.FontWeight;
import fun.enoughvisuals.utils.font.HudIcons;
import fun.enoughvisuals.utils.render.RenderUtil;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;

/** Main/HUD notification stack with independently configurable liquid-glass motion. */
public final class NotificationHud extends HudElement {
    private static final float BASE_WIDTH = 170f;
    private static final float MAX_WIDTH = 310f;
    private static final float ROW_HEIGHT = 23f;
    private static final float ROW_STEP = 30.5f;
    private static final float TOGGLE_WIDTH = 18f;
    private static final float TOGGLE_HEIGHT = 9f;

    private static final List<Notification> PREVIEW = List.of(
            preview(-1, Type.INFO, "Пример уведомления"),
            preview(-2, Type.MODULE_ENABLED, "Включено Animations"),
            preview(-3, Type.MODULE_DISABLED, "Выключено Animations")
    );

    public final SliderSetting scale = addSetting(HudDesign.scaleSetting());
    public final SliderSetting opacity = addSetting(new SliderSetting(
            "Прозрачность", "opacity", "Прозрачность карточек уведомлений", 94, 45, 100, 5, "%"));
    public final SliderSetting animationSpeed = addSetting(new SliderSetting(
            "Скорость анимации", "animation_speed", "Скорость появления и перестановки карточек", 100, 50, 180, 10, "%"));
    public final SliderSetting visibleCount = addSetting(new SliderSetting(
            "Количество карточек", "visible_count", "Сколько последних уведомлений отображать одновременно", 4, 1, 5, 1));
    public final BooleanSetting showIcons = addSetting(new BooleanSetting(
            "Иконки", "show_icons", "Показывать иконки типов уведомлений", true));
    public final BooleanSetting showModuleToggle = addSetting(new BooleanSetting(
            "Переключатели модулей", "show_module_toggle", "Показывать состояние включения у уведомлений модулей", true));
    public final BooleanSetting marqueeText = addSetting(new BooleanSetting(
            "Бегущая строка", "marquee_text", "Прокручивать длинный текст вместо обрезания", true));

    private final HudListAnimator animator = new HudListAnimator();
    private final Map<String, Notification> visuals = new LinkedHashMap<>();
    private final Map<String, HudMotion.Spring> stackPositions = new LinkedHashMap<>();

    public NotificationHud(float x, float y) {
        super(x, y, BASE_WIDTH, ROW_HEIGHT);
    }

    @Override
    protected void update(float delta) {
        boolean chat = Minecraft.getInstance().gui.screen() instanceof ChatScreen;
        List<Notification> incoming = HudNotificationCenter.active();
        if (incoming.isEmpty() && chat) incoming = PREVIEW;
        int limit = Math.max(1, Math.min(5, visibleCount.get().intValue()));
        if (incoming.size() > limit) {
            incoming = incoming.subList(incoming.size() - limit, incoming.size());
        }

        List<String> keys = new ArrayList<>();
        for (Notification notification : incoming) {
            keys.add(notification.key());
            visuals.put(notification.key(), notification);
        }

        float frameDelta = RenderUtil.getFrameDelta();
        float speed = Math.max(0.5f, Math.min(1.8f, animationSpeed.get().floatValue() / 100f));
        HUD hudModule = ModuleManager.getInstance().get(HUD.class);
        boolean globalAnimations = hudModule == null || hudModule.notificationAnimations.get();
        float animationDelta = globalAnimations ? frameDelta * speed : 1f;

        animator.update(keys, ROW_STEP, animationDelta);
        visuals.keySet().removeIf(key -> animator.rows().stream()
                .noneMatch(row -> row.key().equals(key)));
        List<HudListAnimator.Row> visualRows = orderedRows();
        for (int index = 0; index < visualRows.size(); index++) {
            HudListAnimator.Row row = visualRows.get(index);
            float target = index * ROW_STEP;
            stackPositions.computeIfAbsent(row.key(), ignored -> new HudMotion.Spring(target))
                    .step(target, animationDelta);
        }
        stackPositions.keySet().removeIf(key -> visualRows.stream()
                .noneMatch(row -> row.key().equals(key)));
        setContentVisibleTarget(!animator.rows().isEmpty() || !incoming.isEmpty());

        float s = HudDesign.scale(scale, 0.90f);
        float lastPosition = -ROW_STEP;
        for (HudListAnimator.Row row : visualRows) {
            HudMotion.Spring position = stackPositions.get(row.key());
            float springPosition = position == null ? lastPosition + ROW_STEP : position.value();
            lastPosition = Math.max(springPosition, lastPosition + ROW_STEP);
        }
        float rowsHeight = visualRows.isEmpty() ? ROW_HEIGHT : ROW_HEIGHT + Math.max(0f, lastPosition);
        setWidth(requiredBaseWidth(visualRows) * s);
        setHeight(rowsHeight * s);
        setX((HudElement.hudScreenWidth() - getWidth()) * 0.5f);
    }

    @Override
    protected void renderContent(GuiGraphicsExtractor ctx, float x, float y, float w, float h,
                                 float delta, float alpha) {
        float s = HudDesign.scale(scale, 0.90f);
        float opacityAlpha = alpha * Math.max(0.45f,
                Math.min(1f, opacity.get().floatValue() / 100f));
        float previousPosition = -ROW_STEP;

        HUD hudModule = ModuleManager.getInstance().get(HUD.class);
        boolean globalAnimations = hudModule == null || hudModule.notificationAnimations.get();

        for (HudListAnimator.Row row : orderedRows()) {
            Notification notification = visuals.get(row.key());
            if (notification == null) continue;
            float visibility = RenderUtil.easeOutQuart(row.visibility());
            float rowAlpha = opacityAlpha * visibility;
            HudMotion.Spring position = stackPositions.get(row.key());
            float springPosition = position == null ? previousPosition + ROW_STEP : position.value();
            float visualPosition = Math.max(springPosition, previousPosition + ROW_STEP);
            previousPosition = visualPosition;
            float rowY = y + visualPosition * s;
            float rowWidth = w;
            float rowX = x + (w - rowWidth) * 0.5f;
            float centerX = rowX + rowWidth * 0.5f;
            float centerY = rowY + ROW_HEIGHT * 0.5f * s;

            ctx.pose().pushMatrix();
            ctx.pose().translate(centerX, centerY);
            float scaleIn = !globalAnimations ? 1f : row.present()
                    ? 1.28f - 0.28f * visibility
                    : 0.96f + 0.04f * visibility;
            ctx.pose().scale(scaleIn, scaleIn);
            ctx.pose().translate(-centerX, -centerY);
            drawNotification(ctx, notification, rowX, rowY, rowWidth, s, rowAlpha,
                    showIcons.get(), showModuleToggle.get(), marqueeText.get());
            ctx.pose().popMatrix();
        }
    }

    private List<HudListAnimator.Row> orderedRows() {
        Map<String, HudListAnimator.Row> byKey = new LinkedHashMap<>();
        for (HudListAnimator.Row row : animator.rows()) byKey.put(row.key(), row);
        List<HudListAnimator.Row> result = new ArrayList<>();
        for (String key : visuals.keySet()) {
            HudListAnimator.Row row = byKey.get(key);
            if (row != null) result.add(row);
        }
        return result;
    }

    private float requiredBaseWidth(List<HudListAnimator.Row> rows) {
        float required = BASE_WIDTH;
        boolean icons = showIcons.get();
        boolean moduleToggle = showModuleToggle.get();
        for (HudListAnimator.Row row : rows) {
            Notification notification = visuals.get(row.key());
            if (notification == null) continue;
            boolean moduleState = notification.type() == Type.MODULE_ENABLED
                    || notification.type() == Type.MODULE_DISABLED;
            float chrome = (icons ? 44f : 14f) + (moduleToggle && moduleState ? 25f : 0f);
            float textWidth = CustomFontRenderer.getTextWidth(cleanText(notification.text()),
                    7f, FontWeight.MEDIUM);
            required = Math.max(required, chrome + textWidth + 4f);
        }
        float screenLimit = Math.max(BASE_WIDTH, HudElement.hudScreenWidth() - 16f);
        return Math.min(required, Math.min(MAX_WIDTH, screenLimit));
    }

    private static void drawNotification(GuiGraphicsExtractor ctx, Notification notification,
                                         float x, float y, float width, float s, float alpha,
                                         boolean showIcons, boolean showModuleToggle, boolean marquee) {
        float radius = 9f * s;
        HudDesign.drawRounderPanel(ctx, x, y, width, ROW_HEIGHT * s, radius, alpha);
        HudDesign.drawRounderOutline(ctx, x, y, width, ROW_HEIGHT * s, radius,
                0.5f * s, RenderUtil.withAlpha(HudDesign.DIVIDER, alpha));

        boolean moduleState = notification.type() == Type.MODULE_ENABLED
                || notification.type() == Type.MODULE_DISABLED;
        if (showIcons) {
            HudDesign.drawRounderRect(ctx, x + 30f * s, y + 5f * s,
                    0.8f * s, 13f * s, 0.4f * s,
                    RenderUtil.withAlpha(HudDesign.DIVIDER, alpha * 0.82f));
            int iconColor = notification.type() == Type.WARNING
                    ? HudDesign.DANGER : HudDesign.accent();
            boolean compactModuleIcon = moduleState;
            float iconSize = compactModuleIcon ? 11f * s : 14f * s;
            float iconX = compactModuleIcon ? x + 9.5f * s : x + 8f * s;
            float iconY = compactModuleIcon ? y + 6f * s : y + 4.5f * s;
            CustomFontRenderer.drawText(ctx, icon(notification.type()),
                    iconX, iconY, iconSize,
                    RenderUtil.withAlpha(iconColor, alpha), FontWeight.HUD_ICONS);
        }

        String text = cleanText(notification.text());
        float textX = x + (showIcons ? 37f : 8f) * s;
        float textY = y + 7f * s;
        float textSize = 7f * s;
        boolean showToggle = moduleState && showModuleToggle;
        if (showToggle) {
            drawToggle(ctx, x + width - 25f * s, y + 7f * s,
                    notification.type() == Type.MODULE_ENABLED, s, alpha);
        }
        float reserved = (showIcons ? 44f : 14f) + (showToggle ? 29f : 0f);
        float maxWidth = Math.max(8f * s, width - reserved * s);
        if (moduleState) {
            drawModuleStateText(ctx, text, textX, textY, maxWidth, textSize, alpha,
                    notification.type() == Type.MODULE_ENABLED);
            return;
        }
        if (notification.type() == Type.CONFIG) {
            drawSplitText(ctx, text, textX, textY, maxWidth, textSize, alpha, notification.type(), marquee);
            return;
        }

        int textColor = notification.type() == Type.WARNING
                ? HudDesign.DANGER : HudDesign.TEXT;
        drawTextOrMarquee(ctx, text, textX, textY, maxWidth, textSize,
                RenderUtil.withAlpha(textColor, alpha), marquee);
    }

    private static void drawToggle(GuiGraphicsExtractor ctx, float x, float y,
                                   boolean enabled, float s, float alpha) {
        float width = TOGGLE_WIDTH * s;
        float height = TOGGLE_HEIGHT * s;
        int trackColor = enabled ? HudDesign.accent() : HudDesign.TRACK;
        drawCapsule(ctx, x, y, width, height,
                RenderUtil.withAlpha(trackColor, alpha * (enabled ? 0.84f : 0.88f)));
        drawCapsuleOutline(ctx, x, y, width, height, 0.45f * s,
                RenderUtil.withAlpha(0xFFFFFFFF, alpha * 0.07f));
        float knobWidth = 7.25f * s;
        float knobHeight = 5.25f * s;
        float knobInset = 1.25f * s;
        float knobX = enabled ? x + width - knobWidth - knobInset : x + knobInset;
        float knobY = y + (height - knobHeight) * 0.5f;
        drawCapsule(ctx, knobX, knobY, knobWidth, knobHeight,
                RenderUtil.withAlpha(0xFFFFFFFF, alpha * (enabled ? 0.98f : 0.74f)));
    }

    private static void drawCapsule(GuiGraphicsExtractor ctx, float x, float y,
                                    float width, float height, int color) {
        float previous = RenderUtil.pushSquircleExponent(2f);
        try {
            RenderUtil.drawRoundedRectAntialiased(ctx, x, y, width, height, height * 0.5f, color);
        } finally {
            RenderUtil.restoreSquircleExponent(previous);
        }
    }

    private static void drawCapsuleOutline(GuiGraphicsExtractor ctx, float x, float y,
                                           float width, float height, float lineWidth, int color) {
        float previous = RenderUtil.pushSquircleExponent(2f);
        try {
            RenderUtil.drawRoundedOutline(ctx, x, y, width, height,
                    height * 0.5f, lineWidth, color);
        } finally {
            RenderUtil.restoreSquircleExponent(previous);
        }
    }

    private static void drawModuleStateText(GuiGraphicsExtractor ctx, String text, float x, float y,
                                            float maxWidth, float size, float alpha,
                                            boolean enabled) {
        String module = text.replaceFirst("^(Включено|Выключено)\\s+", "").trim();
        String suffix = enabled ? " включён" : " выключен";
        float suffixWidth = CustomFontRenderer.getTextWidth(suffix, size, FontWeight.MEDIUM);
        module = CustomFontRenderer.trimToWidth(module,
                Math.max(8f, maxWidth - suffixWidth), size, FontWeight.MEDIUM);
        CustomFontRenderer.drawText(ctx, module, x, y, size,
                RenderUtil.withAlpha(HudDesign.accent(), alpha), FontWeight.MEDIUM);
        float moduleWidth = CustomFontRenderer.getTextWidth(module, size, FontWeight.MEDIUM);
        CustomFontRenderer.drawText(ctx, suffix, x + moduleWidth, y, size,
                RenderUtil.withAlpha(HudDesign.TEXT_DIM, alpha), FontWeight.MEDIUM);
    }

    private static void drawSplitText(GuiGraphicsExtractor ctx, String text, float x, float y,
                                      float maxWidth, float size, float alpha, Type type,
                                      boolean marquee) {
        String prefix;
        if (type == Type.CONFIG) {
            int lastSpace = text.lastIndexOf(' ');
            prefix = lastSpace > 0 ? text.substring(0, lastSpace + 1) : text;
        } else {
            prefix = text;
        }
        String tail = text.substring(Math.min(prefix.length(), text.length()));
        float total = CustomFontRenderer.getTextWidth(text, size, FontWeight.MEDIUM);
        if (total > maxWidth) {
            drawTextOrMarquee(ctx, text, x, y, maxWidth, size,
                    RenderUtil.withAlpha(HudDesign.TEXT, alpha), marquee);
            return;
        }
        CustomFontRenderer.drawText(ctx, prefix, x, y, size,
                RenderUtil.withAlpha(HudDesign.TEXT, alpha), FontWeight.MEDIUM);
        float prefixWidth = CustomFontRenderer.getTextWidth(prefix, size, FontWeight.MEDIUM);
        CustomFontRenderer.drawText(ctx, tail, x + prefixWidth, y, size,
                RenderUtil.withAlpha(HudDesign.TEXT_DIM, alpha), FontWeight.MEDIUM);
    }

    private static void drawTextOrMarquee(GuiGraphicsExtractor ctx, String text, float x, float y,
                                          float maxWidth, float size, int color, boolean marquee) {
        if (marquee && CustomFontRenderer.getTextWidth(text, size, FontWeight.MEDIUM) > maxWidth) {
            RenderUtil.drawMarqueeText(ctx, text, x, y, maxWidth, size + 2f, size,
                    color, FontWeight.MEDIUM, 16f);
        } else {
            String safe = CustomFontRenderer.trimToWidth(text, maxWidth, size, FontWeight.MEDIUM);
            CustomFontRenderer.drawText(ctx, safe, x, y, size, color, FontWeight.MEDIUM);
        }
    }

    private static String cleanText(String text) {
        if (text == null) return "";
        return text.replaceFirst("^(Включено|Выключено):\\s*", "$1 ").trim();
    }

    private static String icon(Type type) {
        return switch (type) {
            case MODULE_ENABLED -> HudIcons.MODULE_ENABLED;
            case MODULE_DISABLED -> HudIcons.MODULE_DISABLED;
            case CONFIG -> HudIcons.SAVE;
            case WARNING -> HudIcons.WARNING;
            case INFO -> HudIcons.BELL;
        };
    }

    private static Notification preview(long id, Type type, String text) {
        return new Notification(id, type, text, 0L, Long.MAX_VALUE);
    }

    @Override
    public boolean isHorizontalDragLocked() {
        return true;
    }
}
