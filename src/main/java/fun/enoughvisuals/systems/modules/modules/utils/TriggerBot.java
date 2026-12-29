package fun.enoughvisuals.systems.modules.modules.utils;

import fun.enoughvisuals.systems.modules.Module;
import fun.enoughvisuals.systems.modules.api.Category;
import fun.enoughvisuals.systems.modules.api.Register;
import fun.enoughvisuals.systems.modules.settings.BooleanSetting;
import fun.enoughvisuals.systems.modules.settings.SliderSetting;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

/**
 * Crosshair-only critical trigger for local practice and permitted servers.
 * It waits until the player is airborne and descending before using the
 * ordinary attack method; it does not alter rotations, reach or packets.
 */
@Register(
        name = "TriggerBot",
        id = "trigger_bot",
        description = "Атакует выбранную прицелом цель только критическим ударом в прыжке",
        category = Category.UTILS
)
public final class TriggerBot extends Module {
    private final SliderSetting range = add(new SliderSetting(
            "Дальность", "range", "Не превышает обычную дальность взаимодействия",
            3.0, 2.0, 4.5, 0.1, "b"
    ));
    private final BooleanSetting playersOnly = add(new BooleanSetting(
            "Только игроки", "players_only", "Игнорировать мобов", false
    ));
    private final BooleanSetting pauseWhileUsingItem = add(new BooleanSetting(
            "Пауза при использовании", "pause_while_using_item",
            "Не атаковать во время еды, питья или блокирования", true
    ));
    private final BooleanSetting allowMultiplayer = add(new BooleanSetting(
            "Разрешить мультиплеер", "allow_multiplayer",
            "Разрешать автоматизацию только на серверах, где она согласована с администрацией", false
    ));

    @Override
    public void onTick() {
        if (!CombatAutomationGuard.canRun(allowMultiplayer)) return;
        if (pauseWhileUsingItem.get() && mc.player.isUsingItem()) return;

        // Only jump-critical windows: never attack while grounded, climbing,
        // swimming, riding, flying, in lava/water, or while moving upward.
        if (mc.player.onGround()
                || mc.player.isPassenger()
                || mc.player.onClimbable()
                || mc.player.isInWater()
                || mc.player.isInLava()
                || mc.player.getAbilities().flying
                || mc.player.getDeltaMovement().y >= -0.003) {
            return;
        }

        if (!(mc.hitResult instanceof EntityHitResult hit)
                || !(hit.getEntity() instanceof LivingEntity target)) {
            return;
        }
        if (!target.isAlive() || target.isRemoved() || target.isInvisible()
                || target.isSpectator() || target == mc.player
                || !mc.player.hasLineOfSight(target)) {
            return;
        }
        if (playersOnly.get() && !(target instanceof Player)) return;
        if (target instanceof Player player && (player.isCreative() || player.isSpectator())) return;

        double reach = Math.min(range.get().doubleValue(), CombatAutomationGuard.vanillaReach());
        if (mc.player.distanceToSqr(target) > reach * reach) return;
        if (mc.player.getAttackStrengthScale(0.5F) < 1.0F) return;

        mc.gameMode.attack(mc.player, target);
        mc.player.swing(InteractionHand.MAIN_HAND, mc.player.getMainHandItem().getAttackAnimation(), false);
    }
}
