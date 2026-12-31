package fun.enoughvisuals.ui.hud;

import fun.enoughvisuals.systems.hud.HudDesign;
import fun.enoughvisuals.systems.hud.HudElement;
import fun.enoughvisuals.systems.hud.HudListAnimator;
import fun.enoughvisuals.systems.hud.HudMotion;
import fun.enoughvisuals.systems.hud.HudRollingText;
import fun.enoughvisuals.systems.modules.settings.ModeSetting;
import fun.enoughvisuals.systems.modules.settings.SliderSetting;
import fun.enoughvisuals.utils.font.CustomFontRenderer;
import fun.enoughvisuals.utils.font.CustomFontRenderer.FontWeight;
import fun.enoughvisuals.utils.font.HudIcons;
import fun.enoughvisuals.utils.render.RenderUtil;
import fun.enoughvisuals.utils.system.ClientLanguage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class EffectsHud extends HudElement {
    private static final float FIGMA_WIDTH = 237f;
    private static final float FIGMA_BASE_HEIGHT = 97f;
    private static final float FIGMA_ROW_STEP = 28f;
    private static final float FIGMA_TO_HUD = 1.8f;

    public final SliderSetting scale = addSetting(HudDesign.scaleSetting());
    public final ModeSetting viewMode = addSetting(new ModeSetting(
            "Вид", "view_mode", "Стиль отображения эффектов", "panel", "panel", "cards"));

    private final HudListAnimator rows = new HudListAnimator();
    private final Map<String, EffectLine> lines = new LinkedHashMap<>();
    private final Map<String, HudRollingText> timerAnimations = new LinkedHashMap<>();

    public EffectsHud(float x, float y) {
        super(x, y, 118.5f, 76.5f);
    }

    @Override
    protected void update(float delta) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) return;
        float frameDelta = RenderUtil.getFrameDelta();
        float s = HudDesign.scale(scale, 0.90f);
        float u = s / FIGMA_TO_HUD;
        boolean editing = client.gui.screen() instanceof ChatScreen;

        List<MobEffectInstance> active = new ArrayList<>(client.player.getActiveEffectsMap().values());
        active.sort(Comparator.comparingInt(EffectsHud::sortDuration).reversed());
        if (active.isEmpty() && editing) {
            active.add(new MobEffectInstance(MobEffects.STRENGTH, 91 * 20, 0));
            active.add(new MobEffectInstance(MobEffects.SPEED, 14 * 20, 1));
            active.add(new MobEffectInstance(MobEffects.BLINDNESS, 4 * 20, 0));
        }

        Map<String, EffectLine> next = new LinkedHashMap<>();
        for (MobEffectInstance effect : active) {
            String key = "effect:" + BuiltInRegistries.MOB_EFFECT.getKey(effect.getEffect().value());
            next.put(key, EffectLine.effect(effect));
        }
        DonatePotionRegistry.Match donate = DonatePotionRegistry.match(active);
        if (donate == null && editing) {
            donate = new DonatePotionRegistry.Match("\u0417\u0435\u043b\u044c\u0435 \u0410\u0441\u0441\u0430\u0441\u0438\u043d\u0430", 72 * 20);
        }
        if (donate != null) next.put("donate:" + donate.name(), EffectLine.donate(donate));

        lines.putAll(next);
        next.forEach((key, line) -> timerAnimations
                .computeIfAbsent(key, ignored -> new HudRollingText(line.time()))
                .set(line.time()));
        List<String> keys = new ArrayList<>(next.keySet());
        rows.update(keys, FIGMA_ROW_STEP * u, frameDelta);
        lines.keySet().removeIf(key -> rows.rows().stream().noneMatch(row -> row.key().equals(key)));
        timerAnimations.keySet().removeIf(key -> rows.rows().stream()
                .noneMatch(row -> row.key().equals(key)));

        List<HudListAnimator.Row> animatedRows = rows.rows();
        boolean hasRows = !animatedRows.isEmpty();
        float collapsedH = 43f * u;
        float targetH = collapsedH;
        if (hasRows) {
            HudListAnimator.Row last = animatedRows.get(animatedRows.size() - 1);
            float baseHeight = viewMode.is("cards") ? 80f : FIGMA_BASE_HEIGHT;
            targetH = baseHeight * u + last.position();
        }

        float viewportHeight = HudElement.hudScreenHeight();
        float maxHeight = Math.max(collapsedH, viewportHeight - 12f);
        targetH = Math.min(targetH, maxHeight);
        setWidth(HudMotion.damp(getWidth(), FIGMA_WIDTH * u, 0.22f, frameDelta));
        setHeight(HudMotion.damp(getHeight(), targetH, 0.22f, frameDelta));
        float maxY = Math.max(6f, viewportHeight - getHeight() - 6f);
        setY(Math.max(6f, Math.min(getY(), maxY)));
        float maxX = Math.max(6f, HudElement.hudScreenWidth() - getWidth() - 6f);
        setX(Math.max(6f, Math.min(getX(), maxX)));
        setContentVisibleTarget(hasRows || getHeight() > collapsedH + 0.6f * u);
    }

    @Override
    protected void renderContent(GuiGraphicsExtractor ctx, float x, float y, float w, float h,
                                 float delta, float alpha) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || h <= 0.5f) return;
        float s = HudDesign.scale(scale, 0.90f);
        float u = s / FIGMA_TO_HUD;
        boolean cards = viewMode.is("cards");

        // Panel remains the original single-surface layout. Cards keeps a compact
        // header and gives each effect its own low-cost rounded surface.
        if (cards) {
            HudDesign.drawRounderPanel(ctx, x, y, w, 40f * u, 14f * u, alpha);
        } else {
            HudDesign.drawRounderPanel(ctx, x, y, w, h, 23f * u, alpha);
        }

        ctx.enableScissor(Math.round(x), Math.round(y), Math.round(x + w), Math.round(y + h));
        try {
            CustomFontRenderer.drawText(ctx, HudIcons.FLASK, x + 17f * u, y + 8f * u,
                    26f * u, RenderUtil.withAlpha(HudDesign.accent(), alpha), FontWeight.HUD_ICONS);
            CustomFontRenderer.drawText(ctx, ClientLanguage.text("ui.hud.effects", "Эффекты"),
                    x + 51f * u, y + 11f * u,
                    16f * u, RenderUtil.withAlpha(HudDesign.TEXT, alpha), FontWeight.MEDIUM);

            List<HudListAnimator.Row> animatedRows = rows.rows();
            float bodyStart = y + (cards ? 48f : 59f) * u;
            if (cards) {
                renderCardRows(ctx, x, y, w, h, u, alpha, bodyStart, animatedRows);
            } else {
                renderPanelRows(ctx, x, y, w, h, u, alpha, bodyStart, animatedRows);
            }
        } finally {
            ctx.disableScissor();
        }
    }

    private void renderPanelRows(GuiGraphicsExtractor ctx, float x, float y, float w, float h,
                                 float u, float alpha, float bodyStart,
                                 List<HudListAnimator.Row> animatedRows) {
        for (HudListAnimator.Row row : animatedRows) {
            EffectLine line = lines.get(row.key());
            if (line == null) continue;
            float rowAlpha = rowAlpha(alpha, row);
            float rowY = Math.round(bodyStart + row.position());
            if (rowAlpha <= 0.01f || rowY > y + h) continue;

            drawEffectIcon(ctx, line, x + 18f * u, rowY + 1f * u, 20f * u, rowAlpha);

            int semanticColor = line.urgent() ? HudDesign.DANGER : HudDesign.accent();
            HudRollingText timer = timerAnimations.get(row.key());
            float timerTextWidth = timer == null
                    ? CustomFontRenderer.getTextWidth(line.time(), 13.6f * u, FontWeight.MEDIUM)
                    : timer.width(13.6f * u, FontWeight.MEDIUM);
            float timerW = Math.max(34f * u, timerTextWidth + 10f * u);
            float timerX = x + w - 13f * u - timerW;
            String name = CustomFontRenderer.trimToWidth(line.name(),
                    Math.max(10f * u, timerX - (x + 44f * u) - 8f * u),
                    14f * u, FontWeight.MEDIUM);
            int nameColor = line.harmful() ? HudDesign.DANGER : HudDesign.TEXT;
            CustomFontRenderer.drawText(ctx, name, x + 44f * u, rowY + 4f * u,
                    14f * u, RenderUtil.withAlpha(nameColor, rowAlpha), FontWeight.MEDIUM);
            RenderUtil.drawRoundedRectAntialiased(ctx, timerX, rowY, timerW, 22f * u, 6f * u,
                    RenderUtil.withAlpha(semanticColor, rowAlpha * 0.20f));
            drawTimer(ctx, timer, line.time(), timerX + timerW * 0.5f,
                    rowY + 3f * u, timerW - 4f * u, 13.6f * u, rowAlpha, semanticColor);
        }
    }

    private void renderCardRows(GuiGraphicsExtractor ctx, float x, float y, float w, float h,
                                float u, float alpha, float bodyStart,
                                List<HudListAnimator.Row> animatedRows) {
        float cardX = x + 7f * u;
        float cardW = Math.max(24f * u, w - 14f * u);
        float cardH = 23f * u;

        for (HudListAnimator.Row row : animatedRows) {
            EffectLine line = lines.get(row.key());
            if (line == null) continue;
            float rowAlpha = rowAlpha(alpha, row);
            float rowY = Math.round(bodyStart + row.position());
            if (rowAlpha <= 0.01f || rowY > y + h) continue;

            RenderUtil.drawRoundedRectAntialiased(ctx, cardX, rowY, cardW, cardH, 7.5f * u,
                    RenderUtil.withAlpha(HudDesign.PANEL, rowAlpha * 0.80f));
            RenderUtil.drawRoundedOutline(ctx, cardX + 0.35f * u, rowY + 0.35f * u,
                    cardW - 0.7f * u, cardH - 0.7f * u, 7.2f * u, 0.55f * u,
                    RenderUtil.withAlpha(HudDesign.DIVIDER, rowAlpha * 0.55f));

            drawEffectIcon(ctx, line, cardX + 6f * u, rowY + 2.5f * u,
                    18f * u, rowAlpha);

            int semanticColor = line.urgent() ? HudDesign.DANGER : HudDesign.accent();
            HudRollingText timer = timerAnimations.get(row.key());
            float timerTextWidth = timer == null
                    ? CustomFontRenderer.getTextWidth(line.time(), 10.7f * u, FontWeight.MEDIUM)
                    : timer.width(10.7f * u, FontWeight.MEDIUM);
            float timerW = Math.max(30f * u, timerTextWidth + 7f * u);
            float timerX = cardX + cardW - 5f * u - timerW;
            float nameX = cardX + 29f * u;
            float nameMax = Math.max(6f * u, timerX - nameX - 4f * u);
            String name = CustomFontRenderer.trimToWidth(
                    line.name(), nameMax, 11.6f * u, FontWeight.MEDIUM);
            int nameColor = line.harmful() ? HudDesign.DANGER : HudDesign.TEXT;
            CustomFontRenderer.drawText(ctx, name, nameX, rowY + 7f * u,
                    11.6f * u, RenderUtil.withAlpha(nameColor, rowAlpha), FontWeight.MEDIUM);

            RenderUtil.drawRoundedRectAntialiased(ctx, timerX, rowY + 3f * u,
                    timerW, 17f * u, 5f * u,
                    RenderUtil.withAlpha(semanticColor, rowAlpha * 0.18f));
            drawTimer(ctx, timer, line.time(), timerX + timerW * 0.5f,
                    rowY + 5.2f * u, timerW - 3f * u, 10.7f * u, rowAlpha, semanticColor);
        }
    }

    private float rowAlpha(float alpha, HudListAnimator.Row row) {
        float panelReveal = clamp01((getContentAnim() - 0.18f) / 0.82f);
        return alpha * RenderUtil.easeOutQuad(row.visibility())
                * RenderUtil.easeOutQuad(panelReveal);
    }

    private static void drawTimer(GuiGraphicsExtractor ctx, HudRollingText timer, String fallback,
                                  float centerX, float y, float maxWidth, float fontSize,
                                  float alpha, int color) {
        if (timer == null) {
            CustomFontRenderer.drawCenteredText(ctx, fallback, centerX, y,
                    fontSize, RenderUtil.withAlpha(color, alpha), FontWeight.MEDIUM);
        } else {
            timer.drawCentered(ctx, centerX, y, maxWidth, fontSize, alpha,
                    color, FontWeight.MEDIUM);
        }
    }

    private static void drawEffectIcon(GuiGraphicsExtractor ctx, EffectLine line,
                                       float x, float y, float size, float alpha) {
        if (line.donate()) {
            drawItem(ctx, line.stack(), x, y, size, alpha);
            return;
        }
        Identifier effectId = BuiltInRegistries.MOB_EFFECT.getKey(line.effect().getEffect().value());
        if (effectId == null) return;
        Identifier icon = Identifier.fromNamespaceAndPath(effectId.getNamespace(),
                "textures/mob_effect/" + effectId.getPath() + ".png");
        int iconX = Math.round(x);
        int iconY = Math.round(y);
        int iconSize = Math.round(size);
        ctx.blit(RenderPipelines.GUI_TEXTURED, icon, iconX, iconY, 0.0f, 0.0f,
                iconSize, iconSize, 18, 18, RenderUtil.withAlpha(0xFFFFFF, alpha));
    }

    private static int sortDuration(MobEffectInstance effect) {
        return effect.isInfiniteDuration() ? Integer.MAX_VALUE : effect.getDuration();
    }

    @Override
    protected float getHiddenContentScale() {
        return 0.84f;
    }

    private static void drawItem(GuiGraphicsExtractor ctx, ItemStack stack, float x, float y,
                                 float size, float alpha) {
        ctx.pose().pushMatrix();
        ctx.pose().translate(x, y);
        ctx.pose().scale(size / 16f, size / 16f);
        ctx.item(stack, 0, 0);
        ctx.pose().popMatrix();
    }

    private static void drawGradientText(GuiGraphicsExtractor ctx, String text, float x, float y,
                                         float size, int from, int to, float alpha) {
        float cursor = x;
        int denominator = Math.max(1, text.length() - 1);
        for (int index = 0; index < text.length(); index++) {
            String glyph = String.valueOf(text.charAt(index));
            int color = RenderUtil.lerpColor(from, to, index / (float) denominator);
            CustomFontRenderer.drawText(ctx, glyph, cursor, y, size,
                    RenderUtil.withAlpha(color, alpha), FontWeight.MEDIUM);
            cursor += CustomFontRenderer.getTextWidth(glyph, size, FontWeight.MEDIUM);
        }
    }

    private record EffectLine(MobEffectInstance effect, ItemStack stack, String name,
                              String time, boolean harmful, boolean urgent, boolean donate) {
        static EffectLine effect(MobEffectInstance effect) {
            String name = effect.getEffect().value().getDisplayName().getString()
                    + " " + roman(effect.getAmplifier() + 1);
            String time = formatTime(effect.getDuration(), effect.isInfiniteDuration());
            boolean harmful = effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL;
            return new EffectLine(effect, ItemStack.EMPTY, name, time, harmful,
                    !effect.isInfiniteDuration() && effect.getDuration() <= 15 * 20, false);
        }

        static EffectLine donate(DonatePotionRegistry.Match match) {
            return new EffectLine(null, new ItemStack(Items.POTION), match.name(),
                    formatTime(match.durationTicks(), false), false,
                    match.durationTicks() <= 15 * 20, true);
        }
    }

    private static String formatTime(int ticks, boolean infinite) {
        if (infinite) return "\u221E";
        int seconds = Math.max(0, ticks / 20);
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }

    private static String roman(int level) {
        String[] values = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
        return level >= 1 && level <= values.length ? values[level - 1] : Integer.toString(level);
    }
}
