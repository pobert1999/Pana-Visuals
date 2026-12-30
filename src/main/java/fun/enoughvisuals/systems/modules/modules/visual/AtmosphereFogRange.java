package fun.enoughvisuals.systems.modules.modules.visual;

/**
 * Constrains the atmosphere to Minecraft's existing fog range.
 *
 * <p>The cosmetic atmosphere may begin fogging earlier and shorten visibility,
 * but it must never extend the dimension's original fog end distance.</p>
 */
public final class AtmosphereFogRange {
    private AtmosphereFogRange() {
    }

    public static Range constrain(float vanillaStart, float vanillaEnd,
                                  float density, float softness) {
        float safeEnd = !Float.isNaN(vanillaEnd) && vanillaEnd >= 1.0f ? vanillaEnd : 1.0f;
        float safeStart = !Float.isNaN(vanillaStart) ? Math.max(0.0f, vanillaStart) : 0.0f;
        safeStart = Math.min(safeStart, safeEnd - 1.0f);

        float safeDensity = clamp(density, 0.05f, 0.8f);
        float safeSoftness = clamp(softness, 0.0f, 1.0f);
        float requestedEnd = 150.0f - safeDensity * 70.0f;
        float end = Math.max(1.0f, Math.min(safeEnd, requestedEnd));

        float requestedStart = end * (0.48f + safeSoftness * 0.34f);
        float start = Math.max(0.0f, Math.min(safeStart, requestedStart));
        start = Math.min(start, end - 1.0f);
        return new Range(start, end);
    }

    private static float clamp(float value, float min, float max) {
        if (!Float.isFinite(value)) return min;
        return Math.max(min, Math.min(max, value));
    }

    public record Range(float start, float end) {
    }
}
