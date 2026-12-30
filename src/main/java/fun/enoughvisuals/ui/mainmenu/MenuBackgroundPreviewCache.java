package fun.enoughvisuals.ui.mainmenu;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Flow;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/** Small, lazy thumbnails. Full-resolution files are never fetched here. */
public final class MenuBackgroundPreviewCache {
    public static final int WIDTH = 360;
    public static final int HEIGHT = 203;
    static final int MAX_BYTES = 512 * 1024;
    private static final long RETRY_BACKOFF_MS = 15_000L;
    private static final String RESIZER = "https://wsrv.nl/?w=" + WIDTH + "&h=" + HEIGHT
            + "&fit=cover&output=png&q=78&url=";
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NORMAL).build();
    private static final Map<MenuBackgroundManager.Entry, Identifier> TEXTURES = new ConcurrentHashMap<>();
    private static final Set<MenuBackgroundManager.Entry> REQUESTED = ConcurrentHashMap.newKeySet();
    private static final Map<MenuBackgroundManager.Entry, Long> RETRY_AFTER = new ConcurrentHashMap<>();

    private MenuBackgroundPreviewCache() {}

    private static final class LinearDynamicTexture extends DynamicTexture {
        private LinearDynamicTexture(String label, NativeImage image) {
            super(() -> label, image);
            this.sampler = RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR);
        }
    }

    public static Identifier texture(MenuBackgroundManager.Entry entry) {
        if (entry == MenuBackgroundManager.DEFAULT) return MenuBackgroundManager.DEFAULT_TEXTURE;
        return TEXTURES.get(entry);
    }

    public static void request(Minecraft client, MenuBackgroundManager.Entry entry) {
        if (client == null || entry == MenuBackgroundManager.DEFAULT) return;
        if (System.currentTimeMillis() < RETRY_AFTER.getOrDefault(entry, 0L) || !REQUESTED.add(entry)) return;
        CompletableFuture.runAsync(() -> load(client, entry));
    }

    private static void load(Minecraft client, MenuBackgroundManager.Entry entry) {
        try {
            Path cache = client.gameDirectory.toPath().resolve("enoughvisuals")
                    .resolve("backgrounds").resolve("previews").resolve(entry.id() + ".png");
            byte[] bytes;
            if (Files.isRegularFile(cache) && Files.size(cache) > 0 && Files.size(cache) <= MAX_BYTES) {
                bytes = Files.readAllBytes(cache);
            } else {
                String source = URLEncoder.encode(entry.url(), StandardCharsets.UTF_8);
                HttpRequest request = HttpRequest.newBuilder(URI.create(RESIZER + source))
                        .timeout(Duration.ofSeconds(20)).header("User-Agent", "EnoughVisuals").GET().build();
                HttpResponse<byte[]> response = HTTP.send(request,
                        info -> newPreviewBodySubscriber());
                bytes = response.body();
                if (!isAcceptedResponse(response.statusCode(), bytes.length)) {
                    throw new IllegalStateException("Preview response rejected");
                }
                Files.createDirectories(cache.getParent());
                Files.write(cache, bytes);
            }
            NativeImage image = NativeImage.read(new java.io.ByteArrayInputStream(bytes));
            client.execute(() -> register(client, entry, image));
        } catch (Exception ignored) {
            markFailed(entry);
        }
    }

    private static void register(Minecraft client, MenuBackgroundManager.Entry entry, NativeImage image) {
        try {
            Identifier id = Identifier.fromNamespaceAndPath("enough", "mainmenu/preview_" + entry.id().replace('-', '_'));
            DynamicTexture texture = new DynamicTexture(() -> "EnoughVisuals menu background preview " + entry.id(), image);
            client.getTextureManager().register(id, texture);
            TEXTURES.put(entry, id);
            RETRY_AFTER.remove(entry);
        } catch (Exception ex) {
            image.close();
            markFailed(entry);
        }
    }

    static HttpResponse.BodySubscriber<byte[]> newPreviewBodySubscriber() {
        return new PreviewBodySubscriber();
    }

    private static final class PreviewBodySubscriber implements HttpResponse.BodySubscriber<byte[]> {
        private final CompletableFuture<byte[]> body = new CompletableFuture<>();
        private final byte[] buffer = new byte[MAX_BYTES + 1];
        private Flow.Subscription subscription;
        private int size;

        @Override
        public CompletionStage<byte[]> getBody() {
            return body;
        }

        @Override
        public void onSubscribe(Flow.Subscription subscription) {
            if (this.subscription != null) {
                subscription.cancel();
                return;
            }
            this.subscription = subscription;
            subscription.request(1);
        }

        @Override
        public void onNext(List<ByteBuffer> chunks) {
            if (body.isDone()) return;
            for (ByteBuffer chunk : chunks) {
                int copyLength = Math.min(chunk.remaining(), buffer.length - size);
                chunk.get(buffer, size, copyLength);
                size += copyLength;
                if (chunk.hasRemaining() || size > MAX_BYTES) {
                    subscription.cancel();
                    body.completeExceptionally(new IOException("Preview response exceeds the byte limit"));
                    return;
                }
            }
            subscription.request(1);
        }

        @Override
        public void onError(Throwable error) {
            body.completeExceptionally(error);
        }

        @Override
        public void onComplete() {
            body.complete(Arrays.copyOf(buffer, size));
        }
    }

    static boolean isAcceptedResponse(int statusCode, int bodyLength) {
        return statusCode >= 200 && statusCode < 300
                && bodyLength > 0 && bodyLength <= MAX_BYTES;
    }

    private static void markFailed(MenuBackgroundManager.Entry entry) {
        REQUESTED.remove(entry);
        RETRY_AFTER.put(entry, System.currentTimeMillis() + RETRY_BACKOFF_MS);
    }
}
