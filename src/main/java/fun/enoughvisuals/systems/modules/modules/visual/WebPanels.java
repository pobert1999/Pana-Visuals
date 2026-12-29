package fun.enoughvisuals.systems.modules.modules.visual;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fun.enoughvisuals.systems.modules.Module;
import fun.enoughvisuals.systems.modules.api.Category;
import fun.enoughvisuals.systems.modules.api.Register;
import fun.enoughvisuals.systems.modules.settings.BindSetting;
import fun.enoughvisuals.systems.modules.settings.BooleanSetting;
import fun.enoughvisuals.systems.modules.settings.ModeSetting;
import fun.enoughvisuals.systems.modules.settings.SliderSetting;
import fun.enoughvisuals.systems.modules.settings.StringSetting;
import fun.enoughvisuals.systems.network.RemoteConfig;
import fun.enoughvisuals.systems.hud.HudNotificationCenter;
import fun.enoughvisuals.systems.webpanel.WebBrowserBridge;
import fun.enoughvisuals.systems.webpanel.MinecraftVirtualCamera;
import fun.enoughvisuals.ui.clickgui.MenuScreen;
import fun.enoughvisuals.systems.modules.modules.client.CustomTheme;
import fun.enoughvisuals.utils.font.CustomFontRenderer;
import fun.enoughvisuals.utils.font.CustomFontRenderer.FontWeight;
import fun.enoughvisuals.utils.font.SolarIcons;
import fun.enoughvisuals.utils.system.BindKeyUtil;
import fun.enoughvisuals.utils.system.MouseButtonState;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.net.URLEncoder;
import java.net.URI;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;

/**
 * Premium Apple Vision style spatial web browser module.
 * Features gently curved 3D glass panels, live Chromium rendering,
 * browser controls (Back, Forward, Refresh, Address), and fluid interaction.
 */
@Register(
        name = "WebPanels",
        id = "web_panels",
        description = "Плавающие окна браузера в мире (Apple Vision)",
        category = Category.CLIENT
)
public class WebPanels extends Module {
    private static final double AUDIO_MAX_DISTANCE = 15.0;
    private static final long AUDIO_UPDATE_INTERVAL_MS = 100L;

    private static final int MAX_PANELS = 10;
    private static final int MAX_TABS = 6;
    private static final double MIN_HW = 0.65, MAX_HW = 3.4;
    private static final double MIN_HH = 0.38, MAX_HH = 2.2;
    private static final double BAR_GAP = 0.055;
    private static final double NAV_GAP = 0.115;
    private static final int PANEL_SEGMENTS = 256;
    private static final int CHROME_WIDTH = 1024;
    private static final int CHROME_HEIGHT = 256;
    private static final long CHROME_REFRESH_MS = 140L;
    private static final AtomicLong CHROME_TEXTURE_SEQUENCE = new AtomicLong();
    // Keep the complete /v1/sync JSON body below the launcher's 2 MiB bridge limit.
    private static final int MAX_SHARED_FRAME_BYTES = 1_150_000;

    private static WebPanels instance;

    private final StringSetting defaultUrl = add(new StringSetting(
            "Стартовый сайт", "default_url", "URL открываемый при создании окна", "https://www.google.com"));
    private final BindSetting createBind = add(new BindSetting(
            "Создать окно", "create_bind", "Клавиша для создания нового окна", BindKeyUtil.NONE));
    private final SliderSetting curveSetting = add(new SliderSetting(
            "Изгиб", "curve", "Мягкий цилиндрический изгиб окна", 0.11f, 0.0f, 0.22f, 0.01f));
    private final BooleanSetting streamGui = add(new BooleanSetting(
            "Транслировать GUI", "stream_gui",
            "Показывать в виртуальной камере чат, HUD, инвентарь и другие экраны", false));
    private final BooleanSetting shareMyScreens = add(new BooleanSetting(
            "Показывать мои экраны другим", "share_my_screens",
            "Транслировать окна другим пользователям EnoughVisuals на этом сервере", true));
    private final BooleanSetting showOtherScreens = add(new BooleanSetting(
            "Показывать чужие экраны", "show_other_screens",
            "Отображать окна других пользователей EnoughVisuals", true));
    private final ModeSetting videoQuality = add(new ModeSetting(
            "Качество трансляции", "video_quality", "Разрешение кадров для других игроков",
            "Низкое", "Низкое", "Среднее", "Высокое", "Максимум"));
    private final BooleanSetting showTopPanel = add(new BooleanSetting(
            "Показывать верхнюю панель", "show_top_panel",
            "Показывать вкладки, адрес и кнопки навигации", true));
    private final List<Panel> panels = new ArrayList<>();
    private int nextId = 1;
    private Panel grabbed;
    private int grabMode; // 1 = move, 2 = resize
    private int resizeSide;
    private double grabDist;
    private double grabLocalU;
    private double grabLocalV;
    private double grabVerticalOffset;
    private int grabButton;
    private Panel rotatingPanel;
    private int rotateButton = -1;
    private boolean prevLeft;
    private boolean prevRight;
    private boolean hovering;
    private Panel contentPanel;
    private double[] contentHit;
    private Panel pressedPanel;
    private int pressedMouseX;
    private int pressedMouseY;
    private int pressedMouseButton;
    private int queuedMouseButton = -1;
    private int queuedMouseAction = -1;
    private boolean browserLeftHeld;
    private boolean browserRightHeld;
    private Panel focusedPanel;
    private final Set<Integer> capturedKeys = new HashSet<>();
    private boolean prevCreateHeld;
    private long lastFrameNanos = System.nanoTime();
    private final Map<String, Panel> remotePanels = new HashMap<>();
    private final Map<String, Long> knownRemoteFrames = new ConcurrentHashMap<>();
    private final Map<String, Long> loadingRemoteFrames = new ConcurrentHashMap<>();
    private final Map<Integer, SharedFrame> pendingSharedFrames = new ConcurrentHashMap<>();
    private volatile List<SharedPanelState> sharedPanelSnapshot = List.of();
    private final AtomicBoolean sharedCaptureInFlight = new AtomicBoolean(false);
    private final AtomicLong sharedFrameSequence = new AtomicLong();
    private GpuBuffer sharedReadbackBuffer;
    private int sharedReadbackWidth;
    private int sharedReadbackHeight;
    private volatile boolean sharedReadbackReleasePending;
    private long nextSharedCaptureMs;
    private int sharedCaptureCursor;
    private int sharedOutgoingCursor;

    public WebPanels() {
        instance = this;
    }

    public static WebPanels getInstance() {
        return instance;
    }

    public boolean needsVirtualCameraFrames() {
        if (!isEnabled()) return false;
        for (Panel panel : panels) {
            if (!panel.closing && panel.browser != null) return true;
        }
        return false;
    }

    public boolean streamVirtualCameraGui() {
        return streamGui.get();
    }

    public boolean isHovering() {
        return isEnabled() && (hovering || grabbed != null || rotatingPanel != null);
    }

    public boolean isMoving() {
        return grabbed != null && grabMode == 1;
    }

    /** Keeps exact GLFW press/release edges instead of relying only on render-frame polling. */
    public boolean handleBrowserMouseButton(int button, int action) {
        if (!isEnabled() || (button != InputConstants.MOUSE_BUTTON_LEFT
                && button != InputConstants.MOUSE_BUTTON_RIGHT)) return false;
        if (action != InputConstants.PRESS && action != InputConstants.RELEASE) return false;
        if (!hovering && pressedPanel == null) return false;
        queuedMouseButton = button == InputConstants.MOUSE_BUTTON_LEFT ? 0 : 1;
        queuedMouseAction = action;
        if (queuedMouseButton == 0) browserLeftHeld = action == InputConstants.PRESS;
        else browserRightHeld = action == InputConstants.PRESS;
        return true;
    }

    public boolean scroll(double yOffset, boolean controlDown) {
        Panel hoveredPanel = hoveredPanel();
        if (controlDown) {
            if (isMoving()) {
                grabVerticalOffset += yOffset * 0.12;
                return true;
            }
            if (hoveredPanel != null && rotatingPanel == null) {
                hoveredPanel.targetCenter = hoveredPanel.targetCenter.add(0.0, yOffset * 0.12, 0.0);
                return true;
            }
        }
        if (isMoving()) {
            grabDist = Mth.clamp(grabDist + yOffset * 0.24, 1.2, 16.0);
            return true;
        } else if (isHoveringContent()) {
            forwardScroll(Mth.clamp(yOffset, -2.0, 2.0));
            return true;
        }
        return false;
    }

    public boolean handleRotationKey(int key) {
        if (!isEnabled() || key != InputConstants.KEY_R || mc.getWindow() == null) return false;
        long window = mc.getWindow().handle();
        boolean mouseDown = MouseButtonState.isMouseButtonDown(InputConstants.MOUSE_BUTTON_LEFT)
                || MouseButtonState.isMouseButtonDown(InputConstants.MOUSE_BUTTON_RIGHT);
        return rotatingPanel != null || mouseDown && rotationCandidate() != null;
    }

    /** Consumes Minecraft look deltas while LMB/RMB + R rotates the spatial panel. */
    public boolean rotateWithMouse(double yawDelta, double pitchDelta) {
        if (!isEnabled() || mc.getWindow() == null) return false;
        long window = mc.getWindow().handle();
        boolean left = MouseButtonState.isMouseButtonDown(InputConstants.MOUSE_BUTTON_LEFT);
        boolean right = MouseButtonState.isMouseButtonDown(InputConstants.MOUSE_BUTTON_RIGHT);
        boolean rHeld = InputConstants.isKeyDown(InputConstants.KEY_R);
        if (!rHeld || (!left && !right)) {
            rotatingPanel = null;
            rotateButton = -1;
            return false;
        }
        if (!ensureRotationGesture(left, right)) return false;

        Panel panel = rotatingPanel;
        double yaw = Math.toRadians(-yawDelta * 0.15);
        panel.targetRight = rotateAroundAxis(panel.targetRight, new Vec3(0, 1, 0), yaw).normalize();
        panel.targetUp = rotateAroundAxis(panel.targetUp, new Vec3(0, 1, 0), yaw).normalize();

        double pitch = Math.toRadians(pitchDelta * 0.15);
        Vec3 pitchedUp = rotateAroundAxis(panel.targetUp, panel.targetRight, pitch).normalize();
        if (pitchedUp.y > 0.12) panel.targetUp = pitchedUp;
        panel.targetUp = panel.targetUp
                .subtract(panel.targetRight.scale(panel.targetUp.dot(panel.targetRight)))
                .normalize();
        return true;
    }

    private Panel hoveredPanel() {
        for (int i = panels.size() - 1; i >= 0; i--) {
            Panel panel = panels.get(i);
            if (panel.renderVisible && !panel.closing && panel.hoveredRegion >= 0) return panel;
        }
        return null;
    }

    private Panel rotationCandidate() {
        if (grabbed != null && !grabbed.closing) return grabbed;
        if (pressedPanel != null && !pressedPanel.closing) return pressedPanel;
        return hoveredPanel();
    }

    private boolean ensureRotationGesture(boolean left, boolean right) {
        if (rotatingPanel != null) {
            boolean held = rotateButton == InputConstants.MOUSE_BUTTON_LEFT ? left : right;
            if (held && !rotatingPanel.closing) return true;
            rotatingPanel = null;
            rotateButton = -1;
        }
        Panel candidate = rotationCandidate();
        if (candidate == null) return false;
        rotatingPanel = candidate;
        rotateButton = left ? InputConstants.MOUSE_BUTTON_LEFT : InputConstants.MOUSE_BUTTON_RIGHT;
        if (pressedPanel != null && pressedPanel.browser != null) {
            WebBrowserBridge.mouseRelease(pressedPanel.browser,
                    pressedMouseX, pressedMouseY, pressedMouseButton);
        }
        pressedPanel = null;
        grabbed = null;
        return true;
    }

    private static Vec3 rotateAroundAxis(Vec3 vector, Vec3 axis, double angle) {
        Vec3 normalizedAxis = axis.normalize();
        double cosine = Math.cos(angle);
        double sine = Math.sin(angle);
        return vector.scale(cosine)
                .add(normalizedAxis.cross(vector).scale(sine))
                .add(normalizedAxis.scale(normalizedAxis.dot(vector) * (1.0 - cosine)));
    }

    public boolean isHoveringContent() {
        return isEnabled() && contentPanel != null && contentPanel.browser != null
                && grabbed == null && rotatingPanel == null;
    }

    public void forwardScroll(double yOffset) {
        if (contentPanel != null && contentPanel.browser != null && contentHit != null) {
            int[] px = pixel(contentPanel, contentHit);
            WebBrowserBridge.mouseWheel(contentPanel.browser, px[0], px[1], yOffset * 5.5);
        }
    }

    /** Adds privacy preferences, panel transforms and at most one fresh video frame to /v1/sync. */
    public void appendSync(JsonObject root) {
        appendSync(root, true);
    }

    public void appendSync(JsonObject root, boolean attachVideoFrame) {
        JsonObject web = new JsonObject();
        boolean publish = isEnabled() && shareMyScreens.get();
        boolean receive = isEnabled() && showOtherScreens.get();
        web.addProperty("publish", publish);
        web.addProperty("receive", receive);
        web.addProperty("mode_2d", false);

        JsonObject known = new JsonObject();
        if (receive) {
            knownRemoteFrames.forEach(known::addProperty);
        }
        web.add("known", known);

        JsonArray states = new JsonArray();
        SharedFrame outgoingFrame = null;
        if (publish && attachVideoFrame && !pendingSharedFrames.isEmpty()) {
            List<Integer> queued = pendingSharedFrames.keySet().stream().sorted().toList();
            if (!queued.isEmpty()) {
                Integer selected = queued.get(Math.floorMod(sharedOutgoingCursor++, queued.size()));
                outgoingFrame = pendingSharedFrames.remove(selected);
            }
        }
        if (publish) {
            for (SharedPanelState state : sharedPanelSnapshot) {
                JsonObject panel = new JsonObject();
                panel.addProperty("id", state.id());
                panel.add("center", vectorJson(state.center()));
                panel.add("right", vectorJson(state.right()));
                panel.add("up", vectorJson(state.up()));
                panel.addProperty("half_w", state.halfW());
                panel.addProperty("half_h", state.halfH());
                panel.addProperty("curve", state.curve());
                panel.addProperty("url", state.url());
                JsonArray tabs = new JsonArray();
                for (String tab : state.tabs()) tabs.add(tab);
                panel.add("tabs", tabs);
                panel.addProperty("active_tab", state.activeTab());
                panel.addProperty("frame_revision", state.frameRevision());
                if (outgoingFrame != null && outgoingFrame.panelId() == state.id()) {
                    panel.addProperty("frame", outgoingFrame.base64());
                    panel.addProperty("frame_revision", outgoingFrame.revision());
                }
                states.add(panel);
            }
        }
        web.add("panels", states);
        root.add("web_panels", web);
    }

    /** Applies other users' same-server panel metadata and asynchronously uploads changed JPEG frames. */
    public void applySync(JsonObject root) {
        if (!isEnabled() || !showOtherScreens.get()) {
            Minecraft client = Minecraft.getInstance();
            if (client != null) client.execute(this::clearRemotePanels);
            return;
        }
        JsonElement element = root.get("web_panels");
        if (element == null || !element.isJsonArray()) return;

        List<RemotePanelUpdate> updates = new ArrayList<>();
        for (JsonElement ownerElement : element.getAsJsonArray()) {
            try {
                JsonObject owner = ownerElement.getAsJsonObject();
                String uuid = normalizeRemoteKey(owner.get("uuid").getAsString());
                String username = owner.has("username") ? owner.get("username").getAsString() : "";
                if (uuid.isBlank() || !owner.has("panels") || !owner.get("panels").isJsonArray()) continue;
                for (JsonElement panelElement : owner.getAsJsonArray("panels")) {
                    JsonObject panel = panelElement.getAsJsonObject();
                    int id = panel.get("id").getAsInt();
                    if (id <= 0) continue;
                    String key = uuid + ":" + id;
                    List<String> tabs = new ArrayList<>();
                    if (panel.has("tabs") && panel.get("tabs").isJsonArray()) {
                        for (JsonElement tab : panel.getAsJsonArray("tabs")) {
                            if (tabs.size() >= MAX_TABS) break;
                            tabs.add(tab.getAsString());
                        }
                    }
                    long revision = panel.has("frame_revision") ? panel.get("frame_revision").getAsLong() : 0L;
                    String frame = panel.has("frame") ? panel.get("frame").getAsString() : "";
                    RemotePanelUpdate update = new RemotePanelUpdate(
                            key, uuid, username, id,
                            vector(panel.getAsJsonArray("center")),
                            vector(panel.getAsJsonArray("right")),
                            vector(panel.getAsJsonArray("up")),
                            panel.get("half_w").getAsDouble(), panel.get("half_h").getAsDouble(),
                            panel.get("curve").getAsDouble(),
                            panel.has("url") ? panel.get("url").getAsString() : "",
                            List.copyOf(tabs), panel.has("active_tab") ? panel.get("active_tab").getAsInt() : 0,
                            revision);
                    updates.add(update);
                    if (!frame.isBlank() && frame.length() <= 2_000_000
                            && revision > knownRemoteFrames.getOrDefault(key, 0L)) {
                        decodeRemoteFrame(key, revision, frame);
                    }
                }
            } catch (Exception ignored) {
            }
        }
        Minecraft client = Minecraft.getInstance();
        if (client != null) client.execute(() -> applyRemoteMetadata(updates));
    }

    private void applyRemoteMetadata(List<RemotePanelUpdate> updates) {
        Set<String> seen = new HashSet<>();
        for (RemotePanelUpdate update : updates) {
            seen.add(update.key());
            Panel panel = remotePanels.computeIfAbsent(update.key(), key -> {
                Panel created = new Panel();
                created.remote = true;
                created.remoteKey = key;
                created.anim = 1.0f;
                created.center = update.center();
                created.right = update.right().normalize();
                created.up = update.up().normalize();
                created.halfW = update.halfW();
                created.halfH = update.halfH();
                return created;
            });
            panel.id = update.id();
            panel.ownerName = update.username();
            panel.targetCenter = update.center();
            panel.targetRight = update.right().normalize();
            panel.targetUp = update.up().normalize();
            panel.targetHalfW = Mth.clamp(update.halfW(), MIN_HW, MAX_HW);
            panel.targetHalfH = Mth.clamp(update.halfH(), MIN_HH, MAX_HH);
            panel.remoteCurve = Mth.clamp(update.curve(), 0.0, 0.5);
            panel.url = update.url();
            List<String> tabUrls = update.tabs().isEmpty() ? List.of(update.url()) : update.tabs();
            boolean tabsChanged = panel.tabs.size() != tabUrls.size();
            if (!tabsChanged) {
                for (int i = 0; i < tabUrls.size(); i++) {
                    if (!java.util.Objects.equals(panel.tabs.get(i).url, tabUrls.get(i))) {
                        tabsChanged = true;
                        break;
                    }
                }
            }
            if (tabsChanged) {
                panel.tabs.clear();
                for (String tabUrl : tabUrls) panel.tabs.add(new Tab(tabUrl, true));
                double width = tabWidth(panel);
                for (int i = 0; i < panel.tabs.size(); i++) {
                    panel.tabs.get(i).visualCenter = tabCenterU(panel, i);
                    panel.tabs.get(i).visualWidth = width;
                }
            }
            panel.activeTab = Mth.clamp(update.activeTab(), 0, Math.max(0, panel.tabs.size() - 1));
            panel.lastRemoteSeenMs = System.currentTimeMillis();
        }
        List<String> stale = new ArrayList<>();
        for (String key : remotePanels.keySet()) {
            if (!seen.contains(key)) stale.add(key);
        }
        for (String key : stale) removeRemotePanel(key);
    }

    private void decodeRemoteFrame(String key, long revision, String encoded) {
        Long loading = loadingRemoteFrames.putIfAbsent(key, revision);
        if (loading != null && loading >= revision) return;
        loadingRemoteFrames.put(key, revision);
        CompletableFuture.runAsync(() -> {
            NativeImage image = null;
            try {
                byte[] bytes = Base64.getDecoder().decode(encoded);
                if (bytes.length == 0 || bytes.length > MAX_SHARED_FRAME_BYTES) return;
                image = NativeImage.read(new ByteArrayInputStream(bytes));
                NativeImage ready = image;
                image = null;
                Minecraft client = Minecraft.getInstance();
                if (client != null) client.execute(() -> registerRemoteFrame(client, key, revision, ready));
                else ready.close();
            } catch (Exception ignored) {
            } finally {
                if (image != null) image.close();
                loadingRemoteFrames.remove(key, revision);
            }
        });
    }

    private void registerRemoteFrame(Minecraft client, String key, long revision, NativeImage image) {
        if (revision <= knownRemoteFrames.getOrDefault(key, 0L)) {
            image.close();
            return;
        }
        Panel panel = remotePanels.get(key);
        if (panel == null) {
            image.close();
            return;
        }
        Identifier textureId = Identifier.fromNamespaceAndPath("enough", "webpanels/remote_"
                + Integer.toUnsignedString(key.hashCode(), 36));
        if (panel.remoteTexture != null) client.getTextureManager().release(panel.remoteTexture);
        DynamicTexture texture = new DynamicTexture(() -> textureId.toString(), image);
        client.getTextureManager().register(textureId, texture);
        panel.remoteTexture = textureId;
        panel.remoteFrameRevision = revision;
        knownRemoteFrames.put(key, revision);
    }

    private void clearRemotePanels() {
        for (String key : new ArrayList<>(remotePanels.keySet())) removeRemotePanel(key);
        knownRemoteFrames.clear();
        loadingRemoteFrames.clear();
    }

    private void removeRemotePanel(String key) {
        Panel panel = remotePanels.remove(key);
        if (panel != null && panel.remoteTexture != null) {
            Minecraft.getInstance().getTextureManager().release(panel.remoteTexture);
        }
        if (panel != null && panel.chromeTexture != null) {
            Minecraft.getInstance().getTextureManager().release(panel.chromeTexture);
        }
        knownRemoteFrames.remove(key);
        loadingRemoteFrames.remove(key);
    }

    private static JsonArray vectorJson(Vec3 vector) {
        JsonArray array = new JsonArray();
        array.add(vector.x);
        array.add(vector.y);
        array.add(vector.z);
        return array;
    }

    private static Vec3 vector(JsonArray array) {
        if (array == null || array.size() != 3) return Vec3.ZERO;
        return new Vec3(array.get(0).getAsDouble(), array.get(1).getAsDouble(), array.get(2).getAsDouble());
    }

    private static String normalizeRemoteKey(String value) {
        return value == null ? "" : value.trim().toLowerCase(java.util.Locale.ROOT).replace("-", "");
    }

    public boolean isBrowserFocused() {
        return isEnabled() && focusedPanel != null
                && (focusedPanel.addressEditing || focusedPanel.browser != null);
    }

    public boolean isAddressEditing() {
        return isEnabled() && focusedPanel != null && focusedPanel.addressEditing;
    }

    public boolean forwardKeySafe(int key, int scancode, int mods, int action) {
        if (focusedPanel == null) {
            return false;
        }
        if (focusedPanel.addressEditing) {
            return forwardAddressKey(focusedPanel, key, mods, action);
        }
        if (focusedPanel.browser == null) return false;
        if (key == InputConstants.KEY_ESCAPE && action == InputConstants.PRESS) {
            exitFocus();
            return true;
        }
        if (action == InputConstants.RELEASE) {
            if (capturedKeys.remove(key)) {
                WebBrowserBridge.keyRelease(focusedPanel.browser, key, scancode, mods);
                return true;
            }
            return false;
        }
        capturedKeys.add(key);
        WebBrowserBridge.keyPress(focusedPanel.browser, key, scancode, mods);
        return true;
    }

    public void exitFocus() {
        if (focusedPanel != null && focusedPanel.browser != null) {
            for (int k : capturedKeys) {
                WebBrowserBridge.keyRelease(focusedPanel.browser, k, 0, 0);
            }
        }
        if (focusedPanel != null) {
            focusedPanel.addressEditing = false;
            focusedPanel.addressSelectAll = false;
        }
        capturedKeys.clear();
        focusedPanel = null;
    }

    public void forwardChar(int codepoint, int mods) {
        if (focusedPanel != null && focusedPanel.addressEditing) {
            if (codepoint >= 32 && codepoint != 127 && Character.isValidCodePoint(codepoint)) {
                insertAddressText(focusedPanel, new String(Character.toChars(codepoint)));
            }
        } else if (focusedPanel != null && focusedPanel.browser != null
                && codepoint <= Character.MAX_VALUE) {
            WebBrowserBridge.keyTyped(focusedPanel.browser, (char) codepoint, mods);
        }
    }

    private boolean forwardAddressKey(Panel p, int key, int mods, int action) {
        // Inline URL editing owns the keyboard completely: movement and module
        // binds cannot leak into gameplay while the field is active.
        if (action == InputConstants.RELEASE) return true;
        if (action != InputConstants.PRESS && action != InputConstants.REPEAT) return true;

        if (key == InputConstants.KEY_ESCAPE) {
            cancelAddressEdit(p);
        } else if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) {
            submitAddressEdit(p);
        } else if (key == InputConstants.KEY_A && (mods & InputConstants.MOD_CONTROL) != 0) {
            p.addressSelectAll = true;
            p.addressCursor = p.addressDraft.length();
        } else if (key == InputConstants.KEY_V && (mods & InputConstants.MOD_CONTROL) != 0) {
            String clipboard = mc.keyboardHandler.getClipboard();
            if (clipboard != null && !clipboard.isEmpty()) insertAddressText(p, clipboard);
        } else if (key == InputConstants.KEY_BACKSPACE) {
            if (p.addressSelectAll) {
                p.addressDraft = "";
                p.addressCursor = 0;
                p.addressSelectAll = false;
            } else if (p.addressCursor > 0) {
                int previous = p.addressDraft.offsetByCodePoints(p.addressCursor, -1);
                p.addressDraft = p.addressDraft.substring(0, previous)
                        + p.addressDraft.substring(p.addressCursor);
                p.addressCursor = previous;
            }
        } else if (key == InputConstants.KEY_DELETE) {
            if (p.addressSelectAll) {
                p.addressDraft = "";
                p.addressCursor = 0;
                p.addressSelectAll = false;
            } else if (p.addressCursor < p.addressDraft.length()) {
                int next = p.addressDraft.offsetByCodePoints(p.addressCursor, 1);
                p.addressDraft = p.addressDraft.substring(0, p.addressCursor)
                        + p.addressDraft.substring(next);
            }
        } else if (key == InputConstants.KEY_LEFT) {
            p.addressSelectAll = false;
            if (p.addressCursor > 0) p.addressCursor = p.addressDraft.offsetByCodePoints(p.addressCursor, -1);
        } else if (key == InputConstants.KEY_RIGHT) {
            p.addressSelectAll = false;
            if (p.addressCursor < p.addressDraft.length()) {
                p.addressCursor = p.addressDraft.offsetByCodePoints(p.addressCursor, 1);
            }
        } else if (key == InputConstants.KEY_HOME) {
            p.addressSelectAll = false;
            p.addressCursor = 0;
        } else if (key == InputConstants.KEY_END) {
            p.addressSelectAll = false;
            p.addressCursor = p.addressDraft.length();
        }
        return true;
    }

    private void insertAddressText(Panel p, String value) {
        if (p.addressSelectAll) {
            p.addressDraft = "";
            p.addressCursor = 0;
            p.addressSelectAll = false;
        }
        p.addressDraft = p.addressDraft.substring(0, p.addressCursor)
                + value + p.addressDraft.substring(p.addressCursor);
        p.addressCursor += value.length();
    }

    private int[] pixel(Panel p, double[] h) {
        int px = (int) ((h[0] / p.halfW * 0.5 + 0.5) * p.texW);
        int py = (int) ((1.0 - (h[1] / p.halfH * 0.5 + 0.5)) * p.texH);
        px = Math.max(0, Math.min(p.texW - 1, px));
        py = Math.max(0, Math.min(p.texH - 1, py));
        return new int[]{px, py};
    }

    @Override
    public void onEnable() {
        if (mc.player == null || mc.level == null) {
            setEnabled(false);
            return;
        }
        WebBrowserBridge.requestInit();
        if (panels.isEmpty()) {
            spawnPanel();
        }
    }

    @Override
    public void onDisable() {
        exitFocus();
        for (Panel p : panels) {
            disposePanel(p);
        }
        panels.clear();
        grabbed = null;
        contentPanel = null;
        pressedPanel = null;
        browserLeftHeld = false;
        browserRightHeld = false;
        clearRemotePanels();
        sharedPanelSnapshot = List.of();
        pendingSharedFrames.clear();
        sharedReadbackReleasePending = true;
        releaseSharedReadbackBufferIfIdle();
        RemoteConfig.getInstance().requestImmediateRealtimeSync();
    }

    @Override
    public void onTick() {
        if (isBrowserFocused()) releaseGameplayMovementKeys();
        if (createBind.isBound()) {
            boolean held = isHeld(createBind.get());
            if (held && !prevCreateHeld) {
                spawnPanel();
            }
            prevCreateHeld = held;
        }
    }

    public void spawnPanel() {
        int panelLimit = shareMyScreens.get() ? 2 : MAX_PANELS;
        if (mc.player == null || activeCount() >= panelLimit) {
            return;
        }
        WebBrowserBridge.requestInit();
        Vec3 eye = mc.player.getEyePosition();
        Vec3 fwd = mc.player.getViewVector(1.0F).normalize();
        Panel p = new Panel();
        p.id = nextId++;
        p.center = eye.add(fwd.scale(3.2));
        p.targetCenter = p.center;
        Vec3 worldUp = new Vec3(0, 1, 0);
        p.right = fwd.cross(worldUp).normalize();
        if (p.right.lengthSqr() < 1e-6) {
            p.right = new Vec3(1, 0, 0);
        }
        p.up = p.right.cross(fwd).normalize();
        p.targetRight = p.right;
        p.targetUp = p.up;
        p.halfW = p.targetHalfW = 1.20;
        p.halfH = p.targetHalfH = 0.675;
        Tab firstTab = new Tab(defaultUrl.get(), true);
        p.tabs.add(firstTab);
        p.activeTab = 0;
        p.url = firstTab.url;
        firstTab.visualCenter = tabCenterU(p, 0);
        firstTab.visualWidth = tabWidth(p);
        panels.add(p);
        RemoteConfig.getInstance().requestImmediateRealtimeSync();
    }

    private int activeCount() {
        int n = 0;
        for (Panel p : panels) {
            if (!p.closing) n++;
        }
        return n;
    }

    private Tab activeTab(Panel p) {
        if (p.tabs.isEmpty()) p.tabs.add(new Tab(defaultUrl.get()));
        p.activeTab = Mth.clamp(p.activeTab, 0, p.tabs.size() - 1);
        return p.tabs.get(p.activeTab);
    }

    private void persistActiveTab(Panel p) {
        Tab tab = activeTab(p);
        tab.browser = p.browser;
        tab.url = p.url;
        tab.lastCameraBootstrapMs = p.lastCameraBootstrapMs;
        tab.lastCameraFrameSequence = p.lastCameraFrameSequence;
    }

    private void activateTab(Panel p, int index) {
        if (index < 0 || index >= p.tabs.size() || index == p.activeTab) return;
        exitFocusIf(p);
        persistActiveTab(p);
        p.activeTab = index;
        Tab tab = activeTab(p);
        p.browser = tab.browser;
        p.url = tab.url;
        p.addressDraft = p.url == null ? "" : p.url;
        p.addressCursor = p.addressDraft.length();
        p.addressEditing = false;
        p.addressSelectAll = false;
        p.lastCameraBootstrapMs = tab.lastCameraBootstrapMs;
        p.lastCameraFrameSequence = tab.lastCameraFrameSequence;
    }

    private void createTab(Panel p) {
        if (p.tabs.size() >= MAX_TABS) return;
        exitFocusIf(p);
        persistActiveTab(p);
        p.tabs.add(new Tab(defaultUrl.get()));
        Tab created = p.tabs.get(p.tabs.size() - 1);
        created.visualCenter = tabAddU(p);
        created.visualWidth = 0.0;
        p.activeTab = p.tabs.size() - 1;
        Tab tab = activeTab(p);
        p.browser = null;
        p.url = tab.url;
        p.addressDraft = p.url;
        p.addressCursor = p.addressDraft.length();
        p.lastCameraBootstrapMs = 0L;
        p.lastCameraFrameSequence = 0L;
    }

    private void closeTab(Panel p, int index) {
        if (index < 0 || index >= p.tabs.size()) return;
        exitFocusIf(p);
        persistActiveTab(p);
        int previousActive = p.activeTab;
        Tab removed = p.tabs.remove(index);
        p.closingTabs.add(new ClosingTab(tabTitle(removed.url), removed.visualCenter,
                Math.max(0.0, removed.visualWidth), Math.max(0.0f, removed.reveal)));
        if (removed.browser != null) WebBrowserBridge.close(removed.browser);
        if (p.tabs.isEmpty()) p.tabs.add(new Tab(defaultUrl.get()));
        int next = index == previousActive
                ? Math.min(index, p.tabs.size() - 1)
                : previousActive - (index < previousActive ? 1 : 0);
        p.activeTab = next;
        Tab tab = activeTab(p);
        p.browser = tab.browser;
        p.url = tab.url;
        p.addressDraft = p.url == null ? "" : p.url;
        p.addressCursor = p.addressDraft.length();
        p.addressEditing = false;
        p.addressSelectAll = false;
        p.lastCameraBootstrapMs = tab.lastCameraBootstrapMs;
        p.lastCameraFrameSequence = tab.lastCameraFrameSequence;
    }

    private static String tabTitle(String url) {
        if (url == null || url.isBlank()) return "Новая вкладка";
        try {
            String host = URI.create(url).getHost();
            if (host != null && !host.isBlank()) {
                return host.startsWith("www.") ? host.substring(4) : host;
            }
        } catch (IllegalArgumentException ignored) {
        }
        return url;
    }

    private void openAddress(Panel p) {
        boolean enteringControl = focusedPanel != p || !p.addressEditing;
        if (focusedPanel != null && focusedPanel != p) exitFocus();
        focusedPanel = p;
        p.addressDraft = p.url == null ? "" : p.url;
        p.addressCursor = p.addressDraft.length();
        p.addressSelectAll = true;
        p.addressEditing = true;
        releaseGameplayMovementKeys();
        if (enteringControl) notifyControlEntered();
    }

    private void notifyControlEntered() {
        HudNotificationCenter.info("Нажмите ESC, чтобы выйти из управления браузером");
    }

    private void releaseGameplayMovementKeys() {
        if (mc.options == null) return;
        mc.options.keyUp.setDown(false);
        mc.options.keyDown.setDown(false);
        mc.options.keyLeft.setDown(false);
        mc.options.keyRight.setDown(false);
        mc.options.keyJump.setDown(false);
        mc.options.keyShift.setDown(false);
        mc.options.keySprint.setDown(false);
    }

    private void cancelAddressEdit(Panel p) {
        p.addressEditing = false;
        p.addressSelectAll = false;
        p.addressDraft = p.url == null ? "" : p.url;
        capturedKeys.clear();
        if (focusedPanel == p) focusedPanel = null;
    }

    private void submitAddressEdit(Panel p) {
        String url = normalizeAddress(p.addressDraft);
        p.addressEditing = false;
        p.addressSelectAll = false;
        capturedKeys.clear();
        if (focusedPanel == p) focusedPanel = null;
        if (url.isEmpty()) return;
        p.url = url;
        activeTab(p).url = url;
        p.addressDraft = url;
        p.addressCursor = url.length();
        if (p.browser != null) WebBrowserBridge.loadUrl(p.browser, url);
    }

    private static String normalizeAddress(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.isEmpty()) return "";
        if (value.matches("^[a-zA-Z][a-zA-Z0-9+.-]*://.*")) return value;
        if (value.contains(" ") || !value.contains(".")) {
            return "https://www.google.com/search?q="
                    + URLEncoder.encode(value, StandardCharsets.UTF_8).replace("%20", "+");
        }
        return "https://" + value;
    }

    public static void renderInWorld(LevelRenderContext context) {
        if (MinecraftVirtualCamera.isRenderingVirtualView()) return;
        if (context == null || instance == null || !instance.isEnabled()
                || instance.panels.isEmpty() && instance.remotePanels.isEmpty()) return;
        if (mc.player == null || mc.level == null) return;
        instance.renderPanels(context);
    }

    /**
     * Keeps browser state and spatial input alive, then submits browser surfaces
     * through the Minecraft 26.3 deferred world-render collector.
     */
    private void renderPanels(LevelRenderContext context) {
        Vec3 cam = mc.gameRenderer.mainCamera().position();
        Vec3 eye = mc.player.getEyePosition();
        Vec3 look = mc.player.getViewVector(1.0f).normalize();
        long now = System.nanoTime();
        float frameDt = Mth.clamp((now - lastFrameNanos) / 1_000_000_000f, 1f / 240f, 0.05f);
        lastFrameNanos = now;

        for (Panel panel : panels) animatePanel(panel, frameDt);
        for (Panel panel : remotePanels.values()) animatePanel(panel, frameDt);
        for (Panel panel : panels) updatePanelVisibility(panel, eye);
        for (Panel panel : remotePanels.values()) updatePanelVisibility(panel, eye);

        handleInput(eye, look);
        updateSharedPanelSnapshot();
        WebBrowserBridge.runMessageLoop();

        for (Panel panel : panels) {
            if (!panel.closing) {
                if (panel.renderVisible) {
                    ensureBrowser(panel);
                    syncBrowserLocation(panel);
                    pumpVirtualCamera(panel);
                }
                updateBrowserVisibility(panel, panel.renderVisible);
                updateSpatialAudio(panel, cam, frameDt);
            } else {
                updateBrowserVisibility(panel, false);
                updateSpatialAudio(panel, cam, frameDt);
            }
        }
        for (Panel panel : remotePanels.values()) {
            updateBrowserVisibility(panel, panel.renderVisible);
        }
        // Chromium owns a live RenderPearl texture. Submit the surface in the
        // same deferred geometry queue as the other 26.3 world visuals.
        submitPanelSurfaces(context, cam);
        maybeCaptureSharedFrame();
    }

    private void submitPanelSurfaces(LevelRenderContext context, Vec3 cameraPosition) {
        if (context.poseStack() == null || context.submitNodeCollector() == null) return;
        PoseStack poseStack = context.poseStack();
        SubmitNodeCollector collector = context.submitNodeCollector();

        for (Panel panel : panels) {
            if (!panel.geometryVisible || !panel.renderVisible || panel.closing || panel.anim <= 0.01f) continue;
            Identifier texture = panelTexture(panel);
            if (texture != null && (panel.browser == null || WebBrowserBridge.isTextureReady(panel.browser))) {
                List<PanelVertex> vertices = buildPanelSurface(panel, cameraPosition);
                if (!vertices.isEmpty()) collector.submitCustomGeometry(poseStack,
                        RenderTypes.entityTranslucent(texture), (pose, buffer) -> emitPanelSurface(pose, buffer, vertices));
            }
            submitPanelChrome(collector, poseStack, panel, cameraPosition);
        }

        if (showOtherScreens.get()) {
            for (Panel panel : remotePanels.values()) {
                if (!panel.geometryVisible || !panel.renderVisible || panel.closing || panel.anim <= 0.01f) continue;
                if (panel.remoteTexture != null) {
                    List<PanelVertex> vertices = buildPanelSurface(panel, cameraPosition);
                    if (!vertices.isEmpty()) collector.submitCustomGeometry(poseStack,
                            RenderTypes.entityTranslucent(panel.remoteTexture),
                            (pose, buffer) -> emitPanelSurface(pose, buffer, vertices));
                }
                submitPanelChrome(collector, poseStack, panel, cameraPosition);
            }
        }
    }

    private void submitPanelChrome(SubmitNodeCollector collector, PoseStack poseStack,
                                   Panel panel, Vec3 cameraPosition) {
        if (!showTopPanel.get()) return;
        refreshChromeTexture(panel);
        if (panel.chromeTexture == null) return;
        List<PanelVertex> top = buildChromeTopSurface(panel, cameraPosition);
        if (!top.isEmpty()) collector.submitCustomGeometry(poseStack,
                RenderTypes.entityTranslucent(panel.chromeTexture),
                (pose, buffer) -> emitPanelSurface(pose, buffer, top));
        if (panel.barReveal > 0.02f) {
            List<PanelVertex> bottom = buildChromeBottomSurface(panel, cameraPosition);
            if (!bottom.isEmpty()) collector.submitCustomGeometry(poseStack,
                    RenderTypes.entityTranslucent(panel.chromeTexture),
                    (pose, buffer) -> emitPanelSurface(pose, buffer, bottom));
        }
    }

    private List<PanelVertex> buildChromeTopSurface(Panel panel, Vec3 cameraPosition) {
        float alpha = Mth.clamp(panel.anim, 0.0f, 1.0f);
        double scale = 0.88 + 0.12 * ease(panel.anim);
        double control = controlScale(panel) * scale;
        double halfWidth = panel.halfW * scale;
        double halfHeight = panel.halfH * scale;
        double navHalfW = Math.min(halfWidth * 0.62, 0.86 * control);
        double navHalfH = 0.053 * control;
        double navY = halfHeight + NAV_GAP * control;
        double tabsY = navY + 0.092 * control;
        double tabsHalfH = 0.043 * control;
        return buildPanelRegion(panel, cameraPosition,
                -navHalfW, navHalfW, navY - navHalfH, tabsY + tabsHalfH,
                0.020, 0.0f, 0.0f, 1.0f, 0.75f, alpha);
    }

    private List<PanelVertex> buildChromeBottomSurface(Panel panel, Vec3 cameraPosition) {
        float alpha = Mth.clamp(panel.anim * panel.barReveal, 0.0f, 1.0f);
        double scale = 0.88 + 0.12 * ease(panel.anim);
        double control = controlScale(panel) * scale;
        double centerU = 0.165 * control * panel.barReveal;
        double halfWidth = 0.19 * control;
        double centerV = -panel.halfH * scale - BAR_GAP * control;
        double halfHeight = 0.045 * control;
        return buildPanelRegion(panel, cameraPosition,
                centerU - halfWidth, centerU + halfWidth, centerV - halfHeight, centerV + halfHeight,
                0.020, 0.0f, 0.75f, 1.0f, 1.0f, alpha);
    }

    private List<PanelVertex> buildPanelRegion(Panel panel, Vec3 cameraPosition,
                                                double minU, double maxU, double minV, double maxV,
                                                double depth, float minTexU, float minTexV,
                                                float maxTexU, float maxTexV, float alpha) {
        List<PanelVertex> vertices = new ArrayList<>();
        Vec3 center = panel.center.subtract(cameraPosition);
        Vec3 normal = panel.right.cross(panel.up).normalize();
        int segments = Math.min(PANEL_SEGMENTS, 128);
        double angle = curveAngle(panel);
        for (int i = 0; i < segments; i++) {
            double u0 = minU + (maxU - minU) * i / segments;
            double u1 = minU + (maxU - minU) * (i + 1) / segments;
            float tu0 = minTexU + (maxTexU - minTexU) * i / segments;
            float tu1 = minTexU + (maxTexU - minTexU) * (i + 1) / segments;
            double[] p0 = panelPoint(center, panel, normal, u0, minV, depth, angle);
            double[] p1 = panelPoint(center, panel, normal, u1, minV, depth, angle);
            double[] p2 = panelPoint(center, panel, normal, u1, maxV, depth, angle);
            double[] p3 = panelPoint(center, panel, normal, u0, maxV, depth, angle);
            vertices.add(new PanelVertex((float)p0[0], (float)p0[1], (float)p0[2], tu0, maxTexV, alpha,
                    (float)normal.x, (float)normal.y, (float)normal.z));
            vertices.add(new PanelVertex((float)p1[0], (float)p1[1], (float)p1[2], tu1, maxTexV, alpha,
                    (float)normal.x, (float)normal.y, (float)normal.z));
            vertices.add(new PanelVertex((float)p2[0], (float)p2[1], (float)p2[2], tu1, minTexV, alpha,
                    (float)normal.x, (float)normal.y, (float)normal.z));
            vertices.add(new PanelVertex((float)p3[0], (float)p3[1], (float)p3[2], tu0, minTexV, alpha,
                    (float)normal.x, (float)normal.y, (float)normal.z));
        }
        return vertices;
    }

    private void refreshChromeTexture(Panel panel) {
        long now = System.currentTimeMillis();
        if (panel.chromeTexture != null && now - panel.chromeLastUpdateMs < CHROME_REFRESH_MS) return;
        try {
            BufferedImage image = renderChromeAtlas(panel);
            ByteArrayOutputStream png = new ByteArrayOutputStream(24 * 1024);
            ImageIO.write(image, "png", png);
            NativeImage nativeImage = NativeImage.read(new ByteArrayInputStream(png.toByteArray()));
            if (panel.chromeTexture == null) {
                panel.chromeTexture = Identifier.fromNamespaceAndPath("enough",
                        "webpanels/chrome_" + CHROME_TEXTURE_SEQUENCE.incrementAndGet());
            } else {
                Minecraft.getInstance().getTextureManager().release(panel.chromeTexture);
            }
            Identifier textureId = panel.chromeTexture;
            Minecraft.getInstance().getTextureManager().register(textureId,
                    new DynamicTexture(() -> textureId.toString(), nativeImage));
            panel.chromeLastUpdateMs = now;
        } catch (Throwable error) {
            org.slf4j.LoggerFactory.getLogger("EnoughVisuals/WebPanels")
                    .warn("Could not update WebPanels chrome texture", error);
            panel.chromeLastUpdateMs = now + 1_000L;
        }
    }

    private BufferedImage renderChromeAtlas(Panel panel) {
        BufferedImage image = new BufferedImage(CHROME_WIDTH, CHROME_HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            float alpha = Mth.clamp(ease(panel.anim), 0.0f, 1.0f);
            int hovered = panel.hoveredRegion;
            g.setColor(new Color(17, 21, 29, Math.round(224 * alpha)));
            g.fill(new RoundRectangle2D.Float(7, 5, CHROME_WIDTH - 14, 86, 34, 34));
            g.setColor(new Color(255, 255, 255, Math.round(32 * alpha)));
            g.setStroke(new BasicStroke(2.0f));
            g.draw(new RoundRectangle2D.Float(8, 6, CHROME_WIDTH - 16, 84, 32, 32));

            double control = controlScale(panel) * (0.88 + 0.12 * alpha);
            double hw = panel.halfW * (0.88 + 0.12 * alpha);
            double navHalfW = Math.min(hw * 0.62, 0.86 * control);
            double backU = -navHalfW + 0.075 * control;
            double forwardU = backU + 0.105 * control;
            double reloadU = forwardU + 0.105 * control;
            double pillLeftU = reloadU + 0.060 * control;
            double pillRightU = navHalfW - 0.028 * control;
            int backX = chromeX(backU, navHalfW);
            int forwardX = chromeX(forwardU, navHalfW);
            int reloadX = chromeX(reloadU, navHalfW);
            int pillLeft = chromeX(pillLeftU, navHalfW);
            int pillRight = chromeX(pillRightU, navHalfW);
            int centerY = 48;

            drawChromeButton(g, backX, centerY, hovered == 6, alpha);
            drawChromeButton(g, forwardX, centerY, hovered == 7, alpha);
            drawChromeButton(g, reloadX, centerY, hovered == 8, alpha);
            drawChromeArrow(g, backX, centerY, false, 0.72f * alpha);
            drawChromeArrow(g, forwardX, centerY, true, 0.72f * alpha);
            drawChromeRefresh(g, reloadX, centerY, 0.78f * alpha);

            int pillWidth = Math.max(100, pillRight - pillLeft);
            g.setColor(new Color(3, 5, 9, Math.round(132 * alpha)));
            g.fill(new RoundRectangle2D.Float(pillLeft, 18, pillWidth, 59, 24, 24));
            g.setColor(new Color(255, 255, 255, Math.round((hovered == 5 || panel.addressEditing ? 84 : 30) * alpha)));
            g.draw(new RoundRectangle2D.Float(pillLeft, 18, pillWidth, 59, 24, 24));
            drawChromeGlobe(g, pillLeft + 27, centerY, 0.68f * alpha);

            String address = panel.addressEditing ? panel.addressDraft : panel.url;
            if (address == null || address.isBlank()) address = "Открываем страницу…";
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 25));
            g.setColor(new Color(238, 241, 247, Math.round(230 * alpha)));
            FontMetrics fm = g.getFontMetrics();
            int addressX = pillLeft + 54;
            int maxAddressWidth = Math.max(12, pillRight - addressX - 18);
            while (!address.isEmpty() && fm.stringWidth(address) > maxAddressWidth) {
                address = address.substring(1);
            }
            g.drawString(address, addressX, centerY + 9);
            if (panel.addressEditing && (System.currentTimeMillis() / 450L) % 2L == 0L) {
                int caretX = Math.min(pillRight - 12, addressX + fm.stringWidth(address));
                g.setColor(new Color(255, 255, 255, Math.round(235 * alpha)));
                g.setStroke(new BasicStroke(2.5f));
                g.drawLine(caretX, 26, caretX, 69);
            }

            g.setColor(new Color(12, 16, 23, Math.round(186 * alpha)));
            g.fill(new RoundRectangle2D.Float(7, 98, CHROME_WIDTH - 14, 84, 30, 30));
            g.setColor(new Color(255, 255, 255, Math.round(24 * alpha)));
            g.draw(new RoundRectangle2D.Float(8, 99, CHROME_WIDTH - 16, 82, 28, 28));

            double tabsHalfWidth = navHalfW;
            int addX = chromeX(navHalfW - 0.050 * control, tabsHalfWidth);
            for (int i = 0; i < panel.tabs.size(); i++) {
                Tab tab = panel.tabs.get(i);
                float reveal = ease(tab.reveal);
                double centerU = Double.isFinite(tab.visualCenter) ? tab.visualCenter : tabCenterU(panel, i);
                double width = tab.visualWidth > 0.015 * control ? tab.visualWidth : tabWidth(panel, i);
                int cx = chromeX(centerU, tabsHalfWidth);
                int halfPixels = Math.max(26, Math.round((float)(width / (2.0 * tabsHalfWidth) * CHROME_WIDTH)));
                int left = Mth.clamp(cx - halfPixels, 14, CHROME_WIDTH - 14);
                int right = Mth.clamp(cx + halfPixels, 14, CHROME_WIDTH - 14);
                if (right <= left) continue;
                boolean active = i == panel.activeTab;
                boolean hover = hovered == 20 + i || hovered == 30 + i;
                if (active || hover) {
                    g.setColor(new Color(255, 255, 255, Math.round((active ? 28 : 18) * alpha * reveal)));
                    g.fill(new RoundRectangle2D.Float(left, 108, right - left, 62, 20, 20));
                }
                g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 22));
                g.setColor(new Color(232, 236, 244,
                        Math.round((active ? 236 : hover ? 205 : 145) * alpha * reveal)));
                FontMetrics tfm = g.getFontMetrics();
                String title = tabTitle(tab.url);
                while (title.length() > 1 && tfm.stringWidth(title) > Math.max(22, right - left - 56)) {
                    title = title.substring(0, title.length() - 1);
                }
                g.drawString(title, left + 18, 147);
                g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 25));
                g.setColor(new Color(238, 240, 246, Math.round((hover ? 248 : active ? 186 : 118) * alpha * reveal)));
                g.drawString("×", Math.max(left + 8, right - 29), 148);
                if (active) {
                    g.setColor(new Color(223, 229, 241, Math.round(206 * alpha * reveal)));
                    g.fillRoundRect(left + 18, 166, Math.max(12, right - left - 50), 3, 3, 3);
                }
            }
            if (panel.tabs.size() < MAX_TABS) {
                g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 30));
                g.setColor(new Color(232, 235, 243, Math.round((hovered == 40 ? 255 : 180) * alpha)));
                g.drawString("+", addX - 8, 151);
            }
            if (panel.remote && !panel.ownerName.isBlank()) {
                g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 15));
                g.setColor(new Color(220, 226, 238, Math.round(150 * alpha)));
                g.drawString(panel.ownerName, 18, 204);
            }
            g.setColor(new Color(17, 21, 29, Math.round(218 * alpha)));
            g.fill(new RoundRectangle2D.Float(352, 201, 320, 48, 24, 24));
            g.setColor(new Color(255, 255, 255, Math.round(40 * alpha)));
            g.draw(new RoundRectangle2D.Float(353, 202, 318, 46, 23, 23));
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 22));
            g.setColor(new Color(246, 248, 252, Math.round((220 * panel.barReveal) * alpha)));
            g.drawString("×   Закрыть окно", 438, 232);
        } finally {
            g.dispose();
        }
        return image;
    }

    private static int chromeX(double u, double halfWidth) {
        if (halfWidth <= 0.0001) return CHROME_WIDTH / 2;
        return Mth.clamp((int)Math.round((u + halfWidth) / (2.0 * halfWidth) * CHROME_WIDTH),
                0, CHROME_WIDTH);
    }

    private static void drawChromeButton(Graphics2D g, int x, int y, boolean hovered, float alpha) {
        if (hovered) {
            g.setColor(new Color(255, 255, 255, Math.round(38 * alpha)));
            g.fillOval(x - 24, y - 24, 48, 48);
        }
    }

    private static void drawChromeArrow(Graphics2D g, int x, int y, boolean right, float alpha) {
        g.setColor(new Color(226, 232, 242, Math.round(255 * alpha)));
        g.setStroke(new BasicStroke(4.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        int d = right ? 1 : -1;
        g.drawLine(x - d * 7, y, x + d * 7, y);
        g.drawLine(x + d * 7, y, x + d, y - 7);
        g.drawLine(x + d * 7, y, x + d, y + 7);
    }

    private static void drawChromeRefresh(Graphics2D g, int x, int y, float alpha) {
        g.setColor(new Color(226, 232, 242, Math.round(255 * alpha)));
        g.setStroke(new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawArc(x - 10, y - 10, 20, 20, 38, 282);
        g.drawLine(x + 8, y - 9, x + 10, y - 1);
        g.drawLine(x + 8, y - 9, x + 1, y - 7);
    }

    private static void drawChromeGlobe(Graphics2D g, int x, int y, float alpha) {
        g.setColor(new Color(220, 229, 241, Math.round(255 * alpha)));
        g.setStroke(new BasicStroke(2.6f));
        g.drawOval(x - 10, y - 10, 20, 20);
        g.drawOval(x - 4, y - 10, 8, 20);
        g.drawLine(x - 9, y, x + 9, y);
    }

    private Identifier panelTexture(Panel panel) {
        if (panel.remoteTexture != null) return panel.remoteTexture;
        return panel.browser == null ? null : WebBrowserBridge.textureIdentifier(panel.browser);
    }

    private List<PanelVertex> buildPanelSurface(Panel panel, Vec3 cameraPosition) {
        List<PanelVertex> vertices = new ArrayList<>();
        Vec3 center = panel.center.subtract(cameraPosition);
        Vec3 normal = panel.right.cross(panel.up).normalize();
        float alpha = Mth.clamp(panel.anim, 0.0f, 1.0f);
        double scale = 0.88 + 0.12 * alpha;
        double halfWidth = panel.halfW * scale;
        double halfHeight = panel.halfH * scale;
        double depth = 0.005;
        double angle = curveAngle(panel);
        int segments = Math.min(PANEL_SEGMENTS, 128);

        for (int i = 0; i < segments; i++) {
            double u0 = -halfWidth + 2.0 * halfWidth * i / segments;
            double u1 = -halfWidth + 2.0 * halfWidth * (i + 1) / segments;
            double[] p0 = panelPoint(center, panel, normal, u0, -halfHeight, depth, angle);
            double[] p1 = panelPoint(center, panel, normal, u1, -halfHeight, depth, angle);
            double[] p2 = panelPoint(center, panel, normal, u1, halfHeight, depth, angle);
            double[] p3 = panelPoint(center, panel, normal, u0, halfHeight, depth, angle);

            // Counter-clockwise from the visible front face (right x up = normal).
            vertices.add(new PanelVertex((float) p0[0], (float) p0[1], (float) p0[2], (float) i / segments, 1.0f, alpha,
                    (float) normal.x, (float) normal.y, (float) normal.z));
            vertices.add(new PanelVertex((float) p1[0], (float) p1[1], (float) p1[2], (float) (i + 1) / segments, 1.0f, alpha,
                    (float) normal.x, (float) normal.y, (float) normal.z));
            vertices.add(new PanelVertex((float) p2[0], (float) p2[1], (float) p2[2], (float) (i + 1) / segments, 0.0f, alpha,
                    (float) normal.x, (float) normal.y, (float) normal.z));
            vertices.add(new PanelVertex((float) p3[0], (float) p3[1], (float) p3[2], (float) i / segments, 0.0f, alpha,
                    (float) normal.x, (float) normal.y, (float) normal.z));
        }
        return vertices;
    }

    private static double[] panelPoint(Vec3 center, Panel panel, Vec3 normal,
                                       double u, double v, double depth, double angle) {
        double mappedU = u;
        double mappedDepth = depth;
        if (angle >= 1.0e-5 && panel.halfW >= 1.0e-5) {
            double radius = panel.halfW / angle;
            double theta = u / radius;
            mappedU = radius * Math.sin(theta);
            mappedDepth += radius * (1.0 - Math.cos(theta));
        }
        double x = center.x + panel.right.x * mappedU + panel.up.x * v + normal.x * mappedDepth;
        double y = center.y + panel.right.y * mappedU + panel.up.y * v + normal.y * mappedDepth;
        double z = center.z + panel.right.z * mappedU + panel.up.z * v + normal.z * mappedDepth;
        return new double[]{x, y, z};
    }

    private static void emitPanelSurface(PoseStack.Pose pose, VertexConsumer buffer,
                                         List<PanelVertex> vertices) {
        for (PanelVertex vertex : vertices) {
            int alpha = Math.round(255.0f * vertex.alpha());
            buffer.addVertex(pose.pose(), vertex.x(), vertex.y(), vertex.z())
                    .setUv(vertex.u(), vertex.v())
                    .setColor(255, 255, 255, alpha)
                    .setUv1(0, 0)
                    .setUv2(0xF000, 0xF000)
                    .setNormal(vertex.normalX(), vertex.normalY(), vertex.normalZ());
        }
    }

    private record PanelVertex(float x, float y, float z, float u, float v, float alpha,
                               float normalX, float normalY, float normalZ) {
    }

    private void updatePanelVisibility(Panel panel, Vec3 eye) {
        if (panel.closing || panel.anim <= 0.005f) {
            panel.geometryVisible = false;
            panel.renderVisible = false;
            return;
        }
        double radius = Math.sqrt(panel.halfW * panel.halfW + panel.halfH * panel.halfH) + 0.28;
        if (eye.distanceToSqr(panel.center) > (24.0 + radius) * (24.0 + radius)) {
            panel.geometryVisible = false;
            panel.renderVisible = false;
            return;
        }
        panel.geometryVisible = true;
        if (panel == grabbed || panel == rotatingPanel || panel == pressedPanel) {
            panel.renderVisible = true;
            return;
        }
        if (!isFrontFacing(panel, eye)) {
            panel.renderVisible = false;
            return;
        }
        long now = System.currentTimeMillis();
        if (now >= panel.nextOcclusionCheckMs) {
            panel.notOccluded = panelHasLineOfSight(panel, eye);
            panel.nextOcclusionCheckMs = now + 120L;
        }
        panel.renderVisible = panel.notOccluded;
    }

    private boolean panelHasLineOfSight(Panel panel, Vec3 eye) {
        double u = panel.halfW * 0.78;
        double v = panel.halfH * 0.78;
        return clearLineOfSight(eye, panel.center)
                || clearLineOfSight(eye, panel.center.add(panel.right.scale(u)).add(panel.up.scale(v)))
                || clearLineOfSight(eye, panel.center.subtract(panel.right.scale(u)).add(panel.up.scale(v)))
                || clearLineOfSight(eye, panel.center.add(panel.right.scale(u)).subtract(panel.up.scale(v)))
                || clearLineOfSight(eye, panel.center.subtract(panel.right.scale(u)).subtract(panel.up.scale(v)));
    }

    private boolean clearLineOfSight(Vec3 eye, Vec3 target) {
        HitResult hit = mc.level.clip(new ClipContext(
                eye, target, ClipContext.Block.VISUAL,
                ClipContext.Fluid.NONE, mc.player));
        return hit.getType() == HitResult.Type.MISS
                || eye.distanceToSqr(hit.getLocation()) + 0.04 >= eye.distanceToSqr(target);
    }

    private void updateBrowserVisibility(Panel panel, boolean panelVisible) {
        Tab active = activeTab(panel);
        for (Tab tab : panel.tabs) {
            boolean visible = panelVisible && tab == active && !panel.closing;
            if (tab.browser != null && tab.browserVisible != visible) {
                WebBrowserBridge.setVisible(tab.browser, visible);
                tab.browserVisible = visible;
            }
        }
    }

    /** Smooth distance attenuation for each Chromium tab in a spatial panel. */
    private void updateSpatialAudio(Panel panel, Vec3 listener, float frameDt) {
        Vec3 offset = listener.subtract(panel.center);
        double localU = Mth.clamp(offset.dot(panel.right), -panel.halfW, panel.halfW);
        double localV = Mth.clamp(offset.dot(panel.up), -panel.halfH, panel.halfH);
        Vec3 closest = panel.center.add(panel.right.scale(localU)).add(panel.up.scale(localV));
        double distance = listener.distanceTo(closest);
        double remaining = Mth.clamp(1.0 - distance / AUDIO_MAX_DISTANCE, 0.0, 1.0);
        double targetGain = remaining * remaining * (3.0 - 2.0 * remaining);
        double smoothing = 1.0 - Math.exp(-10.0 * frameDt);
        panel.audioGain += (targetGain - panel.audioGain) * smoothing;
        if (panel.audioGain < 0.001) panel.audioGain = 0.0;

        long now = System.currentTimeMillis();
        if (now - panel.lastAudioUpdateMs < AUDIO_UPDATE_INTERVAL_MS) return;
        panel.lastAudioUpdateMs = now;
        for (Tab tab : panel.tabs) {
            if (tab.browser != null) {
                WebBrowserBridge.setSpatialVolume(tab.browser, panel.audioGain);
            }
        }
    }

    private int panelTextureId(Panel panel) {
        return panel.browser == null ? 0 : WebBrowserBridge.textureId(panel.browser);
    }

    private void updateSharedPanelSnapshot() {
        if (!isEnabled() || !shareMyScreens.get()) {
            sharedPanelSnapshot = List.of();
            pendingSharedFrames.clear();
            return;
        }
        List<SharedPanelState> snapshot = new ArrayList<>();
        double curve = curveSetting.get();
        for (Panel panel : panels) {
            if (panel.closing) continue;
            List<String> tabs = new ArrayList<>();
            for (Tab tab : panel.tabs) tabs.add(tab.url == null ? "" : tab.url);
            snapshot.add(new SharedPanelState(panel.id, panel.center, panel.right, panel.up,
                    panel.halfW, panel.halfH, curve, panel.url == null ? "" : panel.url,
                    List.copyOf(tabs), panel.activeTab, panel.lastSharedFrameRevision));
        }
        sharedPanelSnapshot = List.copyOf(snapshot);
    }

    private void maybeCaptureSharedFrame() {
        if (sharedReadbackReleasePending && !sharedCaptureInFlight.get()) {
            releaseSharedReadbackBufferIfIdle();
        }
        if (!isEnabled() || !shareMyScreens.get() || panels.isEmpty()
                || !sharedCaptureInFlight.compareAndSet(false, true)) return;

        long now = System.currentTimeMillis();
        if (now < nextSharedCaptureMs) {
            sharedCaptureInFlight.set(false);
            return;
        }
        List<Panel> candidates = panels.stream()
                .filter(panel -> panel.renderVisible && !panel.closing && panel.browser != null
                        && WebBrowserBridge.isTextureReady(panel.browser))
                .toList();
        if (candidates.isEmpty()) {
            sharedCaptureInFlight.set(false);
            return;
        }

        Panel panel = candidates.get(Math.floorMod(sharedCaptureCursor++, candidates.size()));
        GpuTexture sourceTexture = WebBrowserBridge.gpuTexture(panel.browser);
        if (sourceTexture == null || panel.texW <= 0 || panel.texH <= 0) {
            finishSharedCapture();
            return;
        }

        VideoProfile profile = videoProfile();
        nextSharedCaptureMs = now + profile.intervalMs();
        int sourceWidth = panel.texW;
        int sourceHeight = panel.texH;
        try {
            ensureSharedReadbackBuffer(sourceWidth, sourceHeight);
            GpuBuffer destination = sharedReadbackBuffer;
            CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
            encoder.copyTextureToBuffer(
                    sourceTexture,
                    destination,
                    0L,
                    () -> onSharedReadbackComplete(destination, panel,
                            sourceWidth, sourceHeight, profile),
                    0,
                    0,
                    0,
                    sourceWidth,
                    sourceHeight
            );
            encoder.submit();
        } catch (Throwable ignored) {
            finishSharedCapture();
        }
    }

    /** Allocate a staging buffer for a tightly-packed RGBA8 browser surface. */
    private void ensureSharedReadbackBuffer(int width, int height) {
        if (sharedReadbackBuffer != null && sharedReadbackWidth == width
                && sharedReadbackHeight == height && !sharedReadbackBuffer.isClosed()) {
            return;
        }
        if (sharedReadbackBuffer != null && !sharedReadbackBuffer.isClosed()) {
            sharedReadbackBuffer.close();
        }
        long byteSize = Math.multiplyExact(Math.multiplyExact((long) width, height), 4L);
        sharedReadbackBuffer = RenderSystem.getDevice().createBuffer(
                () -> "Enough Visuals WebPanels shared-frame readback",
                GpuBuffer.USAGE_MAP_READ | GpuBuffer.USAGE_COPY_DST,
                byteSize
        );
        sharedReadbackWidth = width;
        sharedReadbackHeight = height;
        sharedReadbackReleasePending = false;
    }

    /**
     * GPU copy completion callback. Copy the mapped bytes before releasing the
     * staging map, then downsample/encode away from the render thread.
     */
    private void onSharedReadbackComplete(GpuBuffer buffer, Panel panel,
                                          int sourceWidth, int sourceHeight, VideoProfile profile) {
        try {
            int required = Math.multiplyExact(Math.multiplyExact(sourceWidth, sourceHeight), 4);
            byte[] rgba = new byte[required];
            try (GpuBufferSlice.MappedView mapped = buffer.map(true, false)) {
                ByteBuffer pixels = mapped.data();
                if (pixels.remaining() < required) {
                    throw new IllegalStateException("MCEF readback returned a truncated GPU buffer");
                }
                for (int i = 0; i < required; i++) {
                    rgba[i] = pixels.get(i);
                }
            }

            CompletableFuture.runAsync(() -> {
                try {
                    BufferedImage image = downsampleBrowserFrame(ByteBuffer.wrap(rgba),
                            sourceWidth, sourceHeight, profile.width(), profile.height());
                    long revision = sharedFrameSequence.incrementAndGet();
                    encodeSharedFrame(panel, image, profile.jpegQuality(), revision);
                } catch (Throwable ignored) {
                    finishSharedCapture();
                }
            });
        } catch (Throwable ignored) {
            finishSharedCapture();
        }
    }

    private void finishSharedCapture() {
        sharedCaptureInFlight.set(false);
        if (sharedReadbackReleasePending) {
            Minecraft client = Minecraft.getInstance();
            if (client != null) client.execute(this::releaseSharedReadbackBufferIfIdle);
        }
    }

    /** Texture buffers are closed on the Minecraft client/render thread only. */
    private void releaseSharedReadbackBufferIfIdle() {
        if (sharedCaptureInFlight.get()) return;
        if (sharedReadbackBuffer != null && !sharedReadbackBuffer.isClosed()) {
            sharedReadbackBuffer.close();
        }
        sharedReadbackBuffer = null;
        sharedReadbackWidth = 0;
        sharedReadbackHeight = 0;
        sharedReadbackReleasePending = false;
    }

    private void encodeSharedFrame(Panel panel, BufferedImage image, float quality, long revision) {
        try {
            if (Math.abs(panel.sharedJpegProfileQuality - quality) > 0.001f) {
                panel.sharedJpegProfileQuality = quality;
                panel.sharedJpegQuality = quality;
            }
            float adaptiveQuality = panel.sharedJpegQuality > 0.0f
                    ? Math.min(quality, panel.sharedJpegQuality) : quality;
            byte[] bytes = encodeJpeg(image, adaptiveQuality);
            // Usually one encode is enough. Detailed video gets at most two
            // corrective encodes, then reuses the learned quality next frame.
            for (int attempt = 0; attempt < 2 && bytes.length > MAX_SHARED_FRAME_BYTES; attempt++) {
                float ratio = MAX_SHARED_FRAME_BYTES / (float) bytes.length;
                adaptiveQuality *= Mth.clamp(ratio * 0.96f, 0.45f, 0.92f);
                adaptiveQuality = Math.max(0.22f, adaptiveQuality);
                bytes = encodeJpeg(image, adaptiveQuality);
            }
            if (bytes == null || bytes.length == 0 || bytes.length > MAX_SHARED_FRAME_BYTES) return;
            panel.sharedJpegQuality = Math.min(quality, adaptiveQuality + 0.012f);
            String encoded = Base64.getEncoder().encodeToString(bytes);
            panel.lastSharedFrameRevision = revision;
            pendingSharedFrames.put(panel.id, new SharedFrame(panel.id, revision, encoded));
            RemoteConfig.getInstance().requestImmediateSync();
        } catch (Exception ignored) {
        } finally {
            finishSharedCapture();
        }
    }

    private static byte[] encodeJpeg(BufferedImage image, float quality) throws Exception {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream();
             ImageOutputStream imageOutput = ImageIO.createImageOutputStream(output)) {
            ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
            try {
                writer.setOutput(imageOutput);
                ImageWriteParam params = writer.getDefaultWriteParam();
                if (params.canWriteCompressed()) {
                    params.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                    params.setCompressionQuality(Mth.clamp(quality, 0.0f, 1.0f));
                }
                writer.write(null, new IIOImage(image, null, null), params);
            } finally {
                writer.dispose();
            }
            return output.toByteArray();
        }
    }

    private static BufferedImage downsampleBrowserFrame(ByteBuffer rgba, int sourceW, int sourceH,
                                                         int targetW, int targetH) {
        BufferedImage image = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_RGB);
        int[] pixels = ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
        for (int y = 0; y < targetH; y++) {
            int sourceY = sourceH - 1 - y * sourceH / targetH;
            for (int x = 0; x < targetW; x++) {
                int sourceX = x * sourceW / targetW;
                int offset = (sourceY * sourceW + sourceX) * 4;
                int red = rgba.get(offset) & 0xFF;
                int green = rgba.get(offset + 1) & 0xFF;
                int blue = rgba.get(offset + 2) & 0xFF;
                pixels[y * targetW + x] = red << 16 | green << 8 | blue;
            }
        }
        return image;
    }

    private VideoProfile videoProfile() {
        if (videoQuality.is("Максимум")) return new VideoProfile(1920, 1080, 0.96f, 420L);
        if (videoQuality.is("Высокое")) return new VideoProfile(1280, 720, 0.88f, 330L);
        if (videoQuality.is("Среднее")) return new VideoProfile(854, 480, 0.74f, 250L);
        return new VideoProfile(480, 270, 0.48f, 180L);
    }

    private void animatePanel(Panel p, float dt) {
        float targetAnim = p.closing ? 0f : 1f;
        p.animVelocity += (targetAnim - p.anim) * 150f * dt;
        p.animVelocity *= (float) Math.exp(-17f * dt);
        p.anim = Mth.clamp(p.anim + p.animVelocity * dt, 0f, 1.035f);

        double moveStiffness = grabbed == p && grabMode == 1 ? 125.0 : 92.0;
        double moveDamping = grabbed == p && grabMode == 1 ? 17.5 : 16.0;
        p.moveVelocity = p.moveVelocity.add(p.targetCenter.subtract(p.center).scale(moveStiffness * dt));
        p.moveVelocity = p.moveVelocity.scale(Math.exp(-moveDamping * dt));
        p.center = p.center.add(p.moveVelocity.scale(dt));

        double sizeStiffness = grabbed == p && grabMode == 2 ? 145.0 : 105.0;
        double sizeDamping = grabbed == p && grabMode == 2 ? 18.5 : 17.0;
        p.widthVelocity += (p.targetHalfW - p.halfW) * sizeStiffness * dt;
        p.heightVelocity += (p.targetHalfH - p.halfH) * sizeStiffness * dt;
        double sizeDrag = Math.exp(-sizeDamping * dt);
        p.widthVelocity *= sizeDrag;
        p.heightVelocity *= sizeDrag;
        p.halfW += p.widthVelocity * dt;
        p.halfH += p.heightVelocity * dt;

        double orientationBlend = 1.0 - Math.exp(-((grabbed == p || rotatingPanel == p) ? 15.0 : 10.0) * dt);
        p.right = p.right.lerp(p.targetRight, orientationBlend).normalize();
        p.up = p.up.lerp(p.targetUp, orientationBlend);
        p.up = p.up.subtract(p.right.scale(p.up.dot(p.right))).normalize();

        float barTarget = p.hoveredRegion == 1 || p.hoveredRegion == 3
                || (grabbed == p && grabMode == 1) || rotatingPanel == p ? 1f : 0f;
        p.barReveal = smoothTowards(p.barReveal, barTarget, 15f, dt);
        for (int i = 0; i < p.edgeReveal.length; i++) {
            float edgeTarget = p.hoveredRegion == 10 + i || (grabbed == p && resizeSide == 10 + i) ? 1f : 0f;
            p.edgeReveal[i] = smoothTowards(p.edgeReveal[i], edgeTarget, 17f, dt);
        }

        animateTabs(p, dt);
    }

    private void animateTabs(Panel p, float dt) {
        double targetWidth = tabWidth(p);
        double layoutBlend = 1.0 - Math.exp(-18.0 * dt);
        for (int i = 0; i < p.tabs.size(); i++) {
            Tab tab = p.tabs.get(i);
            double targetCenter = tabCenterU(p, i);
            if (!Double.isFinite(tab.visualCenter)) tab.visualCenter = targetCenter;
            tab.visualCenter += (targetCenter - tab.visualCenter) * layoutBlend;
            tab.visualWidth += (targetWidth - tab.visualWidth) * layoutBlend;
            tab.reveal = smoothTowards(tab.reveal, 1.0f, 15.0f, dt);
        }

        for (ClosingTab tab : p.closingTabs) {
            tab.reveal = smoothTowards(tab.reveal, 0.0f, 14.0f, dt);
            tab.width += (0.0 - tab.width) * (1.0 - Math.exp(-16.0 * dt));
            tab.center += 0.018 * dt;
        }
        p.closingTabs.removeIf(tab -> tab.reveal < 0.015f || tab.width < 0.002);
    }

    private static float smoothTowards(float current, float target, float speed, float dt) {
        return current + (target - current) * (1f - (float) Math.exp(-speed * dt));
    }

    private void ensureBrowser(Panel p) {
        Tab tab = activeTab(p);
        if (p.browser == null && tab.browser != null) p.browser = tab.browser;
        if (p.browser != null || !WebBrowserBridge.isReady()) {
            return;
        }
        p.texW = 1920;
        p.texH = 1080;
        p.browser = WebBrowserBridge.create(p.url, p.texW, p.texH);
        tab.browser = p.browser;
        tab.url = p.url;
    }

    private void syncBrowserLocation(Panel p) {
        if (p.browser == null) return;
        String actualUrl = WebBrowserBridge.getUrl(p.browser);
        if (actualUrl == null || actualUrl.isBlank() || actualUrl.equals(p.url)) return;
        p.url = actualUrl;
        activeTab(p).url = actualUrl;
        if (!p.addressEditing) {
            p.addressDraft = actualUrl;
            p.addressCursor = actualUrl.length();
            p.addressSelectAll = false;
        }
    }

    private void pumpVirtualCamera(Panel p) {
        if (p.browser == null) return;
        long now = System.currentTimeMillis();
        if (now - p.lastCameraBootstrapMs >= 1_000L) {
            WebBrowserBridge.installMinecraftCamera(p.browser);
            p.lastCameraBootstrapMs = now;
            activeTab(p).lastCameraBootstrapMs = now;
        }
        long sequence = MinecraftVirtualCamera.latestFrameSequence();
        String frame = MinecraftVirtualCamera.latestFrameDataUrl();
        if (sequence > p.lastCameraFrameSequence && frame != null) {
            WebBrowserBridge.pushMinecraftCameraFrame(p.browser, frame);
            p.lastCameraFrameSequence = sequence;
            activeTab(p).lastCameraFrameSequence = sequence;
        }
    }

    private void disposePanel(Panel p) {
        persistActiveTab(p);
        Set<Object> closed = new HashSet<>();
        for (Tab tab : p.tabs) {
            if (tab.browser != null && closed.add(tab.browser)) {
                WebBrowserBridge.close(tab.browser);
            }
            tab.browser = null;
        }
        p.browser = null;
        if (p.chromeTexture != null) {
            Minecraft.getInstance().getTextureManager().release(p.chromeTexture);
            p.chromeTexture = null;
        }
    }

    private void handleInput(Vec3 eye, Vec3 look) {
        long win = mc.getWindow().handle();
        boolean left = MouseButtonState.isMouseButtonDown(InputConstants.MOUSE_BUTTON_LEFT);
        boolean right = MouseButtonState.isMouseButtonDown(InputConstants.MOUSE_BUTTON_RIGHT);
        boolean rHeld = InputConstants.isKeyDown(InputConstants.KEY_R);
        boolean queuedPress = queuedMouseAction == InputConstants.PRESS;
        boolean queuedRelease = queuedMouseAction == InputConstants.RELEASE;
        boolean leftPress = queuedPress ? queuedMouseButton == 0 : left && !prevLeft;
        boolean rightPress = queuedPress ? queuedMouseButton == 1 : right && !prevRight;
        if (leftPress) browserLeftHeld = true;
        if (rightPress) browserRightHeld = true;
        if (queuedMouseAction == -1) {
            if (!left && prevLeft) browserLeftHeld = false;
            if (!right && prevRight) browserRightHeld = false;
        }
        boolean pressEdge = leftPress || rightPress;
        int pressButton = leftPress ? 0 : 1;
        if (rHeld && (left || right)) {
            ensureRotationGesture(left, right);
        } else if (rotatingPanel != null) {
            rotatingPanel = null;
            rotateButton = -1;
        }
        boolean grabHeld = grabbed != null && (grabButton == 0 ? left : right);

        if (grabbed != null && grabHeld && !grabbed.closing) {
            double[] h = hitPlane(grabbed, eye, look, true);
            if (grabMode == 2 && h != null) {
                grabbed.targetHalfW = Mth.clamp(Math.abs(h[0]), MIN_HW, MAX_HW);
                grabbed.targetHalfH = Mth.clamp(Math.abs(h[1]), MIN_HH, MAX_HH);
            } else if (grabMode == 1) {
                Vec3 grabbedPoint = eye.add(look.scale(grabDist));
                Vec3 normal = eye.subtract(grabbedPoint).normalize();
                Vec3 newRight = new Vec3(0, 1, 0).cross(normal);
                if (newRight.lengthSqr() < 1e-6) newRight = grabbed.targetRight;
                newRight = newRight.normalize();
                Vec3 newUp = normal.cross(newRight).normalize();
                grabbed.targetRight = newRight;
                grabbed.targetUp = newUp;
                double[] curved = curvedLocal(grabbed, grabLocalU);
                grabbed.targetCenter = grabbedPoint
                        .subtract(newRight.scale(curved[0]))
                        .subtract(newUp.scale(grabLocalV))
                        .subtract(normal.scale(curved[1]))
                        .add(0.0, grabVerticalOffset, 0.0);
            }
        } else {
            grabbed = null;
        }

        hovering = false;
        contentPanel = null;
        contentHit = null;
        for (Panel p : panels) {
            p.hoveredRegion = -1;
        }
        for (int i = panels.size() - 1; i >= 0; i--) {
            Panel p = panels.get(i);
            if (p.closing || !p.renderVisible) continue;
            double[] h = hit(p, eye, look);
            if (h == null) continue;
            int region = region(p, h[0], h[1]);
            p.hoveredRegion = region;
            if (region != -1) {
                hovering = true;
            }
            if (region == 0 && p.browser != null) {
                contentPanel = p;
                contentHit = h;
            }
            if (region != -1) break;
        }

        boolean uiPressHandled = false;
        if (pressEdge && grabbed == null && rotatingPanel == null) {
            for (int i = panels.size() - 1; i >= 0; i--) {
                Panel p = panels.get(i);
                if (p.closing || !p.renderVisible) continue;
                double[] h = hit(p, eye, look);
                if (h == null) continue;
                int region = region(p, h[0], h[1]);
                if (region == -1) continue;
                if (focusedPanel != null && focusedPanel.addressEditing && region != 5) {
                    cancelAddressEdit(focusedPanel);
                }
                if (region == 40) {
                    createTab(p);
                    uiPressHandled = true;
                } else if (region >= 30 && region < 30 + MAX_TABS) {
                    closeTab(p, region - 30);
                    uiPressHandled = true;
                } else if (region >= 20 && region < 20 + MAX_TABS) {
                    activateTab(p, region - 20);
                    uiPressHandled = true;
                } else if (region == 3) {
                    p.closing = true;
                    RemoteConfig.getInstance().requestImmediateRealtimeSync();
                    exitFocusIf(p);
                    uiPressHandled = true;
                } else if (region == 10 || region == 11) {
                    grabbed = p;
                    grabMode = 2;
                    grabButton = pressButton;
                    resizeSide = region;
                    uiPressHandled = true;
                } else if (region == 1) {
                    grabbed = p;
                    grabMode = 1;
                    grabButton = pressButton;
                    Vec3 hitWorld = panelPoint(p, h[0], h[1]);
                    grabDist = hitWorld.distanceTo(eye);
                    grabLocalU = h[0];
                    grabLocalV = h[1];
                    grabVerticalOffset = 0.0;
                    uiPressHandled = true;
                } else if (region == 5) {
                    openAddress(p);
                    uiPressHandled = true;
                } else if (region == 6) {
                    if (p.browser != null) WebBrowserBridge.goBack(p.browser);
                    uiPressHandled = true;
                } else if (region == 7) {
                    if (p.browser != null) WebBrowserBridge.goForward(p.browser);
                    uiPressHandled = true;
                } else if (region == 8) {
                    if (p.browser != null) WebBrowserBridge.reload(p.browser);
                    uiPressHandled = true;
                }
                break;
            }
        }

        if (contentPanel != null && grabbed == null && rotatingPanel == null) {
            int[] px = pixel(contentPanel, contentHit);
            if (pressedPanel != contentPanel) {
                WebBrowserBridge.mouseMove(contentPanel.browser, px[0], px[1]);
            }
            if (pressEdge && !uiPressHandled && pressedPanel == null) {
                boolean enteringControl = focusedPanel != contentPanel || focusedPanel.addressEditing;
                WebBrowserBridge.mousePress(contentPanel.browser, px[0], px[1], pressButton);
                pressedPanel = contentPanel;
                pressedMouseButton = pressButton;
                pressedMouseX = px[0];
                pressedMouseY = px[1];
                focusedPanel = contentPanel;
                releaseGameplayMovementKeys();
                if (enteringControl) notifyControlEntered();
            }
        }
        if (pressedPanel != null) {
            boolean pressedButtonHeld = !queuedRelease
                    && (pressedMouseButton == 0 ? browserLeftHeld : browserRightHeld);
            if (pressedButtonHeld && !pressedPanel.closing && pressedPanel.browser != null) {
                double[] heldHit = hitPlane(pressedPanel, eye, look, true);
                if (heldHit != null) {
                    int[] px = pixel(pressedPanel, heldHit);
                    pressedMouseX = px[0];
                    pressedMouseY = px[1];
                }
                // MCEF keeps its left/right button mask between press and release;
                // forwarding moves preserves native Chromium pointer capture/long-press.
                WebBrowserBridge.mouseMove(pressedPanel.browser, pressedMouseX, pressedMouseY);
            } else {
                if (pressedPanel.browser != null) {
                    WebBrowserBridge.mouseRelease(pressedPanel.browser,
                            pressedMouseX, pressedMouseY, pressedMouseButton);
                }
                pressedPanel = null;
            }
        }
        prevLeft = left;
        prevRight = right;
        queuedMouseButton = -1;
        queuedMouseAction = -1;

        if (focusedPanel != null && focusedPanel.closing) {
            exitFocus();
        }
    }

    private void exitFocusIf(Panel panel) {
        if (focusedPanel == panel) exitFocus();
    }

    private double[] hit(Panel p, Vec3 eye, Vec3 look) {
        if (!isFrontFacing(p, eye)) return null;
        return hitPlane(p, eye, look, false);
    }

    private static boolean isFrontFacing(Panel p, Vec3 eye) {
        Vec3 normal = p.right.cross(p.up).normalize();
        return eye.subtract(p.center).dot(normal) > 0.0;
    }

    private double[] hitPlane(Panel p, Vec3 eye, Vec3 look, boolean unbounded) {
        Vec3 n = p.right.cross(p.up).normalize();
        Vec3 origin = eye.subtract(p.center);
        double ox = origin.dot(p.right);
        double oy = origin.dot(p.up);
        double oz = origin.dot(n);
        double dx = look.dot(p.right);
        double dy = look.dot(p.up);
        double dz = look.dot(n);

        double angle = curveAngle(p);
        double t;
        double lu;
        if (angle < 1e-5) {
            if (Math.abs(dz) < 1e-6) return null;
            t = -oz / dz;
            lu = ox + dx * t;
        } else {
            double radius = p.halfW / angle;
            double qa = dx * dx + dz * dz;
            if (qa < 1e-8) return null;
            double qb = 2.0 * (ox * dx + (oz - radius) * dz);
            double qc = ox * ox + (oz - radius) * (oz - radius) - radius * radius;
            double discriminant = qb * qb - 4.0 * qa * qc;
            if (discriminant < 0.0) return null;
            double root = Math.sqrt(discriminant);
            double t0 = (-qb - root) / (2.0 * qa);
            double t1 = (-qb + root) / (2.0 * qa);
            t = Double.POSITIVE_INFINITY;
            lu = 0.0;
            for (double candidate : new double[]{t0, t1}) {
                if (candidate <= 1e-5 || candidate >= t) continue;
                double hitX = ox + dx * candidate;
                double hitZ = oz + dz * candidate;
                double theta = Math.atan2(hitX, radius - hitZ);
                // Reject the remote backside intersection of the mathematical
                // cylinder; the panel only occupies its forward shallow arc.
                if (Math.abs(theta) >= Math.PI * 0.5) continue;
                t = candidate;
                lu = theta * radius;
            }
            if (!Double.isFinite(t)) return null;
        }
        if (t > 64) return null;
        double lv = oy + dy * t;
        if (!unbounded && (Math.abs(lu) > p.halfW + 0.36 || Math.abs(lv) > p.halfH + 0.52)) return null;
        return new double[]{lu, lv};
    }

    private double grabBarY(Panel p) {
        return -p.halfH - BAR_GAP * controlScale(p);
    }

    private double deleteU(Panel p) {
        return 0.165 * controlScale(p) * p.barReveal;
    }

    private double grabU(Panel p) {
        return -0.055 * controlScale(p) * p.barReveal;
    }

    private double navHalfWidth(Panel p) {
        return Math.min(p.halfW * 0.62, 0.86 * controlScale(p));
    }

    private double navY(Panel p) {
        return p.halfH + NAV_GAP * controlScale(p);
    }

    private double tabsY(Panel p) {
        return navY(p) + 0.092 * controlScale(p);
    }

    private double tabAddU(Panel p) {
        return navHalfWidth(p) - 0.050 * controlScale(p);
    }

    private double tabWidth(Panel p) {
        double control = controlScale(p);
        double left = -navHalfWidth(p) + 0.018 * control;
        double right = tabAddU(p) - 0.060 * control;
        return Math.min(0.270 * control, Math.max(0.12 * control,
                (right - left) / Math.max(1, p.tabs.size())));
    }

    private double tabCenterU(Panel p, int index) {
        double control = controlScale(p);
        double left = -navHalfWidth(p) + 0.018 * control;
        return left + tabWidth(p) * (index + 0.5);
    }

    private static double controlScale(Panel p) {
        double widthScale = p.halfW / 1.20;
        double heightScale = p.halfH / 0.675;
        return Mth.clamp(Math.sqrt(Math.max(0.01, widthScale * heightScale)), 0.72, 1.75);
    }

    private int region(Panel p, double lu, double lv) {
        // A standalone iOS capsule. Hover reveals only the separate delete
        // action; there is deliberately no hover shell behind the grabber.
        double control = controlScale(p);
        double barY = grabBarY(p);
        if (p.barReveal > 0.35f
                && Math.hypot(lu - deleteU(p), lv - barY) < 0.052 * control) return 3;
        if (Math.abs(lv - barY) < 0.060 * control
                && Math.abs(lu - grabU(p)) < 0.155 * control) {
            return 1; // grab bar
        }

        if (showTopPanel.get()) {
            double tabsY = tabsY(p);
            if (Math.abs(lv - tabsY) < 0.048 * control) {
                if (Math.abs(lu - tabAddU(p)) < 0.040 * control
                        && p.tabs.size() < MAX_TABS) return 40;
                for (int i = 0; i < p.tabs.size(); i++) {
                    Tab tab = p.tabs.get(i);
                    double width = Math.max(0.01 * control, tab.visualWidth);
                    double center = tab.visualCenter;
                    if (Math.abs(lu - center) > width * 0.5) continue;
                    if (lu > center + width * 0.5 - 0.052 * control) return 30 + i;
                    return 20 + i;
                }
            }

            // Compact navigation ornament sits close to the panel instead of floating far above it.
            double navY = navY(p), abHalfW = navHalfWidth(p);
            if (Math.abs(lv - navY) < 0.068 * control
                    && Math.abs(lu) <= abHalfW + 0.025 * control) {
                double backU = -abHalfW + 0.075 * control;
                double fwdU = backU + 0.105 * control;
                double reloadU = fwdU + 0.105 * control;

                if (Math.abs(lu - backU) < 0.050 * control) return 6;
                if (Math.abs(lu - fwdU) < 0.050 * control) return 7;
                if (Math.abs(lu - reloadU) < 0.050 * control) return 8;
                return 5;
            }
        }

        // Resize exists only at the two lower corners, matching the requested
        // outline corner controls instead of a ring around the perimeter.
        double cornerRadius = 0.095 * control;
        if (Math.hypot(lu + p.halfW, lv + p.halfH) < cornerRadius) return 10;
        if (Math.hypot(lu - p.halfW, lv + p.halfH) < cornerRadius) return 11;

        if (Math.abs(lu) <= p.halfW && Math.abs(lv) <= p.halfH) {
            return 0; // content
        }
        return -1;
    }

    private double curveAngle(Panel panel) {
        return panel.remote ? panel.remoteCurve : Math.max(0.0, curveSetting.get());
    }

    private double[] curvedLocal(Panel p, double u) {
        double angle = curveAngle(p);
        if (angle < 1e-5 || p.halfW < 1e-5) return new double[]{u, 0.0};
        double radius = p.halfW / angle;
        double theta = u / radius;
        return new double[]{radius * Math.sin(theta), radius * (1.0 - Math.cos(theta))};
    }

    private Vec3 panelPoint(Panel p, double u, double v) {
        Vec3 normal = p.right.cross(p.up).normalize();
        double[] curved = curvedLocal(p, u);
        return p.center.add(p.right.scale(curved[0]))
                .add(p.up.scale(v))
                .add(normal.scale(curved[1]));
    }

    private static float ease(float t) {
        return t * t * (3f - 2f * t);
    }

    private static boolean isHeld(int bind) {
        if (mc.getWindow() == null || bind == BindKeyUtil.NONE) return false;
        long window = mc.getWindow().handle();
        if (bind >= 1000) {
            return MouseButtonState.isMouseButtonDown(bind - 1000);
        }
        return InputConstants.isKeyDown(bind);
    }

    private static final class Panel {
        int id;
        Vec3 center = Vec3.ZERO;
        Vec3 targetCenter = Vec3.ZERO;
        Vec3 moveVelocity = Vec3.ZERO;
        Vec3 right = new Vec3(1, 0, 0);
        Vec3 up = new Vec3(0, 1, 0);
        Vec3 targetRight = new Vec3(1, 0, 0);
        Vec3 targetUp = new Vec3(0, 1, 0);
        double halfW, halfH;
        double targetHalfW, targetHalfH;
        double widthVelocity, heightVelocity;
        String url = "";
        float anim;
        float animVelocity;
        float barReveal;
        final float[] edgeReveal = new float[2];
        int hoveredRegion = -1;
        boolean closing;
        boolean addressEditing;
        boolean addressSelectAll;
        String addressDraft = "";
        int addressCursor;
        Object browser;
        int texW, texH;
        long lastCameraBootstrapMs;
        long lastCameraFrameSequence;
        volatile long lastSharedFrameRevision;
        float sharedJpegProfileQuality = -1.0f;
        float sharedJpegQuality = -1.0f;
        boolean remote;
        String remoteKey = "";
        String ownerName = "";
        Identifier remoteTexture;
        long remoteFrameRevision;
        long lastRemoteSeenMs;
        Identifier chromeTexture;
        long chromeLastUpdateMs;
        double remoteCurve;
        boolean renderVisible;
        boolean geometryVisible;
        boolean notOccluded = true;
        long nextOcclusionCheckMs;
        double audioGain = 1.0;
        long lastAudioUpdateMs;
        final List<Tab> tabs = new ArrayList<>();
        final List<ClosingTab> closingTabs = new ArrayList<>();
        int activeTab;
    }

    private static final class Tab {
        String url;
        Object browser;
        long lastCameraBootstrapMs;
        long lastCameraFrameSequence;
        boolean browserVisible = true;
        float reveal;
        double visualCenter = Double.NaN;
        double visualWidth;

        Tab(String url) {
            this(url, false);
        }

        Tab(String url, boolean visible) {
            this.url = url == null ? "" : url;
            this.reveal = visible ? 1.0f : 0.0f;
        }
    }

    private static final class ClosingTab {
        final String title;
        double center;
        double width;
        float reveal;

        ClosingTab(String title, double center, double width, float reveal) {
            this.title = title;
            this.center = center;
            this.width = width;
            this.reveal = reveal;
        }
    }

    private record SharedPanelState(int id, Vec3 center, Vec3 right, Vec3 up,
                                    double halfW, double halfH, double curve, String url,
                                    List<String> tabs, int activeTab, long frameRevision) {
    }

    private record SharedFrame(int panelId, long revision, String base64) {
    }

    private record RemotePanelUpdate(String key, String uuid, String username, int id,
                                     Vec3 center, Vec3 right, Vec3 up,
                                     double halfW, double halfH, double curve, String url,
                                     List<String> tabs, int activeTab, long frameRevision) {
    }

    private record VideoProfile(int width, int height, float jpegQuality, long intervalMs) {
    }
}
