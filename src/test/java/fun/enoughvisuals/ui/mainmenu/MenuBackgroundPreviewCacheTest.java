package fun.enoughvisuals.ui.mainmenu;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class MenuBackgroundPreviewCacheTest {
    @Test
    void acceptsOnlySuccessfulNonEmptyResponsesWithinTheByteLimit() {
        assertTrue(MenuBackgroundPreviewCache.isAcceptedResponse(200, 1));
        assertTrue(MenuBackgroundPreviewCache.isAcceptedResponse(206, MenuBackgroundPreviewCache.MAX_BYTES));
        assertFalse(MenuBackgroundPreviewCache.isAcceptedResponse(199, 100));
        assertFalse(MenuBackgroundPreviewCache.isAcceptedResponse(300, 100));
        assertFalse(MenuBackgroundPreviewCache.isAcceptedResponse(404, 100));
        assertFalse(MenuBackgroundPreviewCache.isAcceptedResponse(200, 0));
        assertFalse(MenuBackgroundPreviewCache.isAcceptedResponse(200, MenuBackgroundPreviewCache.MAX_BYTES + 1));
    }

    @Test
    void readsAResponseAtTheExactByteLimit() throws IOException {
        ByteArrayInputStream body = new ByteArrayInputStream(new byte[MenuBackgroundPreviewCache.MAX_BYTES]);

        byte[] bytes = MenuBackgroundPreviewCache.readPreviewBody(body);

        assertEquals(MenuBackgroundPreviewCache.MAX_BYTES, bytes.length);
        assertEquals(0, body.available());
    }

    @Test
    void stopsReadingAfterOneByteBeyondTheByteLimit() {
        ByteArrayInputStream body = new ByteArrayInputStream(new byte[MenuBackgroundPreviewCache.MAX_BYTES + 64]);

        assertThrows(IOException.class, () -> MenuBackgroundPreviewCache.readPreviewBody(body));

        assertEquals(63, body.available());
    }
}
