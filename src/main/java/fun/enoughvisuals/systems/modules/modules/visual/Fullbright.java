package fun.enoughvisuals.systems.modules.modules.visual;

import fun.enoughvisuals.systems.modules.Module;
import fun.enoughvisuals.systems.modules.api.Category;
import fun.enoughvisuals.systems.modules.api.Register;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

@Register(name="Fullbright", id="fullbright", description="Ночное зрение", category = Category.VISUAL)
public class Fullbright extends Module {
    private static final int EFFECT_DURATION_TICKS = 20;
    private boolean addedNightVision;

    @Override
    public void onTick() {
        if (!isInGame()) return;

        MobEffectInstance current = mc.player.getEffect(MobEffects.NIGHT_VISION);
        if (current != null) {
            // A longer, stronger or infinite effect belongs to the game/server,
            // not to this short client-side Fullbright refresh.
            if (addedNightVision && !shouldRemoveModuleEffect(
                    true, current.getDuration(), current.getAmplifier(), current.isInfiniteDuration())) {
                addedNightVision = false;
            }
            return;
        }

        mc.player.addEffect(new MobEffectInstance(
                MobEffects.NIGHT_VISION, EFFECT_DURATION_TICKS, 0, false, false, false));
        addedNightVision = mc.player.hasEffect(MobEffects.NIGHT_VISION);
    }

    @Override
    public void onDisable() {
        if (mc.player != null) {
            MobEffectInstance current = mc.player.getEffect(MobEffects.NIGHT_VISION);
            if (current != null && shouldRemoveModuleEffect(
                    addedNightVision, current.getDuration(), current.getAmplifier(), current.isInfiniteDuration())) {
                mc.player.removeEffect(MobEffects.NIGHT_VISION);
            }
        }
        addedNightVision = false;
    }

    static boolean shouldRemoveModuleEffect(
            boolean addedByModule, int duration, int amplifier, boolean infinite) {
        return addedByModule && !infinite
                && duration >= 0 && duration <= EFFECT_DURATION_TICKS
                && amplifier == 0;
    }
}
