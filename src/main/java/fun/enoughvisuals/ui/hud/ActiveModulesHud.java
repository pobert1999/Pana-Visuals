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
    private static final long REFRESH_INTERVAL_MS = 100L;

    public final SliderSetting scale = addSetting(HudDesign.scaleSetting());
    public final SliderSetting visibleRows = addSetting(new SliderSetting(
            "Количество модулей", "visible_rows",
            "Максимальное число модулей в списке", 10, 4, MAX_VISIBLE_ROWS, 1));
    public final BooleanSetting showClientModules = addSetting(new BooleanSetting(
            "Модули клиента", "show_client_modules",
            "Включать в список настройки категории «Клиент»", false));

    private final HudListAnimator animator = new HudListAnimator();
    private final Map<String, ModuleLine> moduleLines = new LinkedHashMap<>();
    private List<String> activeKeys = List.of();
    private List<HudListAnimator.Row> animatedRows = List.of();
    private long nextRefreshMs;
    private boolean lastEditing;
    private int displayedCount;

    public ActiveModulesHud(float x, float y) {
        super(x, y, 150f, 38f);
    }

    @Override
    protected void update(float delta) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.level == null) {
            activeKeys = List.of();
            moduleLines.clear();
            nextRefreshMs = 0L;
            animator.update(activeKeys, ROW_HEIGHT, RenderUtil.getFrameDelta());
            animatedRows = animator.rows();
            displayedCount = 0;
            setHeight(0f);
            setContentVisibleTarget(false);
            return;
        }

        float uiScale = HudDesign.scale(scale, 0.95f);
        float fontSize = FONT_SIZE * uiScale;
        boolean editing = client.gui.screen() instanceof ChatScreen;
        long now = System.currentTimeMillis();
        if (now >= nextRefreshMs || editing != lastEditing) {
            refreshModules(editing, fontSize, now);
        }

        float frameDelta = RenderUtil.getFrameDelta();
        animator.update(activeKeys, (ROW_HEIGHT + ROW_GAP) * uiScale, frameDelta);
        animatedRows = animator.rows();
        moduleLines.keySet().removeIf(key -> animatedRows.stream()
                .noneMatch(row -> row.key().equals(key)));

        float textWidth = 0f;
        for (ModuleLine line : moduleLines.values()) {
            textWidth = Math.max(textWidth, line.width());
        }

        float viewportWidth = HudElement.hudScreenWidth();
        float viewportHeight = HudElement.hudScreenHeight();
        float targetWidth = Math.max(MIN_WIDTH * uiScale, textWidth + 25f * uiScale);
        targetWidth = Math.min(targetWidth,
                Math.min(MAX_WIDTH * uiScale, Math.max(60f, viewportWidth - 12f)));

        float contentBottom = 0f;
        for (HudListAnimator.Row row : animatedRows) {
            contentBottom = Math.max(contentBottom, row.position() + ROW_HEIGHT * uiScale);
        }
        float targetHeight = animatedRows.isEmpty()
                ? 0f
                : HEADER_HEIGHT * uiScale + 8f * uiScale + contentBottom + 6f * uiScale;
        targetHeight = Math.min(targetHeight, Math.max(0f, viewportHeight - 12f));

        setWidth(HudMotion.damp(getWidth(), targetWidth, 0.24f, frameDelta));
        setHeight(HudMotion.damp(getHeight(), targetHeight, 0.24f, frameDelta));
        float maxX = Math.max(6f, viewportWidth - getWidth() - 6f);
        float maxY = Math.max(6f, viewportHeight - getHeight() - 6f);
        setX(Math.max(6f, Math.min(getX(), maxX)));
        setY(Math.max(6f, Math.min(getY(), maxY)));
        setContentVisibleTarget(!animatedRows.isEmpty());
    }

    private void refreshModules(boolean editing, float fontSize, long now) {
        List<ModuleLine> enabled = new ArrayList<>();
        for (Module module : ModuleManager.getInstance().getEnabledModules()) {
            if ("hud".equals(module.getId())) continue;
            if (!showClientModules.get() && module.getCategory() == Category.CLIENT) continue;
            String name = module.getName();
            enabled.add(new ModuleLine(module.getId(), name,
                    CustomFontRenderer.getTextWidth(name, fontSize, FontWeight.MEDIUM)));
        }

        enabled.sort((left, right) -> {
            int widthOrder = Float.compare(right.width(), left.width());
            return widthOrder != 0
                    ? widthOrder
                    : left.name().compareToIgnoreCase(right.name());
        });

        int limit = Math.max(4, Math.min(MAX_VISIBLE_ROWS, visibleRows.get().intValue()));
        if (enabled.size() > limit) enabled = new ArrayList<>(enabled.subList(0, limit));

        Map<String, ModuleLine> next = new LinkedHashMap<>();
        for (ModuleLine line : enabled) next.put(line.id(), line);
        if (next.isEmpty() && editing) {
            next.put("preview-freelook", preview("preview-freelook", "FreeLook", fontSize));
            next.put("preview-animations", preview("preview-animations", "Animations", fontSize));
            next.put("preview-ambience", preview("preview-ambience", "Ambience", fontSize));
        }

        moduleLines.putAll(next);
        activeKeys = List.copyOf(next.keySet());
        displayedCount = activeKeys.size();
        lastEditing = editing;
        nextRefreshMs = now + REFRESH_INTERVAL_MS;
    }

    private static ModuleLine preview(String id, String name, float fontSize) {
        return new ModuleLine(id, name,
                CustomFontRenderer.getTextWidth(name, fontSize, FontWeight.MEDIUM));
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

        String count = Integer.toString(displayedCount);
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
        for (HudListAnimator.Row row : animatedRows) {
            ModuleLine line = moduleLines.get(row.key());
            if (line == null) continue;
            float rowY = bodyY + row.position();
            if (rowY + ROW_HEIGHT * uiScale < y || rowY > y + h) continue;
            float rowAlpha = alpha * RenderUtil.easeOutQuad(row.visibility());
            if (rowAlpha <= 0.01f) continue;

            float maxTextWidth = Math.max(24f * uiScale, w - 24f * uiScale);
            String visible = CustomFontRenderer.trimToWidth(
                    line.name(), maxTextWidth, fontSize, FontWeight.MEDIUM);
            float visibleWidth = visible.equals(line.name())
                    ? line.width()
                    : CustomFontRenderer.getTextWidth(visible, fontSize, FontWeight.MEDIUM);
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

    private record ModuleLine(String id, String name, float width) {
    }
}
