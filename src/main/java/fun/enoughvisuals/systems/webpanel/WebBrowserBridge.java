package fun.enoughvisuals.systems.webpanel;

import net.dimaskama.mcef.api.MCEFApi;
import net.dimaskama.mcef.api.MCEFBrowser;
import com.mojang.renderpearl.api.textures.GpuTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.resources.Identifier;
import org.lwjgl.sdl.SDLMouse;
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

    /** MCEF Modern exposes the live browser surface as a RenderPearl GPU texture. */
    public static GpuTexture gpuTexture(Object browser) {
        if (!(browser instanceof MCEFBrowser modern)) return null;
        try {
            return modern.getTexture();
        } catch (Throwable error) {
            LOGGER.debug("Could not retrieve MCEF Modern GPU texture", error);
            return null;
        }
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
            modern.onKeyPressed(keyEvent(keyCode, scanCode, modifiers));
        }
    }

    public static void keyRelease(Object browser, int keyCode, int scanCode, int modifiers) {
        if (browser instanceof MCEFBrowser modern) {
            modern.onKeyReleased(keyEvent(keyCode, scanCode, modifiers));
        }
    }

    /**
     * Minecraft 26.3 already delivers SDL-based KeyEvent values. Preserve the
     * original scancode/keycode/modifier tuple instead of converting through
     * GLFW (which is no longer present in the 26.3 client runtime).
     */
    private static KeyEvent keyEvent(int key, int keycode, int modifiers) {
        return new KeyEvent(key, keycode, modifiers);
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

    /**
     * Applies distance-based browser audio attenuation without the removed
     * MCEF-native audio callback. Covers HTMLMediaElement and Web Audio output.
     */
    public static void setSpatialVolume(Object browser, double gain) {
        double clamped = Math.max(0.0, Math.min(1.0, gain));
        String value = String.format(java.util.Locale.ROOT, "%.4f", clamped);
        String script = """
                (() => {
                  const gain = VALUE;
                  if (!window.__enoughVisualsSpatialAudio) {
                    const state = { gain: 1, media: new WeakMap(), webGains: new Set() };
                    const proto = window.HTMLMediaElement && HTMLMediaElement.prototype;
                    if (proto) {
                      const descriptor = Object.getOwnPropertyDescriptor(proto, 'volume');
                      if (descriptor && descriptor.get && descriptor.set && descriptor.configurable) {
                        Object.defineProperty(proto, 'volume', {
                          configurable: true, enumerable: descriptor.enumerable,
                          get() { return descriptor.get.call(this); },
                          set(value) {
                            const base = Math.max(0, Math.min(1, Number(value) || 0));
                            state.media.set(this, base);
                            descriptor.set.call(this, base * state.gain);
                          }
                        });
                        const applyMedia = element => {
                          if (!(element instanceof HTMLMediaElement)) return;
                          if (!state.media.has(element)) state.media.set(element, descriptor.get.call(element));
                          descriptor.set.call(element, state.media.get(element) * state.gain);
                        };
                        const scan = root => {
                          if (root instanceof HTMLMediaElement) applyMedia(root);
                          if (root && root.querySelectorAll) root.querySelectorAll('audio,video').forEach(applyMedia);
                        };
                        scan(document);
                        document.addEventListener('play', event => scan(event.target), true);
                        new MutationObserver(records => records.forEach(record =>
                          record.addedNodes.forEach(node => scan(node))
                        )).observe(document.documentElement, { childList: true, subtree: true });
                      }
                    }
                    if (window.AudioNode) {
                      const originalConnect = AudioNode.prototype.connect;
                      AudioNode.prototype.connect = function(destination, ...args) {
                        if (destination === this.context.destination && !this.__enoughVisualsGainNode) {
                          const node = this.context.createGain();
                          node.gain.value = state.gain;
                          this.__enoughVisualsGainNode = node;
                          state.webGains.add(node);
                          originalConnect.call(this, node);
                          return originalConnect.call(node, destination);
                        }
                        return originalConnect.call(this, destination, ...args);
                      };
                    }
                    window.__enoughVisualsSpatialAudio = state;
                  }
                  const state = window.__enoughVisualsSpatialAudio;
                  state.gain = gain;
                  const proto = window.HTMLMediaElement && HTMLMediaElement.prototype;
                  if (proto) {
                    const descriptor = Object.getOwnPropertyDescriptor(proto, 'volume');
                    if (descriptor && descriptor.set) {
                      document.querySelectorAll('audio,video').forEach(element => {
                        if (!state.media.has(element)) state.media.set(element, descriptor.get.call(element));
                        descriptor.set.call(element, state.media.get(element) * gain);
                      });
                    }
                  }
                  state.webGains.forEach(node => {
                    try { node.gain.setTargetAtTime(gain, node.context.currentTime, 0.035); }
                    catch (_) { node.gain.value = gain; }
                  });
                })();
                """.replace("VALUE", value);
        executeJavaScript(browser, script);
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
