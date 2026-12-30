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
 * Crosshair-only jump-critical trigger for singleplayer and explicitly
 * permitted servers. A jump must be requested on the ground, observed on
 * ascent, and then enter the descending critical-hit window.
 */
@Register(
        name = "TriggerBot",
        id = "trigger_bot",
        description = "Атакует выбранную прицелом цель только в критическое окно после прыжка",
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

    private boolean jumpRequested;
    private boolean jumpStarted;

    @Override
    public void onTick() {
        if (mc.player == null || mc.options == null || mc.level == null) {
            resetJumpState();
            return;
        }
        if (!CombatAutomationGuard.canRun(allowMultiplayer)) {
            resetJumpState();
            return;
        }
        if (pauseWhileUsingItem.get() && mc.player.isUsingItem()) return;

        if (mc.player.onGround()) {
            // A fall from a ledge must not arm the trigger. Require a jump
            // input while grounded, then observe an actual upward launch.
            jumpRequested = mc.options.keyJump.isDown();
            jumpStarted = false;
            return;
        }

        if (!jumpStarted && jumpRequested && mc.player.getDeltaMovement().y > 0.003) {
            jumpStarted = true;
            jumpRequested = false;
        }
        if (!jumpStarted) return;

        // Only the descending portion of the jump can produce a vanilla crit.
        if (mc.player.getDeltaMovement().y >= -0.003
                || mc.player.fallDistance <= 0.0f
                || mc.player.isPassenger()
                || mc.player.onClimbable()
                || mc.player.isInWater()
                || mc.player.isInLava()
                || mc.player.getAbilities().flying
                || mc.player.isSprinting()) {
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

    private void resetJumpState() {
        jumpRequested = false;
        jumpStarted = false;
    }

    @Override
    protected void onDisable() {
        resetJumpState();
    }
}
