package fun.enoughvisuals.systems.hud;

/** Frame-rate independent springs used by the HUD layout engine. */
public final class HudMotion {
    private HudMotion() {
    }

    public static final class Spring {
        private float value;
        private float velocity;
        private boolean initialized;

        public Spring() {
        }

        public Spring(float initial) {
            set(initial);
        }

        public float step(float target, float frameDelta) {
            if (!Float.isFinite(target) || !Float.isFinite(frameDelta)) return value;
            if (!initialized) set(target);

            float dt = Math.max(0.05f, Math.min(3f, frameDelta));
            float stiffness = 0.19f;
            float damping = (float) Math.pow(0.66f, dt);
            float nextVelocity = (velocity + (target - value) * stiffness * dt) * damping;
            float nextValue = value + nextVelocity * dt;
            if (!Float.isFinite(nextVelocity) || !Float.isFinite(nextValue)) {
                set(target);
                return value;
            }

            velocity = nextVelocity;
            value = nextValue;
            if (Math.abs(target - value) < 0.001f && Math.abs(velocity) < 0.001f) {
                value = target;
                velocity = 0f;
            }
            return value;
        }

        public void set(float newValue) {
            if (!Float.isFinite(newValue)) {
                velocity = 0f;
                if (!initialized) {
                    value = 0f;
                    initialized = true;
                }
                return;
            }
            value = newValue;
            velocity = 0f;
            initialized = true;
        }

        public float value() {
            return value;
        }
    }

    public static float damp(float current, float target, float response, float frameDelta) {
        if (!Float.isFinite(target)) return Float.isFinite(current) ? current : 0f;
        if (!Float.isFinite(current)) current = target;
        if (!Float.isFinite(frameDelta)) return current;
        if (!Float.isFinite(response)) return current;

        float dt = Math.max(0f, Math.min(4f, frameDelta));
        float safeResponse = Math.max(0.001f, Math.min(0.999f, response));
        float factor = 1f - (float) Math.pow(1f - safeResponse, dt);
        float next = current + (target - current) * factor;
        return Float.isFinite(next) ? next : current;
    }
}
