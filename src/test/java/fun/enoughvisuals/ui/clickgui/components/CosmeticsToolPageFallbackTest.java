package fun.enoughvisuals.ui.clickgui.components;

import fun.enoughvisuals.systems.cosmetic.CosmeticBridge;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/** Verifies closing the 26.3 cosmetic page is safe without the legacy renderer. */
final class CosmeticsToolPageFallbackTest {
    @Test
    void closingCosmeticsPageDoesNotRequireTheOptionalRuntime() {
        assumeFalse(CosmeticBridge.available(),
                "The fallback path is only applicable when the optional runtime is absent");

        CosmeticsToolPage page = new CosmeticsToolPage();
        assertDoesNotThrow(page::deactivate);
    }
}
