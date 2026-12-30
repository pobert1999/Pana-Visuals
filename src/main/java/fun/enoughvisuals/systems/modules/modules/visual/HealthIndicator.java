package fun.enoughvisuals.systems.modules.modules.visual;

import fun.enoughvisuals.systems.hud.DragAndDrop;
import fun.enoughvisuals.systems.hud.HudDesign;
import fun.enoughvisuals.systems.modules.Module;
import fun.enoughvisuals.systems.modules.api.Category;
import fun.enoughvisuals.systems.modules.api.Register;
import fun.enoughvisuals.systems.modules.api.ModuleManager;
import fun.enoughvisuals.systems.modules.modules.client.HUD;
import fun.enoughvisuals.systems.modules.modules.utils.NameProtect;
import fun.enoughvisuals.systems.modules.settings.BooleanSetting;
import fun.enoughvisuals.systems.modules.settings.SliderSetting;
import fun.enoughvisuals.utils.font.CustomFontRenderer;
import fun.enoughvisuals.utils.font.CustomFontRenderer.FontWeight;
import fun.enoughvisuals.utils.render.RenderUtil;
import fun.enoughvisuals.utils.render.images.Draw;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

@Register(name = "Health Indicator", id = "health_indicator", description = "Полный HUD атакованной цели: голова, ник и круговое HP", category = Category.VISUAL)
public class HealthIndicator extends Module {

    private static HealthIndicator INSTANCE;
    private static final Identifier MOB_ICON = Identifier.fromNamespaceAndPath("enough", "icons/hud/whodark.png");

    public static final int COLOR_RED         = 0xFFFF5555;
    public static final int COLOR_GOLD        = 0xFFFFAA00;
    public static final int COLOR_YELLOW      = 0xFFFFFF55;
    public static final int COLOR_GREEN       = 0xFF55FF55;
    public static final int COLOR_DARK_GREEN  = 0xFF00AA00;

    public final SliderSetting targetDelay = add(new SliderSetting("Время показа (сек)", "target_delay", "Сколько секунд показывать HUD после последнего удара", 10.0, 1.0, 30.0, 1.0));
    public final BooleanSetting colorByHp = add(new BooleanSetting("Цвет по HP", "color_by_hp", "Окрашивать круг здоровья в зависимости от HP цели", true));
    public final BooleanSetting hpPrefix = add(new BooleanSetting("Префикс HP", "hp_prefix", "Показывать текст 'HP' перед цифрами", false));

    private volatile Player target = null;
    private volatile long lastAttackMs = 0L;

    public HealthIndicator() {
        INSTANCE = this;
    }

    @Override
    protected void onEnable() {
        // Preserve the full target-card behaviour for users with existing configs.
        HUD hud = ModuleManager.getInstance().get(HUD.class);
        if (hud != null && !hud.targetHud.get()) {
            hud.targetHud.set(true);
        }
    }

    public static HealthIndicator getInstance() {
        return INSTANCE;
    }

    public void recordAttack(Player victim) {
        Minecraft client = Minecraft.getInstance();
        if (!isEnabled() || victim == null || client.level == null || victim.level() != client.level) {
            return;
        }
        this.target = victim;
        this.lastAttackMs = System.currentTimeMillis();
    }

    public boolean hasActiveTarget() {
        Player t = this.target;
        Minecraft client = Minecraft.getInstance();
        if (!isEnabled() || t == null || !t.isAlive() || t.isRemoved()
                || client.level == null || t.level() != client.level) {
            target = null;
            return false;
        }
        long windowMs = targetDelay.get().longValue() * 1000L;
        return System.currentTimeMillis() - lastAttackMs < windowMs;
    }

    /** The last valid player hit by the local player, while the display timer is active. */
    public Player activeTarget() {
        return hasActiveTarget() ? target : null;
    }

    public String getDisplayText() {
        Player t = activeTarget();
        if (t == null) return "";
        int hp = (int) Math.ceil(t.getHealth());
        return hpPrefix.get() ? "HP " + hp : String.valueOf(hp);
    }

    public String getPlaceholderText() {
        return hpPrefix.get() ? "HP 20" : "20";
    }

    public void clearTarget() {
        target = null;
        lastAttackMs = 0L;
    }

    public static void renderOverlay(GuiGraphicsExtractor context) {
        HealthIndicator module = INSTANCE;
        if (module == null || !module.isEnabled() || context == null) return;

        Player target = module.activeTarget();
        if (target == null) return;

        // If the draggable Target HUD is enabled, it renders the same attacked
        // player and already includes the complete identity/equipment layout.
        // Do not draw a second, overlapping card.
        if (DragAndDrop.getInstance().isElementActive("targethud")) return;

        Minecraft client = Minecraft.getInstance();
        if (client == null || client.getWindow() == null) return;

        final float width = 180f;
        final float height = 48f;
        float screenWidth = client.getWindow().getGuiScaledWidth();
        float screenHeight = client.getWindow().getGuiScaledHeight();
        float x = (screenWidth - width) * 0.5f;
        float y = screenHeight * 0.62f;

        // One self-contained glass card: no full-screen blur request and no
        // hover-triggered blur of the background.
        HudDesign.drawRounderPanel(context, x, y, width, height, 11f, 0.98f);

        float ringX = x + 25f;
        float ringY = y + height * 0.5f;
        float ringRadius = 18f;
        float ringWidth = 2.2f;
        float health = Math.max(0f, target.getHealth());
        float absorption = Math.max(0f, target.getAbsorptionAmount());
        float maxHealth = Math.max(1f, target.getMaxHealth());
        float progress = Math.max(0f, Math.min(1f, (health + absorption) / maxHealth));

        RenderUtil.drawCrispArc(context, ringX, ringY, ringRadius, ringWidth,
                RenderUtil.withAlpha(HudDesign.TRACK, 0.98f), 1f);
        RenderUtil.drawCrispArc(context, ringX, ringY, ringRadius, ringWidth,
                module.getCurrentHpColor(), progress);

        float headSize = 28f;
        float headX = ringX - headSize * 0.5f;
        float headY = ringY - headSize * 0.5f;
        float previousExponent = RenderUtil.pushSquircleExponent(HudDesign.rounderHudExponent());
        try {
            if (target instanceof AbstractClientPlayer player) {
                Draw.imagePlayerHeadRounded(context, player.getSkin().body().texturePath(),
                        headX, headY, headSize, 7f, 1f);
            } else {
                RenderUtil.drawRoundedTextureShader(context, MOB_ICON,
                        headX, headY, headSize, headSize, 7f, 1f,
                        0f, 0f, 1f, 1f, 1f, 1f);
            }
        } finally {
            RenderUtil.restoreSquircleExponent(previousExponent);
        }

        float textX = x + 49f;
        float nameY = y + 10f;
        String name = NameProtect.protect(target.getName().getString());
        RenderUtil.drawTextWithEdgeFade(context, name, textX, nameY,
                textX, 66f, 8f, 7.8f,
                HudDesign.TEXT, FontWeight.SEMIBOLD);

        float displayHealth = health + absorption;
        String healthText = String.format(Locale.ROOT, "%.1f / %.1f", displayHealth, maxHealth);
        String label = module.hpPrefix.get() ? "HP " + healthText : healthText;
        CustomFontRenderer.drawText(context, label, textX, y + 26f,
                7.2f, module.getCurrentHpColor(), FontWeight.SEMIBOLD);

        // A compact 2-row equipment strip keeps the target card useful without
        // recreating a second large HUD panel.
        float slotX = x + 126f;
        float topY = y + 8.5f;
        float bottomY = y + 25f;
        drawItem(context, target.getMainHandItem(), slotX + 11f, topY, 8.5f);
        drawItem(context, target.getOffhandItem(), slotX + 23f, topY, 8.5f);
        drawItem(context, target.getItemBySlot(EquipmentSlot.HEAD), slotX, bottomY, 8.5f);
        drawItem(context, target.getItemBySlot(EquipmentSlot.CHEST), slotX + 10.5f, bottomY, 8.5f);
        drawItem(context, target.getItemBySlot(EquipmentSlot.LEGS), slotX + 21f, bottomY, 8.5f);
        drawItem(context, target.getItemBySlot(EquipmentSlot.FEET), slotX + 31.5f, bottomY, 8.5f);
    }

    private static void drawItem(GuiGraphicsExtractor context, ItemStack stack,
                                 float x, float y, float size) {
        if (stack == null || stack.isEmpty()) return;
        context.pose().pushMatrix();
        try {
            context.pose().translate(x, y);
            context.pose().scale(size / 16f, size / 16f);
            context.item(stack, 0, 0);
        } finally {
            context.pose().popMatrix();
        }
    }

    public int getCurrentHpColor() {
        if (!colorByHp.get()) {
            return HudDesign.accent();
        }
        Player t = this.target;
        if (t == null) {
            return HudDesign.accent();
        }
        float hp = t.getHealth();
        if (hp <= 5.0f) {
            return COLOR_RED;
        }
        if (hp <= 10.0f) {
            return COLOR_GOLD;
        }
        if (hp <= 15.0f) {
            return COLOR_YELLOW;
        }
        if (hp <= 20.0f) {
            return COLOR_GREEN;
        }
        return COLOR_DARK_GREEN;
    }

    @Override
    protected void onDisable() {
        clearTarget();
    }
}
