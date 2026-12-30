package fun.enoughvisuals.ui.mainmenu;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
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
}
