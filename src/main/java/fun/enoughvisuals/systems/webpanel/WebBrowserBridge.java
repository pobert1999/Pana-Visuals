package fun.enoughvisuals.systems.webpanel;

import net.dimaskama.mcef.api.MCEFApi;
import net.dimaskama.mcef.api.MCEFBrowser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.sdl.SDLKeycode;
import org.lwjgl.sdl.SDLMouse;
import org.lwjgl.sdl.SDLScancode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Adapter for the Minecraft 26.3 MCEF Modern API.
 *
 * <p>Initialization is asynchronous: no render-thread call waits for Chromium
 * downloads or native setup. Browser surfaces are exposed through a
 * TextureManager adapter and rendered by the 26.3 deferred world pipeline.</p>
 */
public final class WebBrowserBridge {
    private static final Logger LOGGER = LoggerFactory.getLogger("EnoughVisuals/WebPanels");
    private static final AtomicLong NEXT_TEXTURE_ID = new AtomicLong();
    private static final Map<Object, Identifier> TEXTURE_IDS =
            Collections.synchronizedMap(new IdentityHashMap<>());

    private static volatile CompletableFuture<MCEFApi> API_FUTURE;

    private static final String MINECRAFT_CAMERA_BOOTSTRAP = """
            (() => {
              if (!navigator.mediaDevices) return;
              if (window.__enoughMinecraftCameraV3) {
                const existing = window.__enoughMinecraftCameraV3;
                navigator.mediaDevices.getUserMedia = existing.getUserMedia;
                if (existing.enumerateDevices) navigator.mediaDevices.enumerateDevices = existing.enumerateDevices;
                navigator.getUserMedia = existing.legacyGetUserMedia;
                navigator.webkitGetUserMedia = existing.legacyGetUserMedia;
                return;
              }
              const nativeGetUserMedia = typeof navigator.mediaDevices.getUserMedia === 'function'
                ? navigator.mediaDevices.getUserMedia.bind(navigator.mediaDevices)
                : async () => new MediaStream();
              const nativeEnumerateDevices = navigator.mediaDevices.enumerateDevices
                ? navigator.mediaDevices.enumerateDevices.bind(navigator.mediaDevices) : null;
              const canvas = document.createElement('canvas');
              canvas.width = 640; canvas.height = 360;
              const ctx = canvas.getContext('2d', { alpha: false, desynchronized: true });
              ctx.fillStyle = '#0b0d12'; ctx.fillRect(0, 0, canvas.width, canvas.height);
              const image = new Image();
              let imageLoading = false;
              image.onload = () => {
                ctx.drawImage(image, 0, 0, canvas.width, canvas.height);
                imageLoading = false;
              };
              image.onerror = () => { imageLoading = false; };

              window.__enoughPushMinecraftFrame = dataUrl => {
                if (!dataUrl || imageLoading) return;
                imageLoading = true;
                image.src = dataUrl;
              };

              const getUserMedia = async constraints => {
                if (!constraints || !constraints.video) return nativeGetUserMedia(constraints);
                const videoStream = canvas.captureStream(12);
                const result = new MediaStream(videoStream.getVideoTracks());
                if (constraints.audio) {
                  try {
                    const audio = await nativeGetUserMedia({ audio: constraints.audio, video: false });
                    audio.getAudioTracks().forEach(track => result.addTrack(track));
                  } catch (_) {}
                }
                return result;
              };

              let enumerateDevices = null;
              if (nativeEnumerateDevices) {
                enumerateDevices = async () => {
                  const devices = await nativeEnumerateDevices();
                  const virtual = {
                    deviceId: 'enough-minecraft-world',
                    groupId: 'enough-minecraft',
                    kind: 'videoinput',
                    label: 'Minecraft Virtual Camera',
                    toJSON() { return { deviceId: this.deviceId, groupId: this.groupId, kind: this.kind, label: this.label }; }
                  };
                  return [virtual, ...devices.filter(device => device.deviceId !== virtual.deviceId)];
                };
              }
              const legacyGetUserMedia = (constraints, success, failure) =>
                getUserMedia(constraints).then(success, failure);
              window.__enoughMinecraftCameraV3 = {
                canvas, ctx, nativeGetUserMedia, nativeEnumerateDevices,
                getUserMedia, enumerateDevices, legacyGetUserMedia
              };
              navigator.mediaDevices.getUserMedia = getUserMedia;
              if (enumerateDevices) navigator.mediaDevices.enumerateDevices = enumerateDevices;
              navigator.getUserMedia = legacyGetUserMedia;
              navigator.webkitGetUserMedia = legacyGetUserMedia;
            })();
            """;

    private WebBrowserBridge() {
    }

    /** Starts MCEF Modern initialization once; the future completes off-thread. */
    public static void requestInit() {
        if (API_FUTURE != null) return;
        synchronized (WebBrowserBridge.class) {
            if (API_FUTURE != null) return;
            try {
                API_FUTURE = MCEFApi.getInstanceFuture();
                API_FUTURE.whenComplete((api, error) -> {
                    if (error != null) {
                        LOGGER.error("MCEF Modern initialization failed; WebPanels will remain unavailable", error);
                    } else {
                        LOGGER.info("MCEF Modern is ready for WebPanels");
                    }
                });
            } catch (Throwable error) {
                LOGGER.error("Could not start MCEF Modern initialization", error);
                API_FUTURE = CompletableFuture.failedFuture(error);
            }
        }
    }

    public static boolean isReady() {
        requestInit();
        CompletableFuture<MCEFApi> future = API_FUTURE;
        return future != null && future.isDone() && !future.isCompletedExceptionally()
                && !future.isCancelled();
    }

    /** Creates a browser only after asynchronous MCEF setup has completed. */
    public static Object create(String url, int width, int height) {
        if (!isReady()) return null;
        try {
            MCEFApi api = API_FUTURE.getNow(null);
            if (api == null) return null;
            MCEFBrowser browser = api.createBrowser(url == null || url.isBlank()
                    ? "https://www.google.com" : url, false);
            browser.resize(Math.max(1, width), Math.max(1, height));
            browser.setFocus(false);

            Identifier textureId = Identifier.fromNamespaceAndPath(
                    "enough", "webpanels/browser_" + NEXT_TEXTURE_ID.incrementAndGet());
            Minecraft.getInstance().getTextureManager().register(textureId, new BrowserTexture(browser));
            TEXTURE_IDS.put(browser, textureId);
            return browser;
        } catch (Throwable error) {
            LOGGER.error("Could not create an MCEF Modern browser", error);
            return null;
        }
    }

    /** Returns the stable texture-manager identifier for this browser. */
    public static Identifier textureIdentifier(Object browser) {
        if (browser == null) return null;
        return TEXTURE_IDS.get(browser);
    }

    /** MCEF Modern owns a GPU texture view, not a legacy OpenGL texture name. */
    public static int textureId(Object browser) {
        return 0;
    }

    public static boolean isTextureReady(Object browser) {
        if (!(browser instanceof MCEFBrowser modern)) return false;
        try {
            return modern.getTexture() != null && modern.getTextureView() != null;
        } catch (Throwable error) {
            return false;
        }
    }

    public static void resize(Object browser, int width, int height) {
        if (browser instanceof MCEFBrowser modern) {
            modern.resize(Math.max(1, width), Math.max(1, height));
        }
    }

    /** Unfocuses hidden tabs; a visible tab is focused when the user clicks it. */
    public static void setVisible(Object browser, boolean visible) {
        if (!visible && browser instanceof MCEFBrowser modern) {
            modern.setFocus(false);
        }
    }

    public static void mouseMove(Object browser, int x, int y) {
        if (browser instanceof MCEFBrowser modern) modern.onMouseMoved(x, y);
    }

    public static void mousePress(Object browser, int x, int y, int button) {
        if (!(browser instanceof MCEFBrowser modern)) return;
        modern.setFocus(true);
        modern.onMouseClicked(mouseEvent(x, y, button), false);
    }

    public static void mouseRelease(Object browser, int x, int y, int button) {
        if (browser instanceof MCEFBrowser modern) {
            modern.onMouseReleased(mouseEvent(x, y, button));
        }
    }

    private static MouseButtonEvent mouseEvent(int x, int y, int button) {
        int sdlButton = switch (button) {
            case 1 -> SDLMouse.SDL_BUTTON_RIGHT;
            case 2 -> SDLMouse.SDL_BUTTON_MIDDLE;
            default -> SDLMouse.SDL_BUTTON_LEFT;
        };
        return new MouseButtonEvent(x, y, new MouseButtonInfo(sdlButton, 0));
    }

    public static void mouseWheel(Object browser, int x, int y, double delta) {
        if (browser instanceof MCEFBrowser modern) {
            modern.onMouseScrolled(x, y, delta);
        }
    }

    public static void keyPress(Object browser, int keyCode, int scanCode, int modifiers) {
        if (browser instanceof MCEFBrowser modern) {
            modern.onKeyPressed(keyEvent(keyCode, modifiers));
        }
    }

    public static void keyRelease(Object browser, int keyCode, int scanCode, int modifiers) {
        if (browser instanceof MCEFBrowser modern) {
            modern.onKeyReleased(keyEvent(keyCode, modifiers));
        }
    }

    private static KeyEvent keyEvent(int glfwKey, int glfwModifiers) {
        return new KeyEvent(toSdlScancode(glfwKey), glfwKey, toSdlModifiers(glfwModifiers));
    }

    private static int toSdlModifiers(int glfwModifiers) {
        int result = 0;
        if ((glfwModifiers & GLFW.GLFW_MOD_SHIFT) != 0) result |= SDLKeycode.SDL_KMOD_SHIFT;
        if ((glfwModifiers & GLFW.GLFW_MOD_CONTROL) != 0) result |= SDLKeycode.SDL_KMOD_CTRL;
        if ((glfwModifiers & GLFW.GLFW_MOD_ALT) != 0) result |= SDLKeycode.SDL_KMOD_ALT;
        if ((glfwModifiers & GLFW.GLFW_MOD_SUPER) != 0) result |= SDLKeycode.SDL_KMOD_GUI;
        return result;
    }

    /** MCEF Modern's adapter accepts SDL scancodes in KeyEvent.key(). */
    private static int toSdlScancode(int key) {
        return switch (key) {
            case GLFW.GLFW_KEY_SPACE -> SDLScancode.SDL_SCANCODE_SPACE;
            case GLFW.GLFW_KEY_APOSTROPHE -> SDLScancode.SDL_SCANCODE_APOSTROPHE;
            case GLFW.GLFW_KEY_COMMA -> SDLScancode.SDL_SCANCODE_COMMA;
            case GLFW.GLFW_KEY_MINUS -> SDLScancode.SDL_SCANCODE_MINUS;
            case GLFW.GLFW_KEY_PERIOD -> SDLScancode.SDL_SCANCODE_PERIOD;
            case GLFW.GLFW_KEY_SLASH -> SDLScancode.SDL_SCANCODE_SLASH;
            case GLFW.GLFW_KEY_0 -> SDLScancode.SDL_SCANCODE_0;
            case GLFW.GLFW_KEY_1 -> SDLScancode.SDL_SCANCODE_1;
            case GLFW.GLFW_KEY_2 -> SDLScancode.SDL_SCANCODE_2;
            case GLFW.GLFW_KEY_3 -> SDLScancode.SDL_SCANCODE_3;
            case GLFW.GLFW_KEY_4 -> SDLScancode.SDL_SCANCODE_4;
            case GLFW.GLFW_KEY_5 -> SDLScancode.SDL_SCANCODE_5;
            case GLFW.GLFW_KEY_6 -> SDLScancode.SDL_SCANCODE_6;
            case GLFW.GLFW_KEY_7 -> SDLScancode.SDL_SCANCODE_7;
            case GLFW.GLFW_KEY_8 -> SDLScancode.SDL_SCANCODE_8;
            case GLFW.GLFW_KEY_9 -> SDLScancode.SDL_SCANCODE_9;
            case GLFW.GLFW_KEY_A -> SDLScancode.SDL_SCANCODE_A;
            case GLFW.GLFW_KEY_B -> SDLScancode.SDL_SCANCODE_B;
            case GLFW.GLFW_KEY_C -> SDLScancode.SDL_SCANCODE_C;
            case GLFW.GLFW_KEY_D -> SDLScancode.SDL_SCANCODE_D;
            case GLFW.GLFW_KEY_E -> SDLScancode.SDL_SCANCODE_E;
            case GLFW.GLFW_KEY_F -> SDLScancode.SDL_SCANCODE_F;
            case GLFW.GLFW_KEY_G -> SDLScancode.SDL_SCANCODE_G;
            case GLFW.GLFW_KEY_H -> SDLScancode.SDL_SCANCODE_H;
            case GLFW.GLFW_KEY_I -> SDLScancode.SDL_SCANCODE_I;
            case GLFW.GLFW_KEY_J -> SDLScancode.SDL_SCANCODE_J;
            case GLFW.GLFW_KEY_K -> SDLScancode.SDL_SCANCODE_K;
            case GLFW.GLFW_KEY_L -> SDLScancode.SDL_SCANCODE_L;
            case GLFW.GLFW_KEY_M -> SDLScancode.SDL_SCANCODE_M;
            case GLFW.GLFW_KEY_N -> SDLScancode.SDL_SCANCODE_N;
            case GLFW.GLFW_KEY_O -> SDLScancode.SDL_SCANCODE_O;
            case GLFW.GLFW_KEY_P -> SDLScancode.SDL_SCANCODE_P;
            case GLFW.GLFW_KEY_Q -> SDLScancode.SDL_SCANCODE_Q;
            case GLFW.GLFW_KEY_R -> SDLScancode.SDL_SCANCODE_R;
            case GLFW.GLFW_KEY_S -> SDLScancode.SDL_SCANCODE_S;
            case GLFW.GLFW_KEY_T -> SDLScancode.SDL_SCANCODE_T;
            case GLFW.GLFW_KEY_U -> SDLScancode.SDL_SCANCODE_U;
            case GLFW.GLFW_KEY_V -> SDLScancode.SDL_SCANCODE_V;
            case GLFW.GLFW_KEY_W -> SDLScancode.SDL_SCANCODE_W;
            case GLFW.GLFW_KEY_X -> SDLScancode.SDL_SCANCODE_X;
            case GLFW.GLFW_KEY_Y -> SDLScancode.SDL_SCANCODE_Y;
            case GLFW.GLFW_KEY_Z -> SDLScancode.SDL_SCANCODE_Z;
            case GLFW.GLFW_KEY_ESCAPE -> SDLScancode.SDL_SCANCODE_ESCAPE;
            case GLFW.GLFW_KEY_ENTER -> SDLScancode.SDL_SCANCODE_RETURN;
            case GLFW.GLFW_KEY_TAB -> SDLScancode.SDL_SCANCODE_TAB;
            case GLFW.GLFW_KEY_BACKSPACE -> SDLScancode.SDL_SCANCODE_BACKSPACE;
            case GLFW.GLFW_KEY_INSERT -> SDLScancode.SDL_SCANCODE_INSERT;
            case GLFW.GLFW_KEY_DELETE -> SDLScancode.SDL_SCANCODE_DELETE;
            case GLFW.GLFW_KEY_RIGHT -> SDLScancode.SDL_SCANCODE_RIGHT;
            case GLFW.GLFW_KEY_LEFT -> SDLScancode.SDL_SCANCODE_LEFT;
            case GLFW.GLFW_KEY_DOWN -> SDLScancode.SDL_SCANCODE_DOWN;
            case GLFW.GLFW_KEY_UP -> SDLScancode.SDL_SCANCODE_UP;
            case GLFW.GLFW_KEY_PAGE_UP -> SDLScancode.SDL_SCANCODE_PAGEUP;
            case GLFW.GLFW_KEY_PAGE_DOWN -> SDLScancode.SDL_SCANCODE_PAGEDOWN;
            case GLFW.GLFW_KEY_HOME -> SDLScancode.SDL_SCANCODE_HOME;
            case GLFW.GLFW_KEY_END -> SDLScancode.SDL_SCANCODE_END;
            case GLFW.GLFW_KEY_CAPS_LOCK -> SDLScancode.SDL_SCANCODE_CAPSLOCK;
            case GLFW.GLFW_KEY_SCROLL_LOCK -> SDLScancode.SDL_SCANCODE_SCROLLLOCK;
            case GLFW.GLFW_KEY_NUM_LOCK -> SDLScancode.SDL_SCANCODE_NUMLOCKCLEAR;
            case GLFW.GLFW_KEY_PRINT_SCREEN -> SDLScancode.SDL_SCANCODE_PRINTSCREEN;
            case GLFW.GLFW_KEY_PAUSE -> SDLScancode.SDL_SCANCODE_PAUSE;
            case GLFW.GLFW_KEY_LEFT_SHIFT -> SDLScancode.SDL_SCANCODE_LSHIFT;
            case GLFW.GLFW_KEY_RIGHT_SHIFT -> SDLScancode.SDL_SCANCODE_RSHIFT;
            case GLFW.GLFW_KEY_LEFT_CONTROL -> SDLScancode.SDL_SCANCODE_LCTRL;
            case GLFW.GLFW_KEY_RIGHT_CONTROL -> SDLScancode.SDL_SCANCODE_RCTRL;
            case GLFW.GLFW_KEY_LEFT_ALT -> SDLScancode.SDL_SCANCODE_LALT;
            case GLFW.GLFW_KEY_RIGHT_ALT -> SDLScancode.SDL_SCANCODE_RALT;
            case GLFW.GLFW_KEY_LEFT_SUPER -> SDLScancode.SDL_SCANCODE_LGUI;
            case GLFW.GLFW_KEY_RIGHT_SUPER -> SDLScancode.SDL_SCANCODE_RGUI;
            case GLFW.GLFW_KEY_F1 -> SDLScancode.SDL_SCANCODE_F1;
            case GLFW.GLFW_KEY_F2 -> SDLScancode.SDL_SCANCODE_F2;
            case GLFW.GLFW_KEY_F3 -> SDLScancode.SDL_SCANCODE_F3;
            case GLFW.GLFW_KEY_F4 -> SDLScancode.SDL_SCANCODE_F4;
            case GLFW.GLFW_KEY_F5 -> SDLScancode.SDL_SCANCODE_F5;
            case GLFW.GLFW_KEY_F6 -> SDLScancode.SDL_SCANCODE_F6;
            case GLFW.GLFW_KEY_F7 -> SDLScancode.SDL_SCANCODE_F7;
            case GLFW.GLFW_KEY_F8 -> SDLScancode.SDL_SCANCODE_F8;
            case GLFW.GLFW_KEY_F9 -> SDLScancode.SDL_SCANCODE_F9;
            case GLFW.GLFW_KEY_F10 -> SDLScancode.SDL_SCANCODE_F10;
            case GLFW.GLFW_KEY_F11 -> SDLScancode.SDL_SCANCODE_F11;
            case GLFW.GLFW_KEY_F12 -> SDLScancode.SDL_SCANCODE_F12;
            case GLFW.GLFW_KEY_KP_0 -> SDLScancode.SDL_SCANCODE_KP_0;
            case GLFW.GLFW_KEY_KP_1 -> SDLScancode.SDL_SCANCODE_KP_1;
            case GLFW.GLFW_KEY_KP_2 -> SDLScancode.SDL_SCANCODE_KP_2;
            case GLFW.GLFW_KEY_KP_3 -> SDLScancode.SDL_SCANCODE_KP_3;
            case GLFW.GLFW_KEY_KP_4 -> SDLScancode.SDL_SCANCODE_KP_4;
            case GLFW.GLFW_KEY_KP_5 -> SDLScancode.SDL_SCANCODE_KP_5;
            case GLFW.GLFW_KEY_KP_6 -> SDLScancode.SDL_SCANCODE_KP_6;
            case GLFW.GLFW_KEY_KP_7 -> SDLScancode.SDL_SCANCODE_KP_7;
            case GLFW.GLFW_KEY_KP_8 -> SDLScancode.SDL_SCANCODE_KP_8;
            case GLFW.GLFW_KEY_KP_9 -> SDLScancode.SDL_SCANCODE_KP_9;
            case GLFW.GLFW_KEY_KP_DECIMAL -> SDLScancode.SDL_SCANCODE_KP_PERIOD;
            case GLFW.GLFW_KEY_KP_DIVIDE -> SDLScancode.SDL_SCANCODE_KP_DIVIDE;
            case GLFW.GLFW_KEY_KP_MULTIPLY -> SDLScancode.SDL_SCANCODE_KP_MULTIPLY;
            case GLFW.GLFW_KEY_KP_SUBTRACT -> SDLScancode.SDL_SCANCODE_KP_MINUS;
            case GLFW.GLFW_KEY_KP_ADD -> SDLScancode.SDL_SCANCODE_KP_PLUS;
            case GLFW.GLFW_KEY_KP_ENTER -> SDLScancode.SDL_SCANCODE_KP_ENTER;
            case GLFW.GLFW_KEY_KP_EQUAL -> SDLScancode.SDL_SCANCODE_KP_EQUALS;
            case GLFW.GLFW_KEY_SEMICOLON -> SDLScancode.SDL_SCANCODE_SEMICOLON;
            case GLFW.GLFW_KEY_EQUAL -> SDLScancode.SDL_SCANCODE_EQUALS;
            case GLFW.GLFW_KEY_LEFT_BRACKET -> SDLScancode.SDL_SCANCODE_LEFTBRACKET;
            case GLFW.GLFW_KEY_RIGHT_BRACKET -> SDLScancode.SDL_SCANCODE_RIGHTBRACKET;
            case GLFW.GLFW_KEY_BACKSLASH -> SDLScancode.SDL_SCANCODE_BACKSLASH;
            case GLFW.GLFW_KEY_GRAVE_ACCENT -> SDLScancode.SDL_SCANCODE_GRAVE;
            default -> SDLScancode.SDL_SCANCODE_UNKNOWN;
        };
    }

    public static void keyTyped(Object browser, char chr, int modifiers) {
        if (browser instanceof MCEFBrowser modern) {
            modern.onCharTyped(new CharacterEvent(chr));
        }
    }

    public static void loadUrl(Object browser, String url) {
        if (browser instanceof MCEFBrowser modern) {
            modern.getCefBrowser().loadURL(url);
        }
    }

    public static void goBack(Object browser) {
        invoke(browser, "goBack");
    }

    public static void goForward(Object browser) {
        invoke(browser, "goForward");
    }

    public static void reload(Object browser) {
        invoke(browser, "reload");
    }

    public static String getUrl(Object browser) {
        if (!(browser instanceof MCEFBrowser modern)) return "";
        Object value = invoke(modern.getCefBrowser(), "getURL");
        return value instanceof String url ? url : "";
    }

    public static void executeJavaScript(Object browser, String script) {
        if (!(browser instanceof MCEFBrowser modern) || script == null || script.isEmpty()) return;
        Object cefBrowser = modern.getCefBrowser();
        String url = getUrl(browser);
        invoke(cefBrowser, "executeJavaScript", String.class, String.class, int.class,
                script, url == null ? "" : url, 0);
    }

    /** Installs a browser-local camera that supplies a canvas MediaStream. */
    public static void installMinecraftCamera(Object browser) {
        executeJavaScript(browser, MINECRAFT_CAMERA_BOOTSTRAP);
    }

    public static void pushMinecraftCameraFrame(Object browser, String dataUrl) {
        if (dataUrl == null || dataUrl.isEmpty()) return;
        executeJavaScript(browser, "window.__enoughPushMinecraftFrame && window.__enoughPushMinecraftFrame('"
                + dataUrl + "');");
    }

    /** MCEF Modern runs its own CEF message pump; no legacy MCEF tick call is needed. */
    public static void runMessageLoop() {
    }

    public static void close(Object browser) {
        if (!(browser instanceof MCEFBrowser modern)) return;
        Identifier textureId = TEXTURE_IDS.remove(browser);
        if (textureId != null) {
            Minecraft.getInstance().getTextureManager().release(textureId);
        }
        try {
            modern.close();
        } catch (Throwable error) {
            LOGGER.warn("Could not close MCEF Modern browser cleanly", error);
        }
    }

    private static Object invoke(Object target, String methodName) {
        if (target == null) return null;
        try {
            Method method = target.getClass().getMethod(methodName);
            return method.invoke(target);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Object invoke(Object target, String methodName,
                                 Class<?> p0, Class<?> p1, Class<?> p2,
                                 Object a0, Object a1, Object a2) {
        if (target == null) return null;
        try {
            Method method = target.getClass().getMethod(methodName, p0, p1, p2);
            return method.invoke(target, a0, a1, a2);
        } catch (Throwable error) {
            LOGGER.debug("CEF browser call {} failed", methodName, error);
            return null;
        }
    }
}
