package fun.enoughvisuals.ui.hud;

import fun.enoughvisuals.systems.hud.HudDesign;
import fun.enoughvisuals.systems.hud.HudElement;
import fun.enoughvisuals.systems.hud.HudListAnimator;
import fun.enoughvisuals.systems.hud.HudMotion;
import fun.enoughvisuals.systems.modules.Module;
import fun.enoughvisuals.systems.modules.api.Category;
import fun.enoughvisuals.systems.modules.api.ModuleManager;
import fun.enoughvisuals.systems.modules.settings.BooleanSetting;
import fun.enoughvisuals.systems.modules.settings.SliderSetting;
import fun.enoughvisuals.utils.font.CustomFontRenderer;
import fun.enoughvisuals.utils.font.CustomFontRenderer.FontWeight;
import fun.enoughvisuals.utils.render.RenderUtil;
import fun.enoughvisuals.utils.system.ClientLanguage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;

/**
 * Compact, right-aligned module array list. Uses the shared HUD animation,
 * viewport and Liquid Glass primitives rather than a second overlay renderer.
 */
public final class ActiveModulesHud extends HudElement {
    private static final float FONT_SIZE = 8.5f;
    private static final float HEADER_HEIGHT = 18f;
    private static final float ROW_HEIGHT = 15f;
    private static final float ROW_GAP = 2.5f;
    private static final float MIN_WIDTH = 112f;
    private static final float MAX_WIDTH = 224f;
    private static final int MAX_VISIBLE_ROWS = 16;

    public final SliderSetting scale = addSetting(HudDesign.scaleSetting());
    public final SliderSetting visibleRows = addSetting(new SliderSetting(
            "Количество модулей", "visible_rows",
            "Максимальное число модулей в списке", 10, 4, MAX_VISIBLE_ROWS, 1));
    public final BooleanSetting showClientModules = addSetting(new BooleanSetting(
            "Модули клиента", "show_client_modules",
            "Включать в список настройки категории «Клиент»", false));

    private final HudListAnimator animator = new HudListAnimator();
    private final Map<String, String> moduleNames = new LinkedHashMap<>();

    public ActiveModulesHud(float x, float y) {
        super(x, y, 150f, 38f);
    }

    @Override
    protected void update(float delta) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.level == null) {
            animator.update(List.of(), ROW_HEIGHT, RenderUtil.getFrameDelta());
            moduleNames.clear();
            setHeight(0f);
            setContentVisibleTarget(false);
            return;
        }

        float uiScale = HudDesign.scale(scale, 0.95f);
        float fontSize = FONT_SIZE * uiScale;
        boolean editing = client.gui.screen() instanceof ChatScreen;
        List<Module> enabled = new ArrayList<>();
        for (Module module : ModuleManager.getInstance().getEnabledModules()) {
            if ("hud".equals(module.getId())) continue;
            if (!showClientModules.get() && module.getCategory() == Category.CLIENT) continue;
            enabled.add(module);
        }

        enabled.sort((left, right) -> {
            float leftWidth = CustomFontRenderer.getTextWidth(left.getName(), fontSize, FontWeight.MEDIUM);
            float rightWidth = CustomFontRenderer.getTextWidth(right.getName(), fontSize, FontWeight.MEDIUM);
            int widthOrder = Float.compare(rightWidth, leftWidth);
            return widthOrder != 0 ? widthOrder : left.getName().compareToIgnoreCase(right.getName());
        });

        int limit = Math.max(4, Math.min(MAX_VISIBLE_ROWS, visibleRows.get().intValue()));
        if (enabled.size() > limit) enabled = new ArrayList<>(enabled.subList(0, limit));

        Map<String, String> next = new LinkedHashMap<>();
        for (Module module : enabled) next.put(module.getId(), module.getName());
        if (next.isEmpty() && editing) {
            next.put("preview-freelook", "FreeLook");
            next.put("preview-animations", "Animations");
            next.put("preview-ambience", "Ambience");
        }

        moduleNames.putAll(next);
        List<String> keys = new ArrayList<>(next.keySet());
        float frameDelta = RenderUtil.getFrameDelta();
        animator.update(keys, (ROW_HEIGHT + ROW_GAP) * uiScale, frameDelta);
        List<HudListAnimator.Row> animated = animator.rows();
        moduleNames.keySet().removeIf(key -> animated.stream().noneMatch(row -> row.key().equals(key)));

        float textWidth = 0f;
        for (String name : moduleNames.values()) {
            textWidth = Math.max(textWidth,
                    CustomFontRenderer.getTextWidth(name, fontSize, FontWeight.MEDIUM));
        }
        float viewportWidth = HudElement.hudScreenWidth();
        float viewportHeight = HudElement.hudScreenHeight();
        float targetWidth = Math.max(MIN_WIDTH * uiScale, textWidth + 25f * uiScale);
        targetWidth = Math.min(targetWidth, Math.min(MAX_WIDTH * uiScale, Math.max(60f, viewportWidth - 12f)));

        float contentBottom = 0f;
        for (HudListAnimator.Row row : animated) {
            contentBottom = Math.max(contentBottom, row.position() + ROW_HEIGHT * uiScale);
        }
        float targetHeight = animated.isEmpty()
                ? 0f
                : HEADER_HEIGHT * uiScale + 8f * uiScale + contentBottom + 6f * uiScale;
        targetHeight = Math.min(targetHeight, Math.max(0f, viewportHeight - 12f));

        setWidth(HudMotion.damp(getWidth(), targetWidth, 0.24f, frameDelta));
        setHeight(HudMotion.damp(getHeight(), targetHeight, 0.24f, frameDelta));
        float maxX = Math.max(6f, viewportWidth - getWidth() - 6f);
        float maxY = Math.max(6f, viewportHeight - getHeight() - 6f);
        setX(Math.max(6f, Math.min(getX(), maxX)));
        setY(Math.max(6f, Math.min(getY(), maxY)));
        setContentVisibleTarget(!animated.isEmpty());
    }

    @Override
    protected void renderContent(GuiGraphicsExtractor ctx, float x, float y, float w, float h,
                                 float delta, float alpha) {
        if (h <= 0.5f) return;
        float uiScale = HudDesign.scale(scale, 0.95f);
        float fontSize = FONT_SIZE * uiScale;

        HudDesign.drawRounderPanel(ctx, x, y, w, h, 11f * uiScale, alpha);
        ctx.enableScissor(Math.round(x), Math.round(y), Math.round(x + w), Math.round(y + h));
        String title = ClientLanguage.text("ui.hud.active_modules", "Активные модули");
        CustomFontRenderer.drawText(ctx, title, x + 9f * uiScale, y + 5f * uiScale,
                7.1f * uiScale, RenderUtil.withAlpha(HudDesign.TEXT_DIM, alpha), FontWeight.SEMIBOLD);

        String count = Integer.toString((int) animator.rows().stream()
                .filter(HudListAnimator.Row::present).count());
        float countWidth = Math.max(14f * uiScale,
                CustomFontRenderer.getTextWidth(count, 7f * uiScale, FontWeight.MEDIUM) + 8f * uiScale);
        float countX = x + w - countWidth - 8f * uiScale;
        RenderUtil.drawRoundedRectAntialiased(ctx, countX, y + 4f * uiScale,
                countWidth, 12f * uiScale, 5f * uiScale,
                RenderUtil.withAlpha(HudDesign.accent(), alpha * 0.17f));
        CustomFontRenderer.drawCenteredText(ctx, count,
                countX + countWidth * 0.5f, y + 5.2f * uiScale,
                7f * uiScale, RenderUtil.withAlpha(HudDesign.accent(), alpha), FontWeight.MEDIUM);
        HudDesign.drawDivider(ctx, x + 8f * uiScale, y + HEADER_HEIGHT * uiScale,
                w - 16f * uiScale, alpha * 0.58f);

        float bodyY = y + (HEADER_HEIGHT + 5f) * uiScale;
        for (HudListAnimator.Row row : animator.rows()) {
            String name = moduleNames.get(row.key());
            if (name == null) continue;
            float rowY = bodyY + row.position();
            if (rowY + ROW_HEIGHT * uiScale < y || rowY > y + h) continue;
            float rowAlpha = alpha * RenderUtil.easeOutQuad(row.visibility());
            if (rowAlpha <= 0.01f) continue;

            String visible = CustomFontRenderer.trimToWidth(name,
                    Math.max(24f * uiScale, w - 24f * uiScale), fontSize, FontWeight.MEDIUM);
            float visibleWidth = CustomFontRenderer.getTextWidth(visible, fontSize, FontWeight.MEDIUM);
            float textX = x + w - 13f * uiScale - visibleWidth;
            CustomFontRenderer.drawText(ctx, visible, textX, rowY + 2f * uiScale,
                    fontSize, RenderUtil.withAlpha(HudDesign.TEXT_SOFT, rowAlpha), FontWeight.MEDIUM);
            RenderUtil.drawRoundedRectAntialiased(ctx, x + w - 7f * uiScale,
                    rowY + 4f * uiScale, 2f * uiScale, 7f * uiScale, 1f * uiScale,
                    RenderUtil.withAlpha(HudDesign.accent(), rowAlpha * 0.90f));
        }
        ctx.disableScissor();
    }

    @Override
    protected float getHiddenContentScale() {
        return 0.92f;
    }
}
