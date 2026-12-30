package fun.enoughvisuals.utils.render;

/** Per-extraction motion snapshot used by the dropped-item render transform. */
public interface ItemEntityPhysicsRenderStateAccess {
    void enoughvisuals$setVelocity(float x, float y, float z);
    float enoughvisuals$getVelocityX();
    float enoughvisuals$getVelocityY();
    float enoughvisuals$getVelocityZ();
}
