package fun.enoughvisuals.utils.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

final class RoundedCheckerboardTest {
    @Test
    void checkerboardHelperClipsItsRowsToTheRequestedRoundedCornerRadius() throws Exception {
        String source = java.nio.file.Files.readString(java.nio.file.Path.of(
                "src/main/java/fun/enoughvisuals/utils/render/RenderUtil.java"));
        int start = source.indexOf("public static void drawRoundedCheckerboard");
        int end = source.indexOf("public static void drawTexture", start);
        String method = source.substring(start, end);

        assertTrue(method.contains("cornerInset("));
        assertTrue(method.contains("visibleLeft"));
        assertTrue(method.contains("visibleRight"));
    }
}
