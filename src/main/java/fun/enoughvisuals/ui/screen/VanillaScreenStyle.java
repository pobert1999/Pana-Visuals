package fun.enoughvisuals.ui.screen;

import fun.enoughvisuals.systems.modules.modules.client.CustomTheme;
import fun.enoughvisuals.utils.font.CustomFontRenderer;
import fun.enoughvisuals.utils.font.CustomFontRenderer.FontWeight;
import fun.enoughvisuals.utils.font.HudIcons;
import fun.enoughvisuals.utils.font.SolarIcons;
import fun.enoughvisuals.utils.render.RenderUtil;
import fun.enoughvisuals.utils.render.blur.GlassUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

public final class VanillaScreenStyle {
    private static final int BUTTON = 0xFF101720;
    private static final int BUTTON_HOVER = 0xFF202B37;
    private static final int TEXT = 0xFFF1F3F6;
    private static final int TEXT_DISABLED = 0xFF858F9C;
    private static Screen lastScreen;
    private static long screenOpenedAt;

    private VanillaScreenStyle() {
    }

    /** Screens whose full widget language is owned by Enough Visuals. */
    public static boolean shouldStyle() {
        if (!CustomTheme.glassScreensEnabled()) return false;
        Screen screen = Minecraft.getInstance().gui.screen();
        return screen instanceof PauseScreen
                || screen instanceof OptionsScreen
                || screen instanceof OptionsSubScreen
                || screen instanceof TitleScreen;
    }

    public static boolean shouldStyleButton(AbstractWidget widget) {
        if (!CustomTheme.glassScreensEnabled()) return false;
        if (shouldStyle()) return true;

        Screen screen = Minecraft.getInstance().gui.screen();
        if (!(screen instanceof SelectWorldScreen || screen instanceof JoinMultiplayerScreen
                || screen instanceof CreateWorldScreen)) {
            return false;
        }
        if (widget.getY() < screen.height - 55) return false;
        if (!(widget.getMessage().getContents() instanceof TranslatableContents content)) return false;

        return switch (content.getKey()) {
            case "selectWorld.select", "selectWorld.create", "selectWorld.edit", "selectWorld.delete",
                    "selectWorld.recreate", "selectServer.select", "selectServer.add", "selectServer.direct",
                    "selectServer.edit", "selectServer.delete", "selectServer.refresh", "addServer.add",
                    "gui.back", "gui.cancel" -> true;
            default -> false;
        };
    }

    public static void drawButton(GuiGraphicsExtractor context, AbstractWidget widget, float alpha, float hover) {
        pushButtonHover(context, widget, hover);
        try {
            drawButtonBody(context, widget, alpha, hover);
        } finally {
            context.pose().popMatrix();
        }
    }

    private static void drawButtonBody(GuiGraphicsExtractor context, AbstractWidget widget, float alpha, float hover) {
        float x = widget.getX();
        float y = widget.getY();
        float width = widget.getWidth();
        float height = widget.getHeight();
        float opacity = alpha * appearance() * (widget.active ? 1f : 0.44f);
        float radius = Math.min(7f, height * 0.30f);

        RenderUtil.drawShadow(context, x, y + 0.8f, width, height, radius, 4.5f,
                RenderUtil.withAlpha(0xFF000000, opacity * (0.16f + hover * 0.07f)));
        int surface = RenderUtil.lerpColor(BUTTON, BUTTON_HOVER, hover);
        GlassUtil.drawLiquidGlassPanel(context, x, y, width, height, radius,
                surface & 0x00FFFFFF, opacity * 0.91f, 0f,
                opacity * (0.24f + hover * 0.43f));

        // A tiny pearl accent on the left edge communicates hover/focus without RGB glow.
        fillRect(context, x + 2.2f, y + 4f, x + 3.05f, y + height - 4f,
                RenderUtil.withAlpha(0xFFE5EBF2, opacity * (0.035f + hover * 0.30f)));

        Icon icon = iconFor(widget.getMessage());
        float textSize = 6.45f;
        float maxTextWidth = width - (icon == null ? 13f : 31f);
        String label = CustomFontRenderer.trimToWidth(widget.getMessage().getString(), maxTextWidth,
                textSize, FontWeight.SEMIBOLD);
        float textY = y + (height - CustomFontRenderer.getTextHeight(textSize, FontWeight.SEMIBOLD)) * 0.5f - 0.15f;
        float textCenter = x + width * 0.5f;
        CustomFontRenderer.drawCenteredText(context, label, textCenter, textY, textSize,
                RenderUtil.withAlpha(widget.active ? TEXT : TEXT_DISABLED, opacity), FontWeight.SEMIBOLD);

        if (icon != null) {
            float iconSize = icon.weight == FontWeight.MENU ? 8.6f : 9f;
            float iconY = y + (height - CustomFontRenderer.getTextHeight(iconSize, icon.weight)) * 0.5f - 0.25f;
            CustomFontRenderer.drawCenteredText(context, icon.glyph, x + 10f, iconY, iconSize,
                    RenderUtil.withAlpha(RenderUtil.lerpColor(0xFFB8C1CC, TEXT, hover), opacity), icon.weight);
        }
    }

    public static void drawSlider(GuiGraphicsExtractor context, AbstractWidget widget, double value,
                                  float alpha, float hover) {
        pushButtonHover(context, widget, hover);
        try {
            drawButtonBody(context, widget, alpha, hover);
            float x = widget.getX() + 6f;
            float width = Math.max(1f, widget.getWidth() - 12f);
            float y = widget.getY() + widget.getHeight() - 4.3f;
            float progress = (float) Math.max(0.0, Math.min(1.0, value));
            float trackHeight = 1.7f;
            RenderUtil.drawRoundedRect(context, x, y, width, trackHeight, trackHeight * 0.5f,
                    RenderUtil.withAlpha(0xFF788493, alpha * 0.30f));
            if (progress > 0.001f) {
                float fillWidth = Math.max(trackHeight, width * progress);
                RenderUtil.drawRoundedRect(context, x, y, fillWidth, trackHeight, trackHeight * 0.5f,
                        RenderUtil.withAlpha(accent(), alpha * 0.96f));
            }
            float knobX = x + width * progress;
            RenderUtil.drawCircle(context, knobX + 0.25f, y + trackHeight * 0.5f + 0.35f,
                    3.25f, RenderUtil.withAlpha(0xFF000000, alpha * 0.24f));
            RenderUtil.drawCircle(context, knobX, y + trackHeight * 0.5f,
                    2.9f, RenderUtil.withAlpha(0xFFE0E6ED, alpha));
            RenderUtil.drawCircle(context, knobX - 0.25f, y + trackHeight * 0.5f - 0.3f,
                    1.45f, RenderUtil.withAlpha(0xFFFFFFFF, alpha * 0.78f));
        } finally {
            context.pose().popMatrix();
        }
    }

    private static void pushButtonHover(GuiGraphicsExtractor context, AbstractWidget widget, float hover) {
        float scale = 1f + hover * 0.018f;
        float centerX = widget.getX() + widget.getWidth() * 0.5f;
        float centerY = widget.getY() + widget.getHeight() * 0.5f;
        context.pose().pushMatrix();
        context.pose().translate(centerX, centerY);
        context.pose().scale(scale, scale);
        context.pose().translate(-centerX, -centerY);
    }

    private static void fillRect(GuiGraphicsExtractor context, float x1, float y1,
                                 float x2, float y2, int color) {
        context.fill(Math.round(x1), Math.round(y1), Math.round(x2), Math.round(y2), color);
    }

    public static float animateHover(float current, boolean hovered, long elapsedNanos) {
        float dt = Math.min(0.05f, Math.max(0f, elapsedNanos / 1_000_000_000f));
        float response = 1f - (float) Math.exp(-15f * CustomTheme.screenAnimationSpeed() * dt);
        return current + ((hovered ? 1f : 0f) - current) * response;
    }

    public static float appearance() {
        if (!CustomTheme.screenAnimationsEnabled()) return 1f;
        ensureScreenState();
        float speed = CustomTheme.screenAnimationSpeed();
        long duration = (long) (430_000_000L / Math.max(0.5f, speed));
        float progress = clamp((System.nanoTime() - screenOpenedAt) / (float) duration);
        return RenderUtil.easeOutCubic(progress);
    }

    private static void ensureScreenState() {
        Screen screen = Minecraft.getInstance().gui.screen();
        if (screen == lastScreen) return;
        lastScreen = screen;
        screenOpenedAt = System.nanoTime();
    }

    private static float clamp(float value) {
        return Math.min(1f, Math.max(0f, value));
    }

    private static int accent() {
        return CustomTheme.guiAccent();
    }

    private static Icon iconFor(Component message) {
        Screen screen = Minecraft.getInstance().gui.screen();
        if (!(screen instanceof PauseScreen)) return null;
        if (!(message.getContents() instanceof TranslatableContents content)) return null;
        return switch (content.getKey()) {
            case "menu.returnToGame" -> solar(SolarIcons.PLAY);
            case "gui.advancements" -> solar(SolarIcons.MEDAL_RIBBON_STAR);
            case "gui.stats" -> solar(SolarIcons.CHAT_SQUARE_STATS);
            case "menu.sendFeedback", "menu.feedback" -> solar(SolarIcons.FEEDBACK_STAR);
            case "menu.reportBugs" -> solar(SolarIcons.BUG);
            case "menu.options" -> new Icon("\uF001", FontWeight.MENU);
            case "menu.shareToLan" -> new Icon(HudIcons.SERVER, FontWeight.HUD_ICONS);
            case "menu.playerReporting" -> solar(SolarIcons.USER);
            case "menu.server_links" -> solar(SolarIcons.LINK);
            case "menu.returnToMenu", "menu.disconnect" -> new Icon("\uF000", FontWeight.MENU);
            default -> null;
        };
    }

    private static Icon solar(String glyph) {
        return new Icon(glyph, FontWeight.SOLAR_ICONS);
    }

    private record Icon(String glyph, FontWeight weight) {
    }
}
