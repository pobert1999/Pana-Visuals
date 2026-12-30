package fun.enoughvisuals.systems.modules.modules.visual;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class ItemLightCacheTest {

    @Test
    void cacheIsReusedUntilTheRefreshWindowExpires() {
        assertFalse(ItemLight.shouldRefreshClusters(119_999_999L, false));
        assertTrue(ItemLight.shouldRefreshClusters(120_000_000L, false));
    }

    @Test
    void worldViewAndFilterChangesForceAnImmediateRefresh() {
        assertTrue(ItemLight.shouldRefreshClusters(1L, true));
        assertTrue(ItemLight.shouldRefreshClusters(-1L, false));
    }
}
