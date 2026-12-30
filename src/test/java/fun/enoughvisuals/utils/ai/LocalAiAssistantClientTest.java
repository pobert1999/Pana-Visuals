package fun.enoughvisuals.utils.ai;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LocalAiAssistantClientTest {
    @Test
    void appendsOpenAiChatPathToOllamaBaseUrl() {
        assertEquals("http://127.0.0.1:11434/v1/chat/completions",
                LocalAiAssistantClient.normalizeEndpoint("http://127.0.0.1:11434").toString());
    }

    @Test
    void preservesExplicitChatCompletionsPath() {
        assertEquals("http://localhost:1234/v1/chat/completions",
                LocalAiAssistantClient.normalizeEndpoint("http://localhost:1234/v1/chat/completions").toString());
    }

    @Test
    void acceptsIpv6Loopback() {
        assertEquals("http://[::1]:11434/v1/chat/completions",
                LocalAiAssistantClient.normalizeEndpoint("http://[::1]:11434").toString());
    }

    @Test
    void rejectsRemoteHosts() {
        assertThrows(IllegalArgumentException.class,
                () -> LocalAiAssistantClient.normalizeEndpoint("https://example.com/v1"));
        assertThrows(IllegalArgumentException.class,
                () -> LocalAiAssistantClient.normalizeEndpoint("http://192.168.1.20:11434"));
    }

    @Test
    void rejectsCredentialsAndNonHttpSchemes() {
        assertThrows(IllegalArgumentException.class,
                () -> LocalAiAssistantClient.normalizeEndpoint("file:///etc/passwd"));
        assertThrows(IllegalArgumentException.class,
                () -> LocalAiAssistantClient.normalizeEndpoint("http://user:pass@127.0.0.1:11434"));
    }
}
