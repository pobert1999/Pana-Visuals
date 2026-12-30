package fun.enoughvisuals.systems.modules.modules.visual;

import fun.enoughvisuals.systems.modules.Module;
import fun.enoughvisuals.systems.modules.api.Category;
import fun.enoughvisuals.systems.modules.api.Register;
import fun.enoughvisuals.systems.modules.modules.client.CustomTheme;
import fun.enoughvisuals.systems.modules.settings.BooleanSetting;
import fun.enoughvisuals.systems.modules.settings.MultiItemSelectSetting;
import fun.enoughvisuals.systems.modules.settings.SliderSetting;
import fun.enoughvisuals.utils.font.CustomFontRenderer;
import fun.enoughvisuals.utils.font.CustomFontRenderer.FontWeight;
import fun.enoughvisuals.utils.render.ScreenScaleUtil;
import fun.enoughvisuals.utils.render.blur.GlassUtil;
import org.joml.Quaternionf;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.Set;
import net.minecraft.client.multiplayer.ClientLevel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.HashSet;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

@Register(name="Item Light", id="item_light", description="Подсвечивает выпавшие предметы", category = Category.VISUAL)
public class ItemLight extends Module {

    private static ItemLight INSTANCE;
    private static final Logger LOGGER = LoggerFactory.getLogger("EnoughVisuals/ItemLight");
    private static final long SCAN_INTERVAL_NANOS = 120_000_000L; // 8.3 Hz

    private final List<ItemCluster> cachedClusters = new ArrayList<>();
    private ClientLevel cachedLevel;
    private Vec3 cachedCameraPosition;
    private Vec3 cachedPlayerPosition;
    private long lastScanNanos;
    private int cachedSelectionHash;
    private boolean cachedShowAll;
    private boolean hasCachedScan;

    public final BooleanSetting showAll = add(new BooleanSetting("Показать все", "show_all", "Показывать все предметы", true));

    public final MultiItemSelectSetting selectedItems = add(new MultiItemSelectSetting("Предметы", "items", "Выбранные предметы", new HashSet<>()) {
        @Override
        public boolean isVisible() {
            return !showAll.get();
        }
    });

    public final SliderSetting size = add(new SliderSetting("Размер", "size", "Размер плашки", 1.0, 0.5, 2.0, 0.05));

    public ItemLight() {
        INSTANCE = this;
    }

    public static void renderOverlay(GuiGraphicsExtractor ctx, float tickDelta) {
        ItemLight module = INSTANCE;
        if (module == null || !module.isEnabled() || mc.level == null || mc.player == null) return;

        try {
            Camera camera = mc.gameRenderer.mainCamera();
            module.refreshItemClusters(camera, tickDelta);

            float scale = module.size.get().floatValue();
            for (ItemCluster cluster : module.cachedClusters) {
                Vec3 pos2d = projectToScreen(
                        cluster.center.x, cluster.center.y, cluster.center.z, camera, tickDelta);
                if (pos2d == null) continue;

                float baseRowHeight = 13f;
                float baseGap = 2.5f;
                float scaledRowHeight = baseRowHeight * scale;
                float scaledGap = baseGap * scale;
                float totalHeight = cluster.items.size() * scaledRowHeight
                        + Math.max(0, cluster.items.size() - 1) * scaledGap;
                float currentY = (float) pos2d.y - totalHeight * 0.5f + scaledRowHeight * 0.5f;

                for (ItemStack stack : cluster.items) {
                    module.drawItemLabel(ctx, stack, (float) pos2d.x, currentY, scale);
                    currentY += scaledRowHeight + scaledGap;
                }
            }
        } catch (RuntimeException error) {
            LOGGER.error("Item Light failed; disabling only this HUD module", error);
            module.disableSilent();
        }
    }

    /**
     * Raycasts and item clustering are CPU-side world queries. Repeating them
     * from the HUD extraction hook every frame causes O(items × 60) work.
     * Cache the result for 120 ms and invalidate promptly when the view,
     * player, world or item filter changes.
     */
    private void refreshItemClusters(Camera camera, float tickDelta) {
        Vec3 cameraPosition = camera.position();
        Vec3 playerPosition = mc.player.position();
        Set<String> selected = selectedItems.get();
        boolean showEveryItem = showAll.get();
        boolean filterSelection = shouldFilterSelection(showEveryItem, selected);
        int selectionHash = filterSelection ? selected.hashCode() : 0;

        boolean moved = cachedCameraPosition == null || cachedPlayerPosition == null
                || cachedCameraPosition.distanceToSqr(cameraPosition) > 0.0625
                || cachedPlayerPosition.distanceToSqr(playerPosition) > 0.0625;
        boolean configChanged = cachedShowAll != showEveryItem
                || cachedSelectionHash != selectionHash;
        boolean worldChanged = cachedLevel != mc.level;
        long now = System.nanoTime();

        if (hasCachedScan && !shouldRefreshClusters(now - lastScanNanos,
                moved || configChanged || worldChanged)) {
            return;
        }

        cachedClusters.clear();
        AABB searchBox = mc.player.getBoundingBox().inflate(30.0);
        for (Entity entity : mc.level.getEntities(
                mc.player, searchBox, candidate -> candidate instanceof ItemEntity)) {
            ItemEntity itemEntity = (ItemEntity) entity;
            ItemStack stack = itemEntity.getItem();
            if (stack.isEmpty() || cameraPosition.distanceToSqr(itemEntity.position()) > 900.0) {
                continue;
            }

            if (filterSelection) {
                String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                if (!selected.contains(itemId)) continue;
            }

            Vec3 itemPosition = new Vec3(
                    Mth.lerp(tickDelta, itemEntity.xo, itemEntity.getX()),
                    Mth.lerp(tickDelta, itemEntity.yo, itemEntity.getY()) + 0.35,
                    Mth.lerp(tickDelta, itemEntity.zo, itemEntity.getZ())
            );
            BlockHitResult hit = mc.level.clip(new ClipContext(
                    cameraPosition, itemPosition,
                    ClipContext.Block.VISUAL,
                    ClipContext.Fluid.NONE,
                    mc.player
            ));
            if (hit.getType() != HitResult.Type.MISS) continue;

            boolean merged = false;
            for (ItemCluster cluster : cachedClusters) {
                if (cluster.center.distanceTo(itemPosition) <= 1.5) {
                    cluster.addOrMerge(stack);
                    merged = true;
                    break;
                }
            }
            if (!merged) cachedClusters.add(new ItemCluster(itemPosition, stack));
        }

        cachedLevel = mc.level;
        cachedCameraPosition = cameraPosition;
        cachedPlayerPosition = playerPosition;
        cachedShowAll = showEveryItem;
        cachedSelectionHash = selectionHash;
        lastScanNanos = now;
        hasCachedScan = true;
    }

    static boolean shouldFilterSelection(boolean showAll, Set<String> selected) {
        return !showAll && selected != null && !selected.isEmpty();
    }

    static boolean shouldRefreshClusters(long elapsedNanos, boolean invalidated) {
        return invalidated || elapsedNanos < 0L || elapsedNanos >= SCAN_INTERVAL_NANOS;
    }

    @Override
    protected void onDisable() {
        cachedClusters.clear();
        cachedLevel = null;
        cachedCameraPosition = null;
        cachedPlayerPosition = null;
        lastScanNanos = 0L;
        hasCachedScan = false;
        cachedSelectionHash = 0;
    }

    private void drawItemLabel(GuiGraphicsExtractor ctx, ItemStack stack, float x, float y, float scale) {
        String name = stack.getHoverName().getString();
        String count = "x" + stack.getCount();

        float nameSize = 5.8f;
        float countSize = 5.2f;
        float iconSize = 9.5f;
        float gap = 2.5f;
        float height = 13f;
        float paddingX = 5.5f;

        float nameWidth = CustomFontRenderer.getTextWidth(name, nameSize, FontWeight.SEMIBOLD);
        float countWidth = CustomFontRenderer.getTextWidth(count, countSize, FontWeight.SEMIBOLD);
        float totalWidth = iconSize + gap + nameWidth + gap + countWidth;

        float scaledWidth = totalWidth * scale;
        float scaledHeight = height * scale;
        float scaledPaddingX = paddingX * scale;
        float scaledRadius = 3.5f * scale;

        float absStartX = x - (scaledWidth / 2f);
        float absStartY = y - (scaledHeight / 2f);

        GlassUtil.drawGlassPanel(ctx, absStartX - scaledPaddingX, absStartY, scaledWidth + (scaledPaddingX * 2), scaledHeight, scaledRadius, CustomTheme.itemPanelTint(), CustomTheme.itemPanelTintAlpha(), 1.0f);

        float startX = -(totalWidth / 2f);
        float startY = -(height / 2f);

        ctx.pose().pushMatrix();
        ctx.pose().translate(x, y);
        ctx.pose().scale(scale, scale);

        float textOffsetY = -0.5f;

        float iconY = startY + (height - iconSize) / 2f - 0.5f;
        ctx.pose().pushMatrix();
        ctx.pose().translate(startX, iconY);
        ctx.pose().scale(iconSize / 16f, iconSize / 16f);
        ctx.item(stack, 0, 0);
        ctx.pose().popMatrix();

        float textY = startY + (height - nameSize) / 2f + textOffsetY;
        float textX = startX + iconSize + gap;
        CustomFontRenderer.drawText(ctx, name, textX, textY, nameSize, 0xFFFFFFFF, FontWeight.SEMIBOLD);

        float countY = startY + (height - countSize) / 2f + textOffsetY;
        float countX = textX + nameWidth + gap;
        CustomFontRenderer.drawText(ctx, count, countX, countY, countSize, 0xFFAAAAAA, FontWeight.SEMIBOLD);

        ctx.pose().popMatrix();
    }

    private static Vec3 projectToScreen(double x, double y, double z, Camera camera, float tickDelta) {
        Vec3 camPos = camera.position();
        Vector4f pos = new Vector4f((float) (x - camPos.x), (float) (y - camPos.y), (float) (z - camPos.z), 1.0f);

        Quaternionf rotation = new Quaternionf(camera.rotation()).conjugate();
        pos.rotate(rotation);

        if (pos.z >= 0) return null;

        double fov = camera.getFov();
        float halfFovTan = (float) Math.tan(Math.toRadians(fov) / 2.0);

        float screenWidth = ScreenScaleUtil.virtualWidth();
        float screenHeight = ScreenScaleUtil.virtualHeight();

        float scale = (screenHeight / 2.0f) / halfFovTan;

        float screenX = screenWidth / 2.0f + (pos.x / -pos.z) * scale;
        float screenY = screenHeight / 2.0f - (pos.y / -pos.z) * scale;

        if (screenX < -500 || screenX > screenWidth + 500 || screenY < -500 || screenY > screenHeight + 500) return null;

        return new Vec3(screenX, screenY, 0);
    }

    private static class ItemCluster {
        public Vec3 center;
        public List<ItemStack> items = new ArrayList<>();

        public ItemCluster(Vec3 center, ItemStack initialStack) {
            this.center = center;
            this.items.add(initialStack.copy());
        }

        public void addOrMerge(ItemStack stack) {
            for (ItemStack existing : items) {
                if (ItemStack.isSameItem(existing, stack)) {
                    existing.setCount(existing.getCount() + stack.getCount());
                    return;
                }
            }
            items.add(stack.copy());
        }
    }
}
