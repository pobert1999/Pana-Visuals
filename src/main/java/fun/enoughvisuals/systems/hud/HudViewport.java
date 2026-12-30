package fun.enoughvisuals.systems.hud;

/**
 * Resolution-independent HUD placement helpers.
 *
 * <p>Positions are normalized against the available travel of an element
 * rather than against the raw screen size. That preserves exact left/right
 * and top/bottom anchoring without changing the element's visual size.</p>
 */
public final class HudViewport {

    private HudViewport() {
    }

    public static float normalizedPosition(float position, float elementSize, float viewportSize) {
        float travel = travel(elementSize, viewportSize);
        if (travel <= 0.001f || !Float.isFinite(position)) return 0f;
        return clamp01(position / travel);
    }

    public static float positionFromNormalized(float normalized, float elementSize, float viewportSize) {
        if (!Float.isFinite(normalized)) normalized = 0f;
        return travel(elementSize, viewportSize) * clamp01(normalized);
    }

    public static float remap(float position, float elementSize, float oldViewportSize, float newViewportSize) {
        return positionFromNormalized(
                normalizedPosition(position, elementSize, oldViewportSize),
                elementSize,
                newViewportSize
        );
    }

    /**
     * Reduces a requested uniform scale only when content cannot fit inside a
     * viewport. The returned scale never exceeds the user's requested scale.
     */
    public static float fitScale(float requestedScale, float contentSize,
                                 float viewportSize, float inset) {
        if (!Float.isFinite(viewportSize) || viewportSize <= 0f) return 0f;

        float safeScale = Float.isFinite(requestedScale) ? Math.max(0f, requestedScale) : 0f;
        float safeContentSize = Float.isFinite(contentSize) ? Math.max(0f, contentSize) : 0f;
        if (safeContentSize <= 0.001f) return safeScale;

        float safeInset = Math.max(0f, Float.isFinite(inset) ? inset : 0f);
        float available = Math.max(0f, viewportSize - safeInset * 2f);
        return Math.min(safeScale, available / safeContentSize);
    }

    /**
     * Keeps a HUD element inside a viewport with a logical-pixel inset.
     * Oversized elements are anchored to the leading edge because no valid
     * trailing-edge position exists until the element is reduced in size.
     */
    public static float clampPosition(float position, float elementSize,
                                      float viewportSize, float inset) {
        if (!Float.isFinite(viewportSize) || viewportSize <= 0f) return 0f;

        float safeViewport = Math.max(0f, viewportSize);
        float safeInset = Math.min(Math.max(0f, Float.isFinite(inset) ? inset : 0f),
                safeViewport * 0.5f);
        float safeElementSize = Float.isFinite(elementSize)
                ? Math.max(0f, elementSize) : 0f;
        float maxPosition = Math.max(safeInset,
                safeViewport - safeElementSize - safeInset);
        float safePosition = Float.isFinite(position) ? position : safeInset;
        return Math.max(safeInset, Math.min(maxPosition, safePosition));
    }

    private static float travel(float elementSize, float viewportSize) {
        if (!Float.isFinite(elementSize) || !Float.isFinite(viewportSize)) return 0f;
        return Math.max(0f, viewportSize - Math.max(0f, elementSize));
    }

    private static float clamp01(float value) {
        return Math.max(0f, Math.min(1f, value));
    }
}
