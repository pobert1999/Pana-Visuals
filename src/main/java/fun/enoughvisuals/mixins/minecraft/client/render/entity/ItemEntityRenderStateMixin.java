package fun.enoughvisuals.mixins.minecraft.client.render.entity;

import fun.enoughvisuals.utils.render.ItemEntityPhysicsRenderStateAccess;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Stores the entity's simulated velocity on the per-frame extracted render state. */
@Mixin(ItemEntityRenderState.class)
public abstract class ItemEntityRenderStateMixin implements ItemEntityPhysicsRenderStateAccess {
    @Unique private float enoughvisuals$velocityX;
    @Unique private float enoughvisuals$velocityY;
    @Unique private float enoughvisuals$velocityZ;

    @Override
    public void enoughvisuals$setVelocity(float x, float y, float z) {
        enoughvisuals$velocityX = x;
        enoughvisuals$velocityY = y;
        enoughvisuals$velocityZ = z;
    }

    @Override public float enoughvisuals$getVelocityX() { return enoughvisuals$velocityX; }
    @Override public float enoughvisuals$getVelocityY() { return enoughvisuals$velocityY; }
    @Override public float enoughvisuals$getVelocityZ() { return enoughvisuals$velocityZ; }
}
