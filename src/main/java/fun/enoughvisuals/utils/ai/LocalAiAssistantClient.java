package fun.enoughvisuals.utils.ai;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.BiConsumer;

/** OpenAI-compatible client for local Ollama / LM Studio servers. */
public final class LocalAiAssistantClient {
    private static final String SYSTEM_PROMPT =
            "Ты локальный помощник внутри Minecraft-мода EnoughVisuals 2.6 для Minecraft 26.3. "
            + "Отвечай по-русски, кратко и по делу. Не утверждай, что видишь игровой мир, сервер, "
            + "инвентарь или состояние клиента: эти данные тебе не передаются. Не проси и не отправляй "
            + "пароли, токены или персональные данные. Верни ровно один JSON-объект без Markdown. "
            + "Обычный ответ: {\"kind\":\"message\",\"message\":\"текст\"}. "
            + "Для подбора визуального стиля: {\"kind\":\"theme\",\"message\":\"описание\","
            + "\"theme\":{\"glass_iridescence\":0,\"liquid_metal\":0,\"glass_transparency\":82,"
            + "\"glass_depth\":50,\"click_gui_radius\":14,\"glass_screens\":true,"
            + "\"glass_tooltips\":true,\"container_slot_frames\":true,"
            + "\"container_glass_background\":true,\"container_opacity\":90}}. "
            + "В theme используй только эти поля; числа: glass_iridescence 0..100, liquid_metal 0..100, "
            + "glass_transparency 55..96, glass_depth 0..100, click_gui_radius 3..28, "
            + "container_opacity 45..100. Не добавляй команды, код, URL, файловые операции, "
            + "запуск процессов или изменение игровых механик.";

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "EnoughVisuals-LocalAI");
        thread.setDaemon(true);
        return thread;
    });

    private LocalAiAssistantClient() {
    }

    public record Turn(String role, String content) {
    }

    public static URI normalizeEndpoint(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Укажи адрес Ollama или LM Studio.");
        }
        final URI input;
        try {
            input = URI.create(raw.trim());
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Адрес локальной модели указан неверно.");
        }

        String scheme = input.getScheme();
        String host = input.getHost();
        if (host != null) host = host.replace("[", "").replace("]", "");
        boolean loopback = "localhost".equalsIgnoreCase(host)
                || "127.0.0.1".equals(host)
                || "::1".equals(host);

        if (!"http".equalsIgnoreCase(scheme) || !loopback
                || input.getUserInfo() != null
                || input.getQuery() != null
                || input.getFragment() != null) {
            throw new IllegalArgumentException(
                    "Разрешён только HTTP-адрес локальной модели на localhost / 127.0.0.1.");
        }

        String path = input.getPath() == null ? "" : input.getPath();
        while (path.endsWith("/") && !path.isEmpty()) path = path.substring(0, path.length() - 1);
        if (!path.endsWith("/v1/chat/completions")) {
            path += path.endsWith("/v1") ? "/chat/completions" : "/v1/chat/completions";
        }
        try {
            return new URI("http", null, host, input.getPort(), path, null, null);
        } catch (Exception exception) {
            throw new IllegalArgumentException("Не удалось разобрать адрес локальной модели.");
        }
    }

    public static void ask(String endpoint, String model, List<Turn> history,
                           BiConsumer<String, Throwable> completion) {
        URI uri = normalizeEndpoint(endpoint);
        if (model == null || model.isBlank()) {
            throw new IllegalArgumentException("Укажи имя установленной модели.");
        }
        List<Turn> safeHistory = history == null ? List.of() : List.copyOf(history);
        CompletableFuture.supplyAsync(() -> {
            try {
                return request(uri, model.trim(), safeHistory);
            } catch (Exception exception) {
                throw new java.util.concurrent.CompletionException(exception);
            }
        }, EXECUTOR).whenComplete((answer, failure) -> {
            Minecraft client = Minecraft.getInstance();
            Runnable deliver = () -> completion.accept(answer, unwrap(failure));
            if (client != null) client.execute(deliver);
            else deliver.run();
        });
    }

    private static String request(URI endpoint, String model, List<Turn> history) throws Exception {
        JsonObject payload = new JsonObject();
        payload.addProperty("model", model);
        payload.addProperty("temperature", 0.35);
        payload.addProperty("max_tokens", 900);

        JsonArray messages = new JsonArray();
        JsonObject system = new JsonObject();
        system.addProperty("role", "system");
        system.addProperty("content", SYSTEM_PROMPT);
        messages.add(system);
        int start = Math.max(0, history.size() - 12);
        for (int i = start; i < history.size(); i++) {
            Turn turn = history.get(i);
            if (turn == null || turn.content() == null) continue;
            JsonObject message = new JsonObject();
            message.addProperty("role", "assistant".equals(turn.role()) ? "assistant" : "user");
            message.addProperty("content", turn.content());
            messages.add(message);
        }
        payload.add("messages", messages);

        HttpRequest request = HttpRequest.newBuilder(endpoint)
                .timeout(Duration.ofSeconds(90))
                .header("Content-Type", "application/json; charset=utf-8")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload.toString()))
                .build();
        HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        String body = response.body() == null ? "" : response.body();

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            String detail = body.length() > 350 ? body.substring(0, 350) : body;
            throw new IllegalStateException("Локальная модель ответила HTTP " + response.statusCode()
                    + (detail.isBlank() ? "" : ": " + detail));
        }
        if (body.length() > 1_000_000) {
            throw new IllegalStateException("Ответ локальной модели слишком большой.");
        }

        JsonObject root = JsonParser.parseString(body).getAsJsonObject();
        JsonArray choices = root.getAsJsonArray("choices");
        if (choices == null || choices.isEmpty()) {
            throw new IllegalStateException("В ответе локальной модели нет choices.");
        }
        JsonObject message = choices.get(0).getAsJsonObject().getAsJsonObject("message");
        if (message == null) throw new IllegalStateException("В ответе нет message.");
        String text = extractContent(message.get("content"));
        if (text.isBlank()) throw new IllegalStateException("Локальная модель вернула пустой ответ.");
        return text;
    }

    private static String extractContent(JsonElement content) {
        if (content == null || content.isJsonNull()) return "";
        if (content.isJsonPrimitive()) return content.getAsString();
        if (!content.isJsonArray()) return "";
        StringBuilder result = new StringBuilder();
        for (JsonElement part : content.getAsJsonArray()) {
            if (part != null && part.isJsonObject()) {
                JsonElement text = part.getAsJsonObject().get("text");
                if (text != null && text.isJsonPrimitive()) {
                    if (result.length() > 0) result.append('\n');
                    result.append(text.getAsString());
                }
            }
        }
        return result.toString();
    }

    private static Throwable unwrap(Throwable failure) {
        if (failure instanceof java.util.concurrent.CompletionException && failure.getCause() != null) {
            return failure.getCause();
        }
        return failure;
    }
}
