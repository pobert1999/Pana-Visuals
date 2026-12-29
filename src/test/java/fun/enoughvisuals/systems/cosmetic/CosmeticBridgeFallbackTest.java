package fun.enoughvisuals.systems.cosmetic;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/** Regression test for 26.3, where the legacy 1.21.4 cosmetic renderer is intentionally omitted. */
final class CosmeticBridgeFallbackTest {
    @Test
    void optionalCosmeticHooksAreSafeWhenTheRuntimeIsNotBundled() {
        assumeFalse(CosmeticBridge.available(),
                "The fallback path is only applicable when the optional runtime is absent");

        UUID player = UUID.randomUUID();
        assertDoesNotThrow(() -> {
            CosmeticBridge.setPreviewAlpha(1.0f);
            CosmeticBridge.setPreviewHideVanillaModel(false);
            CosmeticBridge.bindPreviewEntity(player, new Object());
            CosmeticBridge.unbindPreviewEntity(player, new Object());
            CosmeticBridge.drawPreviewEntity(null, null, 0f, 0f, 1f, 0f, 0f);
            CosmeticBridge.equipPreview(player, List.of());
            CosmeticBridge.equipRemote(player, List.of());
            CosmeticBridge.clearRemote(player);
            CosmeticBridge.reload();
            CosmeticBridge.unequip();
        });
        assertFalse(CosmeticBridge.previewReady(player));
        assertFalse(CosmeticBridge.hasRenderReadyAvatar(new Object()));
    }
}
