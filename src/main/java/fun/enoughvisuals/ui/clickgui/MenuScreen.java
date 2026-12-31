package fun.enoughvisuals.ui.clickgui;

import fun.enoughvisuals.Info;
import fun.enoughvisuals.systems.hud.HudElement;
import fun.enoughvisuals.systems.modules.Module;
import fun.enoughvisuals.systems.modules.api.Category;
import fun.enoughvisuals.systems.modules.api.ModuleManager;
import fun.enoughvisuals.systems.modules.modules.client.CustomTheme;
import fun.enoughvisuals.systems.modules.modules.client.GuiSize;
import fun.enoughvisuals.systems.modules.modules.visual.MouseParticles;
import fun.enoughvisuals.systems.modules.settings.BindSetting;
import fun.enoughvisuals.systems.modules.settings.ColorSetting;
import fun.enoughvisuals.ui.clickgui.components.ColorPickerPopup;
import fun.enoughvisuals.ui.clickgui.components.IntegratedToolPage;
import fun.enoughvisuals.utils.player.ServerRestrictions;
import fun.enoughvisuals.ui.clickgui.components.ModuleCard;
import fun.enoughvisuals.utils.font.CustomFontRenderer;
import fun.enoughvisuals.utils.font.CustomFontRenderer.FontWeight;
import fun.enoughvisuals.utils.font.SolarIcons;
import fun.enoughvisuals.utils.render.RenderUtil;
import fun.enoughvisuals.utils.render.ScreenScaleUtil;
import fun.enoughvisuals.utils.render.StencilUtil;
import fun.enoughvisuals.utils.render.blur.GlassUtil;
import fun.enoughvisuals.utils.render.images.Draw;
import fun.enoughvisuals.utils.sound.EnoughSoundPlayer;
import fun.enoughvisuals.utils.system.BindKeyUtil;
import fun.enoughvisuals.utils.system.ClientLanguage;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.MouseButtonEvent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class MenuScreen extends Screen {
    public static final int DEFAULT_ACCENT = 0xFFDCE2EA;
    public static int ACCENT = DEFAULT_ACCENT;
    public static int ACCENT_LIGHT = 0xFFF3F6FA;
    public static final int TEXT_WHITE = 0xFFF1F3F6;
    public static final int TEXT_GRAY = 0xFFBBC2CC;
    public static final int TEXT_DIM = 0xFF858E9A;
    public static final int TEXT_DARK = 0xFF515A66;
    public static final int SEPARATOR = 0x26FFFFFF;
    public static int TOGGLE_ON = ACCENT;
    public static int TOGGLE_OFF = 0xFF2A3039;
    public static final int TOGGLE_KNOB = 0xFFF7F9FC;
    public static int SETTING_BG = 0xFF171D25;
    public static int SLIDER_BG = 0xFF343D49;
    public static int SLIDER_FILL = ACCENT;
    public static final int CHECKBOX_BG = 0xFF343D49;
    public static final int MODULE_HOVER = 0xFFFFFF;
    public static int SETTING_PANEL_OUTER = 0xFF0B1016;
    public static int SETTING_PANEL_INNER = 0xFF151B23;
    public static int SETTING_INPUT_BG = 0xFF0D131A;
    public static int PANEL_TINT = 0x10151C;
    public static float PANEL_TINT_ALPHA = 0.92f;
    public static int WINDOW_BG = 0xFF080C12;
    public static int SIDEBAR_BG = 0xFF10161E;
    public static int CARD_BG = 0xFF131A23;
    public static int CARD_HOVER = 0xFF1A232E;
    public static int INSET_BG = 0xFF0D131B;
    public static int CHIP_BG = 0xFF1B242F;
    public static int CHIP_TEXT = 0xFFADB7C4;
    public static int CHIP_TEXT_ON = 0xFFF6F8FB;
    public static int VALUE_DIM = 0xFF98A4B2;
    public static int STROKE = 0x20FFFFFF;
    private static final float DESIGN_W = 720f;
    private static final float DESIGN_H = 420f;
    private static final float SIDEBAR_W = 142f;
    private static final float HEADER_H = 40f;
    private static final float PAD = 10f;
    private static final float GAP = 8f;
    private static float WINDOW_RADIUS = 10f;
    private static final float NAV_CATEGORY_Y = 56f;
    private static final float NAV_TOOLS_Y = 155f;
    private static final float NAV_ROW_H = 27f;
    private static final float NAV_TOOL_ROW_H = 20f;
    private static final long OPEN_MS = 320L;
    private static final long CLOSE_MS = 240L;
    private static final long CARD_STAGGER_MS = 34L;
    private static final long TRANSIENT_STATE_TTL_MS = 20_000L;
    private static final float RIGHT_PANEL_W = 150f;
    private static final float RIGHT_GAP = 8f;
    private static final float PRESET_H = 48f;
    private static final float PRESET_GAP = 6f;
    private static TransientMenuState transientState;
    private static final String ICON_VISUAL = SolarIcons.VISUAL;
    private static final String ICON_WAYPOINT = SolarIcons.WAYPOINT;
    private static final String ICON_CONFIG = SolarIcons.FOLDER;
    private static final String ICON_UTILS = SolarIcons.UTILS;
    private static final String ICON_FRIENDS = SolarIcons.FRIENDS;
    private static final String LOGO_GLYPH = "\uF002";
    private static final String ICON_BIND = SolarIcons.BIND;
    private static final String ICON_CLIENT = SolarIcons.SETTINGS;
    private static final String ICON_PUZZLE = SolarIcons.PUZZLE;
    private static final String ICON_SEARCH = SolarIcons.SEARCH;
    private static final Set<String> TOOL_MODULES = Set.of("configs", "friends", "gps", "macros");
    private final Category[] categories = Arrays.stream(Category.values())
            .toArray(Category[]::new);
    private final Map<Module, ModuleCard> cardCache = new LinkedHashMap<>();
    private final List<ModuleCard> cards = new ArrayList<>();
    private final float[] navHover = new float[16];
    private final IntegratedToolPage toolPage = new IntegratedToolPage();
    private final IntegratedToolPage.Type initialTool;
    private int activeCategory;
    private float navIndicator;
    private IntegratedToolPage.Type activeTool;
    private float scrollOffset;
    private float scrollTarget;
    private float maxScroll;
    private float scrollbarAlpha;
    private boolean searchActive;
    private String searchQuery = "";
    private float searchFocus;
    private int typedCharIndex = -1;
    private long typedCharStartMs;
    private Module bindingModule;
    private BindSetting bindingSetting;
    private ModuleCard focusedCard;
    private ModuleCard expandedCard;
    private ModuleCard dragCard;
    private ColorPickerPopup picker;
    private String hoverDescription;
    private String shownDescription;
    private String descriptionCandidate;
    private long descriptionSince;
    private float descriptionAnimation;
    private long openTime;
    private boolean closing;
    private long closeStart;
    private float fixedScreenScale = 1f;
    private float virtualW;
    private float virtualH;
    private float scale = 1f;
    private float windowX;
    private float windowY;
    private float windowW;
    private float windowH;
    private boolean initialToolApplied;
    private int contentTransitionPhase;
    private long contentTransitionAt;
    private int contentTransitionDirection = 1;
    private int pendingCategory = -1;
    private IntegratedToolPage.Type pendingTool;
    private boolean transientStateCaptured;
    private int selectedThemePreset;
    private long statsUpdatedAt;
    private int cachedFps = 60;
    private long cachedRamUsedMb;
    private long cachedRamMaxMb;

    public MenuScreen() {
        this(null);
    }

    public MenuScreen(IntegratedToolPage.Type initialTool) {
        super(Component.literal("Enough Visuals"));
        IntegratedToolPage.Type allowedInitial =
                initialTool != null && isToolVisible(initialTool) ? initialTool : null;
        if (categories.length == 0 && allowedInitial == null) {
            allowedInitial = visibleTools().stream().findFirst().orElse(null);
        }
        this.initialTool = allowedInitial;
    }

    public static void syncTheme() {
        int accent = CustomTheme.guiAccent();
        WINDOW_RADIUS = CustomTheme.clickGuiRadius();
        ACCENT = accent;
        ACCENT_LIGHT = lighten(accent, 0.34f);
        TOGGLE_ON = accent;
        SLIDER_FILL = accent;

        WINDOW_BG = 0xFF080C12;
        SIDEBAR_BG = 0xFF10161E;
        CARD_BG = 0xFF131A23;
        CARD_HOVER = 0xFF1A232E;
        INSET_BG = 0xFF0D131B;
        CHIP_BG = 0xFF1B242F;
        CHIP_TEXT = mix(0xFFADB7C4, accent, 0.10f);
        CHIP_TEXT_ON = lighten(accent, 0.12f);
        VALUE_DIM = mix(0xFF98A4B2, accent, 0.08f);
        TOGGLE_OFF = 0xFF2A3039;
        SLIDER_BG = 0xFF343D49;
        SETTING_BG = 0xFF171D25;
        SETTING_PANEL_OUTER = darken(WINDOW_BG, 0.28f);
        SETTING_PANEL_INNER = INSET_BG;
        SETTING_INPUT_BG = darken(INSET_BG, 0.08f);
        PANEL_TINT = 0x10151C;
        PANEL_TINT_ALPHA = 0.92f * CustomTheme.clickGuiOpacity();
    }

    private static int mix(int base, int tint, float amount) {
        return 0xFF000000 | (RenderUtil.lerpColor(base, tint, amount) & 0x00FFFFFF);
    }

    private static int lighten(int color, float amount) {
        int r = (color >> 16) & 255;
        int g = (color >> 8) & 255;
        int b = color & 255;
        r += Math.round((255 - r) * amount);
        g += Math.round((255 - g) * amount);
        b += Math.round((255 - b) * amount);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static int darken(int color, float amount) {
        int r = Math.round(((color >> 16) & 255) * (1f - amount));
        int g = Math.round(((color >> 8) & 255) * (1f - amount));
        int b = Math.round((color & 255) * (1f - amount));
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    @Override
    protected void init() {
        super.init();
        openTime = System.currentTimeMillis();
        closing = false;
        closeStart = 0L;
        transientStateCaptured = false;
        searchActive = false;
        searchQuery = "";
        searchFocus = 0f;
        typedCharIndex = -1;
        bindingModule = null;
        bindingSetting = null;
        focusedCard = null;
        expandedCard = null;
        dragCard = null;
        picker = null;
        descriptionCandidate = null;
        shownDescription = null;
        descriptionAnimation = 0f;
        scrollOffset = scrollTarget = 0f;
        TransientMenuState restored = initialTool == null ? recentTransientState() : null;
        if (restored != null) {
            activeCategory = indexOf(restored.category());
            activeTool = restored.tool() != null && isToolVisible(restored.tool()) ? restored.tool() : null;
            if (activeTool != null) {
                toolPage.activate(activeTool);
                initialToolApplied = true;
            }
            searchQuery = restored.searchQuery() == null ? "" : restored.searchQuery();
        } else if (!initialToolApplied && initialTool != null && isToolVisible(initialTool)) {
            activeTool = initialTool;
            toolPage.activate(initialTool);
            initialToolApplied = true;
        }
        navIndicator = navTargetBaseY();
        Arrays.fill(navHover, 0f);

        cardCache.clear();
        for (Category category : categories) {
            List<Module> modules = ModuleManager.getInstance().getModulesByCategory(category);
            modules.sort(MenuScreen::compareModules);
            for (Module module : modules) {
                if (!TOOL_MODULES.contains(module.getId())) {
                    cardCache.put(module, new ModuleCard(module, this));
                }
            }
        }
        rebuildCards(0, openTime + 55L);
        if (restored != null) restoreTransientState(restored);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        if (context == null) return;
        GlassUtil.drawScreenBackground(context, width, height);
    }

    private void updateLayout() {
        fixedScreenScale = ScreenScaleUtil.scale();
        virtualW = ScreenScaleUtil.virtualWidth();
        virtualH = ScreenScaleUtil.virtualHeight();
        if (virtualW <= 0f) virtualW = width;
        if (virtualH <= 0f) virtualH = height;

        float requested = 1f;
        GuiSize size = ModuleManager.getInstance().get(GuiSize.class);
        if (size != null && size.isEnabled()) requested = size.percent() / 50f;
        float fit = Math.min((virtualW - 30f) / DESIGN_W, (virtualH - 22f) / DESIGN_H);
        scale = Math.max(0.50f, Math.min(requested, fit));
        windowW = DESIGN_W * scale;
        windowH = DESIGN_H * scale;
        windowX = (virtualW - windowW) * 0.5f;
        windowY = (virtualH - windowH) * 0.5f;
    }

    private float mainX() { return windowX + SIDEBAR_W * scale; }
    private float mainW() { return windowW - SIDEBAR_W * scale; }
    private float contentX() { return mainX() + PAD * scale; }
    private float contentY() { return windowY + (HEADER_H + 7f) * scale; }
    private float contentW() { return mainW() - (PAD * 2f + RIGHT_PANEL_W + RIGHT_GAP) * scale; }
    private float contentH() { return windowH - (HEADER_H + 7f) * scale - 8f * scale - (PRESET_H + PRESET_GAP) * scale; }
    private float rightPanelX() { return mainX() + mainW() - (RIGHT_PANEL_W + PAD) * scale; }
    private float presetY() { return contentY() + contentH() + PRESET_GAP * scale; }
    public float colWidth() { return (contentW() - GAP * scale) * 0.5f; }
    public float uiScale() { return scale; }

    private void rebuildCards(int direction, long introBase) {
        cards.clear();
        List<Module> selected = new ArrayList<>();
        String query = searchQuery.trim().toLowerCase(Locale.ROOT);
        for (Module module : cardCache.keySet()) {
            if (!query.isEmpty()) {
                if (ModuleSearchMatcher.matches(query,
                        module.getName(), module.getRawName(),
                        module.getDescription(), module.getRawDescription(),
                        module.getId(), module.getCategory().getDisplayName())) {
                    selected.add(module);
                }
            } else if (module.getCategory() == categories[activeCategory]) {
                selected.add(module);
            }
        }
        if (!query.isEmpty()) {
            selected.sort((a, b) -> {
                int pinned = comparePinnedModules(a, b);
                if (pinned != 0) return pinned;
                boolean ap = a.getName().toLowerCase(Locale.ROOT).startsWith(query);
                boolean bp = b.getName().toLowerCase(Locale.ROOT).startsWith(query);
                if (ap != bp) return ap ? -1 : 1;
                return a.getName().compareToIgnoreCase(b.getName());
            });
        }
        float approxCardH = 45f * Math.max(1f, scale);
        int topVisibleRow = Math.max(0, (int) ((-scrollOffset) / approxCardH));
        for (int i = 0; i < selected.size(); i++) {
            ModuleCard card = cardCache.get(selected.get(i));
            card.column = i & 1;
            int row = i / 2;
            int distFromVisible = Math.abs(row - topVisibleRow);
            long delay = distFromVisible * 24L;
            card.beginIntro(introBase + delay, direction);
            cards.add(card);
        }
        scrollOffset = Math.max(scrollOffset, -16f * scale);
        scrollTarget = 0f;
    }

    private static int compareModules(Module a, Module b) {
        int pinned = comparePinnedModules(a, b);
        return pinned != 0 ? pinned : a.getName().compareToIgnoreCase(b.getName());
    }

    private static int comparePinnedModules(Module a, Module b) {
        boolean aOptimization = "optimization".equals(a.getId());
        boolean bOptimization = "optimization".equals(b.getId());
        return aOptimization == bOptimization ? 0 : aOptimization ? -1 : 1;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        if (minecraft == null || minecraft.level == null) RenderUtil.beginFrame();
        StencilUtil.resetRenderState();
        syncTheme();
        updateLayout();
        int mx = Math.round(ScreenScaleUtil.screenToVirtual(mouseX));
        int my = Math.round(ScreenScaleUtil.screenToVirtual(mouseY));


        long now = System.currentTimeMillis();
        if (closing && now - closeStart >= CLOSE_MS + 35L) {
            StencilUtil.resetRenderState();
            if (minecraft != null && minecraft.gui.screen() == this) minecraft.gui.setScreen(null);
            StencilUtil.resetRenderState();
            return;
        }

        float progress = !closing
                ? clamp((now - openTime) / (float) OPEN_MS)
                : 1f - clamp((now - closeStart) / (float) CLOSE_MS);
        float geometry = closing ? RenderUtil.easeInCubic(progress) : RenderUtil.easeOutCubic(progress);
        float alpha = geometry;
        float windowScale = 0.76f + 0.24f * geometry;

        float frame = RenderUtil.getFrameDelta();
        scrollOffset = RenderUtil.animate(scrollOffset, scrollTarget, 0.30f, frame);
        navIndicator = RenderUtil.animate(navIndicator, navTargetBaseY(), 0.25f, frame);
        searchFocus = RenderUtil.animate(searchFocus, searchActive ? 1f : 0f, 0.27f, frame);
        boolean scrolling = Math.abs(scrollTarget - scrollOffset) > 0.4f;
        scrollbarAlpha = RenderUtil.animate(scrollbarAlpha, scrolling || maxScroll > 0.5f ? 1f : 0f, 0.18f, frame);
        hoverDescription = null;

        context.pose().pushMatrix();
        context.pose().scale(fixedScreenScale, fixedScreenScale);
        float previousScissorScale = HudElement.setActiveScissorScale(fixedScreenScale);
        float centerX = windowX + windowW * 0.5f;
        float centerY = windowY + windowH * 0.5f;
        try {
            float[] previousScissorTransform = StencilUtil.setLocalScissorTransform(windowScale, centerX, centerY);
            try {
                context.pose().pushMatrix();
                try {
                    context.pose().translate(centerX, centerY);
                    context.pose().scale(windowScale, windowScale);
                    context.pose().translate(-centerX, -centerY);
                    renderWindow(context, mx, my, alpha, now);
                } finally {
                    context.pose().popMatrix();
                }
            } finally {
                StencilUtil.restoreLocalScissorTransform(previousScissorTransform);
            }

            renderHint(context, alpha, now);
            if (picker != null) {
                if (picker.isFinished()) picker = null;
                else picker.render(context, scale, mx, my, alpha);
            }
        } finally {
            HudElement.setActiveScissorScale(previousScissorScale);
            context.pose().popMatrix();
        }

        StencilUtil.resetRenderState();
        MouseParticles.renderScreen(context, mouseX, mouseY, delta);
    }

    private void renderWindow(GuiGraphicsExtractor context, int mx, int my, float alpha, long now) {
        RenderUtil.drawShadow(context, windowX, windowY, windowW, windowH, WINDOW_RADIUS * scale, 15f * scale,
                RenderUtil.withAlpha(0x050309, 0.50f * alpha));
        GlassUtil.drawLiquidGlassPanel(context, windowX, windowY, windowW, windowH, WINDOW_RADIUS * scale,
                WINDOW_BG & 0x00FFFFFF, PANEL_TINT_ALPHA * alpha, alpha * alpha, 0.78f * alpha);
        renderSidebar(context, mx, my, alpha, now);
        renderHeader(context, mx, my, alpha, now);
        updateContentTransition(now);
        float transitionAlpha = 1f;
        float transitionOffset = 0f;
        if (contentTransitionPhase == 1) {
            float p = clamp((now - contentTransitionAt) / 145f);
            transitionAlpha = 1f - RenderUtil.easeInCubic(p);
            transitionOffset = -RenderUtil.easeInCubic(p) * 9f * scale * contentTransitionDirection;
        } else if (contentTransitionPhase == 2) {
            float p = clamp((now - contentTransitionAt) / 360f);
            transitionAlpha = RenderUtil.easeOutCubic(p);
            transitionOffset = (1f - RenderUtil.easeOutQuart(p)) * 11f * scale * contentTransitionDirection;
        }
        context.pose().pushMatrix();
        context.pose().translate(transitionOffset, 0f);
        renderContent(context, mx, my, alpha * transitionAlpha, now);
        context.pose().popMatrix();
        renderRightPanel(context, alpha, now);
        renderThemePresets(context, alpha, now);
    }

    private void renderSidebar(GuiGraphicsExtractor context, int mx, int my, float alpha, long now) {
        float sw = SIDEBAR_W * scale;
        context.enableScissor(Math.round(windowX), Math.round(windowY),
                Math.round(windowX + sw), Math.round(windowY + windowH));
        try {
            GlassUtil.drawLiquidGlassPanel(context, windowX, windowY + 0.5f * scale, sw + WINDOW_RADIUS * scale, windowH - scale,
                    WINDOW_RADIUS * scale, SIDEBAR_BG & 0x00FFFFFF, 0.82f * alpha,
                    0.94f * alpha, 0.52f * alpha);
        } finally {
            context.disableScissor();
        }
        RenderUtil.drawRect(context, windowX + sw - 0.5f, windowY + 1f, 0.5f, windowH - 2f,
                RenderUtil.withAlpha(0xFFFFFF, 0.045f * alpha));

        float brandIntro = intro(now, openTime + 35L, 260L);
        float logoX = windowX + 10.1f * scale;
        float logoY = windowY + 11.8f * scale;
        float logoSize = 17f * scale * (0.82f + 0.18f * RenderUtil.easeOutBack(brandIntro));
        CustomFontRenderer.drawText(context, LOGO_GLYPH, logoX, logoY, logoSize,
                RenderUtil.withAlpha(ACCENT_LIGHT, alpha * brandIntro), FontWeight.LOGO);
        CustomFontRenderer.drawText(context, Info.DISPLAY_NAME, windowX + 38f * scale, windowY + 12.7f * scale,
                8.5f * scale, RenderUtil.withAlpha(TEXT_WHITE, alpha * brandIntro), FontWeight.SEMIBOLD);
        CustomFontRenderer.drawText(context, Info.VERSION, windowX + 38f * scale, windowY + 24.9f * scale,
                6f * scale, RenderUtil.withAlpha(TEXT_DIM, 0.94f * alpha * brandIntro), FontWeight.REGULAR);

        float categoryY = windowY + NAV_CATEGORY_Y * scale;
        float rowH = NAV_ROW_H * scale;
        float indicatorRowH = activeTool == null ? rowH : NAV_TOOL_ROW_H * scale;
        float indicatorY = windowY + navIndicator * scale;
        GlassUtil.drawLiquidGlassPanel(context, windowX + 10f * scale, indicatorY + 2f * scale,
                sw - 20f * scale, indicatorRowH - 4f * scale, 7f * scale,
                ACCENT_LIGHT & 0x00FFFFFF, 0.075f * alpha, 0f, 0.78f * alpha);

        float frame = RenderUtil.getFrameDelta();
        for (int i = 0; i < categories.length; i++) {
            float y = categoryY + i * rowH;
            boolean hovered = hit(mx, my, windowX + 8f * scale, y, sw - 16f * scale, rowH);
            navHover[i] = RenderUtil.animate(navHover[i], hovered ? 1f : 0f, 0.32f, frame);
            float active = activeTool == null && activeCategory == i ? 1f : 0f;
            float emphasis = Math.max(navHover[i], active);
            int iconColor = RenderUtil.lerpColor(RenderUtil.withAlpha(TEXT_DIM, 0.86f * alpha),
                    RenderUtil.withAlpha(ACCENT_LIGHT, alpha), emphasis);
            int textColor = RenderUtil.lerpColor(RenderUtil.withAlpha(TEXT_GRAY, 0.85f * alpha),
                    RenderUtil.withAlpha(TEXT_WHITE, alpha), emphasis);
            String categoryIcon = switch (categories[i]) {
                case VISUAL -> ICON_VISUAL;
                case UTILS -> ICON_UTILS;
                case CLIENT -> ICON_CLIENT;
            };
            CustomFontRenderer.drawCenteredText(context, categoryIcon, windowX + 22f * scale,
                    y + (rowH - 11f * scale) * 0.5f, 11f * scale, iconColor, FontWeight.SOLAR_ICONS);
            CustomFontRenderer.drawText(context, categories[i].getDisplayName(), windowX + 35f * scale,
                    y + 8.6f * scale, 7.2f * scale, textColor, FontWeight.SEMIBOLD);
        }

        float separatorY = windowY + 148f * scale;
        RenderUtil.drawRect(context, windowX + 14f * scale, separatorY, sw - 28f * scale, 0.6f,
                RenderUtil.withAlpha(0xFFFFFF, 0.065f * alpha));

        float toolsY = windowY + NAV_TOOLS_Y * scale;
        float toolRowH = NAV_TOOL_ROW_H * scale;
        List<IntegratedToolPage.Type> visibleTools = visibleTools();
        for (int i = 0; i < visibleTools.size(); i++) {
            IntegratedToolPage.Type visibleTool = visibleTools.get(i);
            renderSidebarAction(context, mx, my, i + 3, toolsY + i * toolRowH, visibleTool.icon(),
                    visibleTool.title(), visibleTool.iconWeight(), activeTool == visibleTool, alpha);
        }
    }

    private void renderSidebarAction(GuiGraphicsExtractor context, int mx, int my, int hoverIndex, float y,
                                     String icon, String name, FontWeight iconWeight, boolean active, float alpha) {
        float rowH = NAV_TOOL_ROW_H * scale;
        float sw = SIDEBAR_W * scale;
        boolean hovered = hit(mx, my, windowX + 8f * scale, y, sw - 16f * scale, rowH);
        navHover[hoverIndex] = RenderUtil.animate(navHover[hoverIndex], hovered ? 1f : 0f, 0.32f, RenderUtil.getFrameDelta());
        CustomFontRenderer.drawCenteredText(context, icon, windowX + 22f * scale,
                y + (rowH - 11f * scale) * 0.5f, 11f * scale,
                RenderUtil.lerpColor(RenderUtil.withAlpha(TEXT_DIM, 0.86f * alpha),
                        RenderUtil.withAlpha(ACCENT_LIGHT, alpha), Math.max(navHover[hoverIndex], active ? 1f : 0f)), iconWeight);
        CustomFontRenderer.drawText(context, name, windowX + 35f * scale, y + 6.6f * scale,
                7.2f * scale,
                RenderUtil.lerpColor(RenderUtil.withAlpha(TEXT_GRAY, 0.85f * alpha),
                        RenderUtil.withAlpha(TEXT_WHITE, alpha), Math.max(navHover[hoverIndex], active ? 1f : 0f)), FontWeight.SEMIBOLD);
    }

    private void renderHeader(GuiGraphicsExtractor context, int mx, int my, float alpha, long now) {
        float x = mainX();
        float w = mainW();
        float h = HEADER_H * scale;
        RenderUtil.drawRect(context, x, windowY + h - 0.5f, w, 0.5f,
                RenderUtil.withAlpha(0xFFFFFF, 0.055f * alpha));
        float intro = intro(now, openTime + 100L, 280L);
        float rootSize = 7.4f * scale;
        float currentSize = 7.7f * scale;
        float breadcrumbIconSize = 12f * scale;
        CustomFontRenderer.drawCenteredText(context, ICON_PUZZLE, x + 15.5f * scale,
                centeredTextY(windowY, h, breadcrumbIconSize, FontWeight.SOLAR_ICONS), breadcrumbIconSize,
                RenderUtil.withAlpha(ACCENT_LIGHT, 0.94f * alpha * intro), FontWeight.SOLAR_ICONS);
        boolean clientRoot = activeTool == null && categories[activeCategory] == Category.CLIENT && searchQuery.isEmpty();
        float rootX = x + 27f * scale;
        String rootName = ClientLanguage.text("categories.client.name", "Клиент");
        FontWeight rootWeight = clientRoot ? FontWeight.SEMIBOLD : FontWeight.REGULAR;
        CustomFontRenderer.drawText(context, rootName, rootX, centeredTextY(windowY, h, rootSize, rootWeight),
                rootSize, RenderUtil.withAlpha(clientRoot ? TEXT_WHITE : TEXT_DIM,
                        (clientRoot ? 1f : 0.90f) * alpha * intro), rootWeight);
        String current = !searchQuery.isEmpty() ? ClientLanguage.text("ui.search", "Поиск")
                : activeTool != null ? activeTool.title() : categories[activeCategory].getDisplayName();
        if (!clientRoot) {
            float separatorX = rootX + CustomFontRenderer.getTextWidth(rootName, 7.4f * scale,
                    clientRoot ? FontWeight.SEMIBOLD : FontWeight.REGULAR) + 9f * scale;
            float separatorSize = 7.2f * scale;
            float separatorCenterX = separatorX + 3.4f * scale;
            CustomFontRenderer.drawCenteredText(context, SolarIcons.CHEVRON_RIGHT, separatorCenterX,
                    centeredTextY(windowY, h, separatorSize, FontWeight.SOLAR_ICONS) + 0.15f * scale,
                    separatorSize, RenderUtil.withAlpha(TEXT_DIM, 0.62f * alpha * intro), FontWeight.SOLAR_ICONS);
            CustomFontRenderer.drawText(context, current, separatorX + 9.5f * scale,
                    centeredTextY(windowY, h, currentSize, FontWeight.SEMIBOLD),
                    currentSize, RenderUtil.withAlpha(TEXT_WHITE, alpha * intro), FontWeight.SEMIBOLD);
        }

        float fieldW = 118f * scale;
        float fieldH = 19f * scale;
        float fieldX = contentX() + contentW() - fieldW - 8f * scale;
        float fieldY = windowY + (h - fieldH) * 0.5f;
        boolean hovered = hit(mx, my, fieldX, fieldY, fieldW, fieldH);
        float focus = Math.max(searchFocus, hovered ? 0.35f : 0f);
        GlassUtil.drawLiquidGlassPanel(context, fieldX, fieldY, fieldW, fieldH, fieldH * 0.5f,
                INSET_BG & 0x00FFFFFF, (0.82f + 0.10f * focus) * alpha,
                0f, (0.24f + focus * 0.12f) * alpha);
        float searchIconSize = 9f * scale;
        CustomFontRenderer.drawCenteredText(context, ICON_SEARCH, fieldX + 13f * scale,
                centeredTextY(fieldY, fieldH, searchIconSize, FontWeight.SOLAR_ICONS), searchIconSize,
                RenderUtil.withAlpha(searchActive ? ACCENT_LIGHT : TEXT_DIM, 0.88f * alpha), FontWeight.SOLAR_ICONS);
        float textX = fieldX + 25f * scale;
        float searchTextSize = 6.7f * scale;
        float textY = centeredTextY(fieldY, fieldH, searchTextSize, FontWeight.SEMIBOLD);
        if (searchQuery.isEmpty()) {
            String placeholder = activeTool == null
                    ? ClientLanguage.text("ui.search_modules", "Поиск модулей")
                    : ClientLanguage.text("ui.search", "Поиск...");
            CustomFontRenderer.drawText(context, placeholder, textX, textY,
                    6.7f * scale, RenderUtil.withAlpha(TEXT_DIM, 0.86f * alpha), FontWeight.SEMIBOLD);
        } else {
            String visible = CustomFontRenderer.trimToWidth(searchQuery, fieldW - 37f * scale, 6.7f * scale, FontWeight.SEMIBOLD);
            RenderUtil.drawAnimatedInputText(context, visible, textX, textY, 6.7f * scale,
                    RenderUtil.withAlpha(TEXT_WHITE, alpha), FontWeight.SEMIBOLD, typedCharIndex, typedCharStartMs);
        }
        if (searchActive && (now / 500L) % 2L == 0L) {
            float caret = textX + CustomFontRenderer.getTextWidth(searchQuery, 6.7f * scale, FontWeight.SEMIBOLD) + 1f;
            caret = Math.min(caret, fieldX + fieldW - 9f * scale);
            RenderUtil.drawRect(context, caret, fieldY + 5.5f * scale, 0.7f, fieldH - 11f * scale,
                    RenderUtil.withAlpha(TEXT_WHITE, 0.9f * alpha));
        }
    }

    private void renderContent(GuiGraphicsExtractor context, int mx, int my, float alpha, long now) {
        float x = contentX();
        float y = contentY();
        float w = contentW();
        float h = contentH();
        if (activeTool != null) {
            maxScroll = 0f;
            scrollbarAlpha = 0f;
            toolPage.render(context, x, y, w, h, scale, mx, my, alpha, searchQuery);
            return;
        }
        float colW = colWidth();
        float[] colY = {0f, 0f};

                // 26.3 GUI extraction is deferred: raw GL_SCISSOR_TEST state is not
        // captured by GuiGraphicsExtractor and therefore cannot clip queued card draws.
        // Use the extractor's scissor so expanded module cards remain inside the panel.
        context.enableScissor(Math.round(x), Math.round(y),
                Math.round(x + w), Math.round(y + h));
        try {
            for (ModuleCard card : cards) {
                int column = card.column;
                float cardX = x + column * (colW + GAP * scale);
                float cardY = y + colY[column] + scrollOffset;
                float cardH = card.currentHeight(scale);
                card.setPosition(cardX, cardY, colW);
                colY[column] += cardH + GAP * scale;
                if (cardY + cardH < y - 28f * scale || cardY > y + h + 28f * scale) {
                    card.tickOffscreen();
                    continue;
                }
                card.render(context, scale, mx, my, alpha, now);
            }
        } finally {
            context.disableScissor();
        }

        float tallest = Math.max(colY[0], colY[1]);
        maxScroll = Math.max(0f, tallest - h - GAP * scale + 3f * scale);
        scrollTarget = Math.max(-maxScroll, Math.min(0f, scrollTarget));

        if (cards.isEmpty()) {
            CustomFontRenderer.drawCenteredText(context, ClientLanguage.text("ui.nothing_found", "Ничего не найдено"),
                    x + w * 0.5f, y + h * 0.42f, 7f * scale,
                    RenderUtil.withAlpha(TEXT_DIM, 0.85f * alpha), FontWeight.REGULAR);
        }
        if (maxScroll > 0.5f && scrollbarAlpha > 0.02f) {
            float thumbH = Math.max(20f * scale, h * h / (h + maxScroll));
            float thumbY = y + (-scrollOffset / maxScroll) * (h - thumbH);
            RenderUtil.drawRoundedRect(context, windowX + windowW - 4f * scale, thumbY,
                    2f * scale, thumbH, scale, RenderUtil.withAlpha(ACCENT, 0.42f * alpha * scrollbarAlpha));
        }
    }


    private void updatePerformanceStats(long now) {
        if (now - statsUpdatedAt < 500L) return;
        statsUpdatedAt = now;
        cachedFps = Math.max(1, Math.round(60f / Math.max(0.05f, RenderUtil.getFrameDelta())));
        Runtime runtime = Runtime.getRuntime();
        cachedRamUsedMb = Math.max(0L, (runtime.totalMemory() - runtime.freeMemory()) / (1024L * 1024L));
        cachedRamMaxMb = Math.max(1L, runtime.maxMemory() / (1024L * 1024L));
    }

    private void renderRightPanel(GuiGraphicsExtractor context, float alpha, long now) {
        updatePerformanceStats(now);
        float x = rightPanelX();
        float y = contentY();
        float w = RIGHT_PANEL_W * scale;
        float brandH = 96f * scale;
        float gap = 6f * scale;
        float perfH = 82f * scale;
        float perfY = y + brandH + gap;
        float quickY = perfY + perfH + gap;
        float quickH = Math.max(60f * scale, contentH() - (brandH + perfH + gap * 2f));

        GlassUtil.drawLiquidGlassPanel(context, x, y, w, brandH, 12f * scale,
                WINDOW_BG & 0x00FFFFFF, 0.72f * alpha, 0.34f * alpha, 0.78f * alpha);
        CustomFontRenderer.drawCenteredText(context, LOGO_GLYPH, x + w * 0.5f, y + 12f * scale,
                23f * scale, RenderUtil.withAlpha(ACCENT_LIGHT, alpha), FontWeight.LOGO);
        CustomFontRenderer.drawCenteredText(context, Info.DISPLAY_NAME, x + w * 0.5f, y + 43f * scale,
                8.2f * scale, RenderUtil.withAlpha(TEXT_WHITE, alpha), FontWeight.BOLD);
        CustomFontRenderer.drawCenteredText(context, "v" + Info.VERSION, x + w * 0.5f, y + 55f * scale,
                6.1f * scale, RenderUtil.withAlpha(TEXT_DIM, alpha), FontWeight.REGULAR);
        CustomFontRenderer.drawCenteredText(context, "Fabric · Minecraft " + Info.MINECRAFT_VERSION,
                x + w * 0.5f, y + 68f * scale, 5.4f * scale,
                RenderUtil.withAlpha(TEXT_DIM, alpha), FontWeight.REGULAR);
        CustomFontRenderer.drawCenteredText(context, "Больше атмосферы. Больше визуала.",
                x + w * 0.5f, y + 81f * scale, 5.1f * scale,
                RenderUtil.withAlpha(TEXT_GRAY, alpha * 0.96f), FontWeight.REGULAR);

        GlassUtil.drawLiquidGlassPanel(context, x, perfY, w, perfH, 11f * scale,
                WINDOW_BG & 0x00FFFFFF, 0.72f * alpha, 0.28f * alpha, 0.52f * alpha);
        CustomFontRenderer.drawText(context, "ПРОИЗВОДИТЕЛЬНОСТЬ", x + 8f * scale, perfY + 8f * scale,
                5.8f * scale, RenderUtil.withAlpha(ACCENT_LIGHT, alpha), FontWeight.SEMIBOLD);
        CustomFontRenderer.drawText(context, "FPS", x + 8f * scale, perfY + 25f * scale,
                6.1f * scale, RenderUtil.withAlpha(TEXT_DIM, alpha), FontWeight.REGULAR);
        CustomFontRenderer.drawRightText(context, String.valueOf(cachedFps), x + w - 8f * scale,
                perfY + 25f * scale, 6.5f * scale, RenderUtil.withAlpha(cachedFps >= 60 ? 0xFFB9E3C6 : TEXT_WHITE, alpha),
                FontWeight.SEMIBOLD);
        CustomFontRenderer.drawText(context, "RAM", x + 8f * scale, perfY + 40f * scale,
                6.1f * scale, RenderUtil.withAlpha(TEXT_DIM, alpha), FontWeight.REGULAR);
        CustomFontRenderer.drawRightText(context, formatMemory(cachedRamUsedMb) + " / " + formatMemory(cachedRamMaxMb),
                x + w - 8f * scale, perfY + 40f * scale, 5.8f * scale,
                RenderUtil.withAlpha(TEXT_WHITE, alpha), FontWeight.SEMIBOLD);
        float barX = x + 8f * scale;
        float barY = perfY + 61f * scale;
        float barW = w - 16f * scale;
        RenderUtil.drawRoundedRect(context, barX, barY, barW, 4f * scale, 2f * scale,
                RenderUtil.withAlpha(0xFFFFFF, 0.13f * alpha));
        RenderUtil.drawRoundedRect(context, barX, barY,
                barW * Math.max(0f, Math.min(1f, cachedRamUsedMb / (float) cachedRamMaxMb)),
                4f * scale, 2f * scale, RenderUtil.withAlpha(ACCENT, 0.82f * alpha));

        GlassUtil.drawLiquidGlassPanel(context, x, quickY, w, quickH, 11f * scale,
                WINDOW_BG & 0x00FFFFFF, 0.72f * alpha, 0.28f * alpha, 0.52f * alpha);
        CustomFontRenderer.drawText(context, "БЫСТРЫЕ ДЕЙСТВИЯ", x + 8f * scale, quickY + 8f * scale,
                5.8f * scale, RenderUtil.withAlpha(ACCENT_LIGHT, alpha), FontWeight.SEMIBOLD);
        drawQuickAction(context, x + 7f * scale, quickY + 26f * scale, w - 14f * scale,
                18f * scale, "Сбросить тему", alpha, 0.22f);
        drawQuickAction(context, x + 7f * scale, quickY + 49f * scale, w - 14f * scale,
                18f * scale, "Применить тему", alpha, 0.42f);
        drawQuickAction(context, x + 7f * scale, quickY + 72f * scale, w - 14f * scale,
                18f * scale, "ИИ-помощник", alpha, 0.30f);
    }

    private void renderThemePresets(GuiGraphicsExtractor context, float alpha, long now) {
        float x = contentX();
        float y = presetY();
        float w = contentW();
        float h = PRESET_H * scale;
        GlassUtil.drawLiquidGlassPanel(context, x, y, w, h, 10f * scale,
                WINDOW_BG & 0x00FFFFFF, 0.72f * alpha, 0.24f * alpha, 0.54f * alpha);
        CustomFontRenderer.drawText(context, "ВИЗУАЛЬНЫЕ ПРЕСЕТЫ", x + 8f * scale, y + 5f * scale,
                5.8f * scale, RenderUtil.withAlpha(ACCENT_LIGHT, alpha), FontWeight.SEMIBOLD);

        String[] names = {"Стандартный", "Премиум", "Атмосферный", "Минимализм"};
        int[] accents = {0xFFDCE2EA, 0xFFE5D7F5, 0xFF8DBBD6, 0xFFC6CFD8};
        float cardGap = 4f * scale;
        float cardsX = x + 8f * scale;
        float cardsY = y + 16f * scale;
        float cardW = (w - 16f * scale - cardGap * 3f) / 4f;
        float cardH = h - 20f * scale;
        for (int i = 0; i < names.length; i++) {
            float cx = cardsX + i * (cardW + cardGap);
            boolean selected = selectedThemePreset == i;
            GlassUtil.drawLiquidGlassPanel(context, cx, cardsY, cardW, cardH, 6f * scale,
                    accents[i] & 0x00FFFFFF, (selected ? 0.22f : 0.10f) * alpha,
                    selected ? 0.24f * alpha : 0.10f * alpha, selected ? 0.88f * alpha : 0.30f * alpha);
            RenderUtil.drawRoundedRect(context, cx + 5f * scale, cardsY + 4f * scale,
                    cardW - 10f * scale, 2.2f * scale, 1.1f * scale,
                    RenderUtil.withAlpha(accents[i], alpha * (selected ? 0.95f : 0.62f)));
            CustomFontRenderer.drawCenteredText(context, names[i], cx + cardW * 0.5f,
                    cardsY + 15f * scale, 5.6f * scale,
                    RenderUtil.withAlpha(selected ? TEXT_WHITE : TEXT_GRAY, alpha), FontWeight.SEMIBOLD);
            if (selected) {
                CustomFontRenderer.drawRightText(context, "✓", cx + cardW - 5f * scale,
                        cardsY + 4f * scale, 6f * scale, RenderUtil.withAlpha(TEXT_WHITE, alpha), FontWeight.BOLD);
            }
        }
    }

    private void drawQuickAction(GuiGraphicsExtractor context, float x, float y, float w, float h,
                                 String label, float alpha, float hover) {
        GlassUtil.drawLiquidGlassButton(context, x, y, w, h, 6f * scale,
                CHIP_BG & 0x00FFFFFF, 0.88f * alpha, hover);
        CustomFontRenderer.drawCenteredText(context, label, x + w * 0.5f,
                y + (h - 5.6f * scale) * 0.5f, 5.6f * scale,
                RenderUtil.withAlpha(TEXT_WHITE, alpha), FontWeight.SEMIBOLD);
    }

    private boolean handleThemePresetClick(float mx, float my, int button) {
        float x = contentX();
        float y = presetY();
        float w = contentW();
        float h = PRESET_H * scale;
        if (!hit(mx, my, x, y, w, h)) return false;
        if (button != InputConstants.MOUSE_BUTTON_LEFT) return true;

        float cardGap = 4f * scale;
        float cardsX = x + 8f * scale;
        float cardsY = y + 16f * scale;
        float cardW = (w - 16f * scale - cardGap * 3f) / 4f;
        float cardH = h - 20f * scale;
        for (int i = 0; i < 4; i++) {
            float cx = cardsX + i * (cardW + cardGap);
            if (hit(mx, my, cx, cardsY, cardW, cardH)) {
                selectedThemePreset = i;
                EnoughSoundPlayer.playScroll();
                return true;
            }
        }
        return true;
    }

    private boolean handleRightPanelClick(float mx, float my, int button) {
        float x = rightPanelX();
        float y = contentY();
        float w = RIGHT_PANEL_W * scale;
        if (!hit(mx, my, x, y, w, contentH())) return false;
        if (button != InputConstants.MOUSE_BUTTON_LEFT) return true;

        float brandH = 96f * scale;
        float gap = 6f * scale;
        float perfH = 82f * scale;
        float quickY = y + brandH + gap + perfH + gap;
        float buttonX = x + 7f * scale;
        float buttonW = w - 14f * scale;
        if (hit(mx, my, buttonX, quickY + 26f * scale, buttonW, 18f * scale)) {
            selectedThemePreset = 0;
            applyThemePreset(0);
            EnoughSoundPlayer.playScroll();
            return true;
        }
        if (hit(mx, my, buttonX, quickY + 49f * scale, buttonW, 18f * scale)) {
            applyThemePreset(selectedThemePreset);
            EnoughSoundPlayer.playEvent();
            return true;
        }
        if (hit(mx, my, buttonX, quickY + 72f * scale, buttonW, 18f * scale)) {
            selectTool(IntegratedToolPage.Type.AI_ASSISTANT);
            EnoughSoundPlayer.playScroll();
            return true;
        }
        return true;
    }

    private void applyThemePreset(int preset) {
        CustomTheme theme = ModuleManager.getInstance().get(CustomTheme.class);
        if (theme == null) return;
        int safePreset = Math.max(0, Math.min(3, preset));
        switch (safePreset) {
            case 0 -> {
                theme.accent.set(0xFFDCE2EA);
                theme.glassTransparency.set(82.0);
                theme.glassDepth.set(58.0);
                theme.glassIridescence.set(48.0);
                theme.liquidMetal.set(52.0);
            }
            case 1 -> {
                theme.accent.set(0xFFE5D7F5);
                theme.glassTransparency.set(80.0);
                theme.glassDepth.set(70.0);
                theme.glassIridescence.set(90.0);
                theme.liquidMetal.set(86.0);
            }
            case 2 -> {
                theme.accent.set(0xFF8DBBD6);
                theme.glassTransparency.set(78.0);
                theme.glassDepth.set(76.0);
                theme.glassIridescence.set(94.0);
                theme.liquidMetal.set(74.0);
            }
            case 3 -> {
                theme.accent.set(0xFFC6CFD8);
                theme.glassTransparency.set(93.0);
                theme.glassDepth.set(34.0);
                theme.glassIridescence.set(18.0);
                theme.liquidMetal.set(24.0);
            }
            default -> { }
        }
        MenuScreen.syncTheme();
    }

    private static String formatMemory(long megabytes) {
        if (megabytes >= 1024L) return String.format(Locale.ROOT, "%.1f GB", megabytes / 1024f);
        return megabytes + " MB";
    }

    private void renderHint(GuiGraphicsExtractor context, float alpha, long now) {
        String desired = null;
        boolean binding = bindingModule != null || bindingSetting != null;
        if (binding) {
            String target = bindingModule != null ? bindingModule.getName() : bindingSetting.getName();
            desired = ClientLanguage.text("ui.bind", "Бинд") + ": " + target;
        } else {
            descriptionCandidate = null;
        }
        if (desired != null && !desired.equals(shownDescription)) {
            shownDescription = desired;
            descriptionAnimation = Math.min(descriptionAnimation, 0.10f);
        }
        descriptionAnimation = RenderUtil.animate(descriptionAnimation, desired == null ? 0f : 1f,
                desired == null ? 0.16f : 0.25f, RenderUtil.getFrameDelta());
        if (shownDescription == null || descriptionAnimation < 0.02f) {
            if (desired == null) shownDescription = null;
            return;
        }
        String draw = shownDescription;
        float size = 6.7f * scale;
        float tw = CustomFontRenderer.getTextWidth(draw, size, FontWeight.REGULAR);
        float pw = Math.min(windowW - 40f * scale, tw + 20f * scale);
        float ph = 16f * scale;
        float px = windowX + (windowW - pw) * 0.5f;
        float eased = RenderUtil.easeOutCubic(descriptionAnimation);
        float py = windowY + windowH + 7f * scale + (1f - eased) * 8f * scale;
        float a = alpha * eased;
        GlassUtil.drawGlassPanel(context, px, py, pw, ph, ph * 0.5f, WINDOW_BG & 0xFFFFFF, 0.88f * a, a * a);
        draw = CustomFontRenderer.trimToWidth(draw, pw - 12f * scale, size, FontWeight.REGULAR);
        CustomFontRenderer.drawCenteredText(context, draw, px + pw * 0.5f, py + (ph - size) * 0.5f,
                size, RenderUtil.withAlpha(TEXT_WHITE, a), FontWeight.REGULAR);
    }

    public void hoverDescription(String description) {
        hoverDescription = description;
    }

    public boolean isBindingModule(Module module) { return bindingModule == module; }
    public boolean isBindingSetting(BindSetting setting) { return bindingSetting == setting; }

    public void requestModuleBind(Module module) {
        bindingModule = module;
        bindingSetting = null;
    }

    public void requestSettingBind(BindSetting setting) {
        bindingSetting = setting;
        bindingModule = null;
    }

    public void openColorPicker(ColorSetting setting, float anchorX, float anchorY) {
        if (picker != null && picker.getSetting() == setting && !picker.isClosing()) {
            picker.close();
            return;
        }
        picker = new ColorPickerPopup(setting, anchorX, anchorY, virtualW, virtualH);
    }

    public boolean isPickerOpenFor(ColorSetting setting) {
        return picker != null && picker.getSetting() == setting && !picker.isClosing();
    }

    public boolean isFocusedCard(ModuleCard card) {
        return card != null && focusedCard == card;
    }

    public void setFocusedCard(ModuleCard card) {
        if (focusedCard != null && focusedCard != card) focusedCard.clearFocus();
        focusedCard = card;
    }

    public void toggleExpanded(ModuleCard card) {
        if (expandedCard == card) {
            card.setExpanded(false);
            expandedCard = null;
        } else {
            if (expandedCard != null) expandedCard.setExpanded(false);
            expandedCard = card;
            card.setExpanded(true);
            setFocusedCard(card);
        }
        if (picker != null) picker.close();
        EnoughSoundPlayer.playScroll();
    }

    private void selectCategory(int index) {
        if (index < 0 || index >= categories.length
                || contentTransitionPhase != 0
                || activeTool == null && index == activeCategory && searchQuery.isEmpty()) return;
        contentTransitionDirection = activeTool != null ? -1 : (Integer.compare(index, activeCategory) == 0 ? 1 : Integer.compare(index, activeCategory));
        pendingCategory = index;
        pendingTool = null;
        searchQuery = "";
        searchActive = false;
        contentTransitionPhase = 1;
        contentTransitionAt = System.currentTimeMillis();
        EnoughSoundPlayer.playScroll();
    }

    private void selectTool(IntegratedToolPage.Type type) {
        if (type == null || !isToolVisible(type) || contentTransitionPhase != 0 || activeTool == type) return;
        contentTransitionDirection = 1;
        pendingTool = type;
        pendingCategory = -1;
        searchQuery = "";
        searchActive = false;
        contentTransitionPhase = 1;
        contentTransitionAt = System.currentTimeMillis();
        EnoughSoundPlayer.playScroll();
    }

    private void updateContentTransition(long now) {
        if (contentTransitionPhase == 1 && now - contentTransitionAt >= 145L) {
            closeCards();
            if (pendingTool != null) {
                activeTool = pendingTool;
                toolPage.activate(pendingTool);
            } else if (pendingCategory >= 0) {
                activeTool = null;
                activeCategory = pendingCategory;
                // The content transition already supplies the horizontal entrance. Keeping
                // card intros completed avoids a second, unrelated vertical reveal.
                rebuildCards(contentTransitionDirection, now - 5000L);
            }
            scrollOffset = scrollTarget = 0f;
            pendingTool = null;
            pendingCategory = -1;
            contentTransitionPhase = 2;
            contentTransitionAt = now;
        } else if (contentTransitionPhase == 2 && now - contentTransitionAt >= 365L) {
            contentTransitionPhase = 0;
        }
    }

    private void closeCards() {
        if (expandedCard != null) expandedCard.setExpanded(false);
        expandedCard = null;
        setFocusedCard(null);
        if (picker != null) picker.close();
    }

    private float navTargetBaseY() {
        return activeTool == null
                ? NAV_CATEGORY_Y + activeCategory * NAV_ROW_H
                : NAV_TOOLS_Y + Math.max(0, visibleTools().indexOf(activeTool)) * NAV_TOOL_ROW_H;
    }

    private static boolean isToolVisible(IntegratedToolPage.Type type) {
        return !ServerRestrictions.isToolBlocked(type.featureId());
    }

    private static List<IntegratedToolPage.Type> visibleTools() {
        return Arrays.stream(IntegratedToolPage.Type.values())
                .filter(MenuScreen::isToolVisible)
                .toList();
    }

    private int indexOf(Category category) {
        for (int i = 0; i < categories.length; i++) if (categories[i] == category) return i;
        return 0;
    }

    private void scrollToCard(ModuleCard target) {
        float[] columns = {0f, 0f};
        for (ModuleCard card : cards) {
            if (card == target) {
                float desired = -(columns[card.column] - contentH() * 0.18f);
                scrollTarget = Math.max(-Math.max(maxScroll, columns[card.column]), Math.min(0f, desired));
                return;
            }
            columns[card.column] += card.currentHeight(scale) + GAP * scale;
        }
    }

    private void focusSearchResult() {
        if (activeTool != null || cards.isEmpty()) return;
        ModuleCard target = cards.get(0);
        Module module = target.getModule();
        activeCategory = indexOf(module.getCategory());
        searchQuery = "";
        searchActive = false;
        closeCards();
        rebuildCards(0, System.currentTimeMillis() + 20L);
        target = cardCache.get(module);
        expandedCard = target;
        target.setExpanded(true);
        setFocusedCard(target);
        scrollToCard(target);
        target.highlight();
    }

    private void startClosing() {
        if (closing) return;
        captureTransientState();
        StencilUtil.resetRenderState();
        closing = true;
        EnoughSoundPlayer.playMenuClose();
        closeStart = System.currentTimeMillis();
        bindingModule = null;
        bindingSetting = null;
        if (picker != null) picker.close();
    }

    @Override
    public void removed() {
        captureTransientState();
        toolPage.close();
        StencilUtil.resetRenderState();
        super.removed();
    }

    private void captureTransientState() {
        if (transientStateCaptured) return;
        transientStateCaptured = true;
        Category category = categories.length == 0
                ? null
                : categories[Math.max(0, Math.min(categories.length - 1, activeCategory))];
        String expandedModuleId = expandedCard == null ? null : expandedCard.getModule().getId();
        ModuleCard.TransientState cardState = expandedCard == null
                ? null
                : expandedCard.captureTransientState();
        transientState = new TransientMenuState(
                System.currentTimeMillis(), category, activeTool, searchQuery,
                scrollTarget, expandedModuleId, cardState);
    }

    private void restoreTransientState(TransientMenuState state) {
        scrollOffset = scrollTarget = state.scrollTarget();
        if (activeTool != null || state.expandedModuleId() == null) return;
        for (Map.Entry<Module, ModuleCard> entry : cardCache.entrySet()) {
            if (!entry.getKey().getId().equals(state.expandedModuleId())) continue;
            ModuleCard card = entry.getValue();
            if (!cards.contains(card)) return;
            expandedCard = card;
            card.restoreTransientState(state.cardState());
            setFocusedCard(card);
            return;
        }
    }

    private static TransientMenuState recentTransientState() {
        TransientMenuState state = transientState;
        if (state == null) return null;
        if (System.currentTimeMillis() - state.savedAt() <= TRANSIENT_STATE_TTL_MS) return state;
        transientState = null;
        return null;
    }

    private record TransientMenuState(long savedAt, Category category,
                                      IntegratedToolPage.Type tool, String searchQuery,
                                      float scrollTarget, String expandedModuleId,
                                      ModuleCard.TransientState cardState) {
    }

    private boolean canInteract() {
        return !closing && System.currentTimeMillis() - openTime > 230L;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (bindingModule != null) {
            bindingModule.setKeyBind(isUnbindKey(key) ? BindKeyUtil.NONE : key);
            bindingModule = null;
            EnoughSoundPlayer.playScroll();
            return true;
        }
        if (bindingSetting != null) {
            if (isUnbindKey(key)) bindingSetting.unbind(); else bindingSetting.set(key);
            bindingSetting = null;
            EnoughSoundPlayer.playScroll();
            return true;
        }
        if (event.hasControlDown() && key == InputConstants.KEY_F) {
            searchActive = true;
            scrollOffset = scrollTarget = 0f;
            return true;
        }
        if (searchActive) {
            if (key == InputConstants.KEY_ESCAPE) {
                searchActive = false;
                if (!searchQuery.isEmpty()) {
                    searchQuery = "";
                    scrollOffset = scrollTarget = 0f;
                    if (activeTool == null) rebuildCards(0, System.currentTimeMillis() - 100L);
                }
                return true;
            }
            if (key == InputConstants.KEY_RETURN) {
                focusSearchResult();
                return true;
            }
            if (key == InputConstants.KEY_BACKSPACE) {
                if (!searchQuery.isEmpty()) {
                    int previousCodePoint = searchQuery.offsetByCodePoints(searchQuery.length(), -1);
                    searchQuery = searchQuery.substring(0, previousCodePoint);
                    typedCharIndex = -1;
                    scrollOffset = scrollTarget = 0f;
                    if (activeTool == null) rebuildCards(0, System.currentTimeMillis() - 90L);
                    EnoughSoundPlayer.playScroll();
                }
                return true;
            }
        }
        if (picker != null && !picker.isClosing() && key == InputConstants.KEY_ESCAPE) {
            picker.close();
            return true;
        }
        if (activeTool != null && toolPage.keyPressed(key)) return true;
        if (focusedCard != null && focusedCard.keyPressed(key)) return true;
        if (key == InputConstants.KEY_ESCAPE) {
            startClosing();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        int codePoint = event.codepoint();
        if (searchActive) {
            if (Character.isValidCodePoint(codePoint)
                    && !Character.isISOControl(codePoint)
                    && searchQuery.codePointCount(0, searchQuery.length()) < 40) {
                typedCharIndex = searchQuery.length();
                typedCharStartMs = System.currentTimeMillis();
                searchQuery += new String(Character.toChars(codePoint));
                scrollOffset = scrollTarget = 0f;
                if (activeTool == null) rebuildCards(0, System.currentTimeMillis() - 90L);
                EnoughSoundPlayer.playScroll();
            }
            return true;
        }
        if (!canInteract()) return true;
        if (activeTool != null) {
            if (Character.isBmpCodePoint(codePoint)) {
                if (toolPage.charTyped((char) codePoint)) return true;
            } else if (Character.isValidCodePoint(codePoint)
                    && toolPage.charTyped(Character.highSurrogate(codePoint))) {
                toolPage.charTyped(Character.lowSurrogate(codePoint));
                return true;
            }
        }
        if (focusedCard != null && focusedCard.charTyped(codePoint)) return true;
        return super.charTyped(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();
        float mx = ScreenScaleUtil.screenToVirtual(mouseX);
        float my = ScreenScaleUtil.screenToVirtual(mouseY);
        if (bindingModule != null) {
            bindingModule.setKeyBind(BindKeyUtil.mouseButtonToCode(button));
            bindingModule = null;
            EnoughSoundPlayer.playScroll();
            return true;
        }
        if (bindingSetting != null) {
            bindingSetting.set(BindKeyUtil.mouseButtonToCode(button));
            bindingSetting = null;
            EnoughSoundPlayer.playScroll();
            return true;
        }
        if (!canInteract()) return true;
        if (picker != null && !picker.isClosing()) {
            if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
                picker.close();
                return true;
            }
            if (picker.mouseClicked(mx, my, button)) return true;
            picker.close();
            if (button == InputConstants.MOUSE_BUTTON_LEFT) return true;
        }

        float sw = SIDEBAR_W * scale;
        if (hit(mx, my, windowX, windowY, sw, windowH)) {
            float rowH = NAV_ROW_H * scale;
            float categoryY = windowY + NAV_CATEGORY_Y * scale;
            for (int i = 0; i < categories.length; i++) {
                if (hit(mx, my, windowX + 8f * scale, categoryY + i * rowH, sw - 16f * scale, rowH)) {
                    selectCategory(i);
                    return true;
                }
            }
            float toolsY = windowY + NAV_TOOLS_Y * scale;
            float toolRowH = NAV_TOOL_ROW_H * scale;
            List<IntegratedToolPage.Type> types = visibleTools();
            int visibleToolCount = types.size();
            for (int i = 0; i < visibleToolCount; i++) {
                if (hit(mx, my, windowX + 8f * scale, toolsY + i * toolRowH, sw - 16f * scale, toolRowH)) {
                    if (i < types.size()) selectTool(types.get(i));
                    return true;
                }
            }
            return true;
        }

        float fieldW = 118f * scale;
        float fieldH = 19f * scale;
        float fieldX = contentX() + contentW() - fieldW - 8f * scale;
        float fieldY = windowY + (HEADER_H * scale - fieldH) * 0.5f;
        if (hit(mx, my, fieldX, fieldY, fieldW, fieldH)) {
            searchActive = true;
            scrollOffset = scrollTarget = 0f;
            setFocusedCard(null);
            return true;
        }

        if (handleThemePresetClick(mx, my, button)) return true;
        if (handleRightPanelClick(mx, my, button)) return true;

        if (hit(mx, my, contentX() - 2f * scale, contentY() - 3f * scale,
                contentW() + 4f * scale, contentH() + 6f * scale)) {
            if (activeTool != null) {
                searchActive = false;
                return toolPage.mouseClicked(mx, my, button);
            }
            searchActive = false;
            for (ModuleCard card : cards) {
                if (card.contains(mx, my, scale)) {
                    setFocusedCard(card);
                    if (card.mouseClicked(mx, my, button, scale)) dragCard = card;
                    return true;
                }
            }
            setFocusedCard(null);
            return true;
        }
        if (!hit(mx, my, windowX, windowY, windowW, windowH)) {
            setFocusedCard(null);
            toolPage.clearFocus();
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();
        float mx = ScreenScaleUtil.screenToVirtual(mouseX);
        float my = ScreenScaleUtil.screenToVirtual(mouseY);
        if (picker != null) picker.mouseReleased();
        if (dragCard != null) {
            dragCard.mouseReleased(mx, my, button, scale);
            dragCard = null;
        }
        if (activeTool != null && toolPage.mouseReleased(button)) return true;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();
        if (!canInteract()) return true;
        float mx = ScreenScaleUtil.screenToVirtual(mouseX);
        float my = ScreenScaleUtil.screenToVirtual(mouseY);
        if (picker != null && !picker.isClosing() && picker.mouseDragged(mx, my)) return true;
        if (dragCard != null && dragCard.mouseDragged(mx, my, scale)) return true;
        if (activeTool != null && toolPage.mouseDragged(mx, my, button,
                (float) deltaX / fixedScreenScale, (float) deltaY / fixedScreenScale)) return true;
        return super.mouseDragged(event, deltaX, deltaY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (!canInteract()) return true;
        float mx = ScreenScaleUtil.screenToVirtual(mouseX);
        float my = ScreenScaleUtil.screenToVirtual(mouseY);
        if (hit(mx, my, contentX() - 2f * scale, contentY() - 3f * scale,
                contentW() + 4f * scale, contentH() + 6f * scale)) {
            if (activeTool != null) return toolPage.mouseScrolled(mx, my, verticalAmount);
            for (ModuleCard card : cards) {
                if (card.contains(mx, my, scale) && card.mouseScrolled(mx, my, verticalAmount, scale)) return true;
            }
            scrollTarget += (float) verticalAmount * 22f * scale;
            scrollTarget = Math.max(-maxScroll, Math.min(0f, scrollTarget));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    private int categoryCount(Category category) {
        int count = 0;
        for (Module module : cardCache.keySet()) if (module.getCategory() == category) count++;
        return count;
    }

    private static boolean isUnbindKey(int key) {
        return key == InputConstants.KEY_ESCAPE || key == InputConstants.KEY_DELETE || key == InputConstants.KEY_BACKSPACE;
    }

    private static boolean hit(float mx, float my, float x, float y, float w, float h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private static float centeredTextY(float boxY, float boxHeight, float fontSize, FontWeight weight) {
        return boxY + (boxHeight - CustomFontRenderer.getTextHeight(fontSize, weight)) * 0.5f;
    }

    private static float intro(long now, long start, long duration) {
        return clamp((now - start) / (float) duration);
    }

    private static float clamp(float value) {
        return Math.max(0f, Math.min(1f, value));
    }
}
