package fun.enoughvisuals.mixins.minecraft.client.render;

import fun.enoughvisuals.systems.modules.modules.visual.HitColor;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.client.resources.model.EquipmentAsset;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.world.item.ItemStack;
import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Applies Hit Color to deferred armor model submissions, separately from the body model. */
@Mixin(EquipmentLayerRenderer.class)
public abstract class LivingEntityEquipmentHitColorMixin {
    @Unique
    private boolean enough$armorEntityHurt;

    @Inject(method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V",
            at = @At("HEAD"))
    private void enough$captureArmorHurt(
            EquipmentClientInfo.LayerType layerType,
            ResourceKey<EquipmentAsset> assetId,
            Model<?> model,
            Object state,
            ItemStack stack,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            int lightCoords,
            Identifier playerTextureOverride,
            int outlineColor,
            int order,
            CallbackInfo ci) {
        enough$armorEntityHurt = state instanceof LivingEntityRenderState living && living.hasRedOverlay;
    }

    @ModifyArg(
            method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/OrderedSubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IIILnet/minecraft/client/renderer/texture/UvMapping;I)V"
            ),
            index = 6,
            require = 0)
    private int enough$applyArmorHitTint(int tintedColor) {
        HitColor module = HitColor.active();
        return module != null && module.shouldColorArmor() && enough$armorEntityHurt
                ? module.getHitColor() : tintedColor;
    }

    @Inject(method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V",
            at = @At("RETURN"))
    private void enough$clearArmorHurt(
            EquipmentClientInfo.LayerType layerType,
            ResourceKey<EquipmentAsset> assetId,
            Model<?> model,
            Object state,
            ItemStack stack,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            int lightCoords,
            Identifier playerTextureOverride,
            int outlineColor,
            int order,
            CallbackInfo ci) {
        enough$armorEntityHurt = false;
    }
}
