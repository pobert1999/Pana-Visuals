package fun.enoughvisuals.systems.modules.modules.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fun.enoughvisuals.systems.modules.Module;
import fun.enoughvisuals.systems.modules.api.Category;
import fun.enoughvisuals.systems.modules.api.Register;
import fun.enoughvisuals.systems.modules.settings.ModeSetting;
import fun.enoughvisuals.systems.modules.settings.SliderSetting;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;

@Register(name = "SwingAnimation", id = "swing_animation", description = "Плавные анимации руки", category = Category.VISUAL)
public final class SwingAnimation extends Module {
    public static SwingAnimation INSTANCE;
    public final ModeSetting mode=add(new ModeSetting("Анимация","mode","","Smooth","Smooth","Swipe","Swipe back","SwipeD","Down","Spin","Off"));
    public final SliderSetting speed=add(new SliderSetting("Скорость анимации","speed","",1.0,.1,3.0,.1));
    public final SliderSetting animationSize=add(new SliderSetting("Размер анимации","animation_size","",3.7,1.0,10.0,.1));
    public final SliderSetting lift=add(new SliderSetting("Высота руки","lift","Подъём относительно штатного положения предмета",0.16,-0.10,0.40,0.01));
    public SwingAnimation(){INSTANCE=this;animationSize.visibleWhen(()->!mode.is("Off"));}
    public boolean shouldApplyAnimation(ItemStack stack){if(mode.is("Off")||stack==null||stack.isEmpty())return false;
        if(stack.is(Items.FILLED_MAP)||stack.is(Items.BOW)||stack.is(Items.CROSSBOW)||stack.is(Items.TRIDENT))return false;
        ItemUseAnimation action=stack.getItem().getUseAnimation(stack);return action!=ItemUseAnimation.EAT&&action!=ItemUseAnimation.DRINK;}
    public float getSpeedMultiplier(){return speed.get().floatValue();}
    public float itemScale(HumanoidArm arm){return 1.0f;}

    public void applyTransform(PoseStack matrices,float swing,HumanoidArm arm){
        int side=arm==HumanoidArm.RIGHT?1:-1;
        float f=Mth.clamp(swing*speed.get().floatValue(),0,1);
        float sin=(float)Math.sin(f*Math.PI);
        float root=Mth.sin(Mth.sqrt(f)*(float)Math.PI);
        float amount=animationSize.get().floatValue();

        // FirstPersonHandsAndItemsRenderer has already applied the vanilla
        // item-arm translation before calling swingArm(). Only lift and rotate
        // around that pivot here; a second full base translation pushed the
        // held item down and away from the hand.
        matrices.translate(0.0f, lift.get().floatValue(), 0.0f);
        switch(mode.get()){
            case "Swipe" -> {
                matrices.rotateDegrees(Axis.YP, 90f * side);
                matrices.rotateDegrees(Axis.ZP, -60f * side);
                matrices.rotateDegrees(Axis.XP, sin * -amount * 10f);
                matrices.rotateDegrees(Axis.XP, -90f);
            }
            case "Swipe back" -> {
                matrices.rotateDegrees(Axis.YP, 90f * side);
                matrices.rotateDegrees(Axis.ZP, -60f * side);
                matrices.rotateDegrees(Axis.XP, sin * amount * 10f);
                matrices.rotateDegrees(Axis.XP, -90f);
            }
            case "SwipeD" -> {
                matrices.translate(root * -amount / 35f, root * 0.025f, root * -amount / 35f);
                matrices.rotateDegrees(Axis.YP, 25f);
                matrices.rotateDegrees(Axis.XP, root * -amount * 5f);
                matrices.rotateDegrees(Axis.YP, 30f);
                matrices.rotateDegrees(Axis.XP, -90f);
                matrices.rotateDegrees(Axis.YP, 50f);
            }
            case "Down" -> {
                matrices.rotateDegrees(Axis.YP, 80f * side);
                matrices.rotateDegrees(Axis.ZP, -30f * side);
                matrices.rotateDegrees(Axis.XP, sin * -amount * 10f);
                matrices.rotateDegrees(Axis.XP, -100f);
            }
            case "Spin" -> {
                matrices.rotateDegrees(Axis.XP, f * 360f);
                matrices.translate(0f, -0.025f, 0f);
            }
            default -> {
                matrices.rotateDegrees(Axis.YP, side * (45f + sin * -amount * 3f));
                matrices.rotateDegrees(Axis.ZP, side * sin * -amount * 2f);
                matrices.rotateDegrees(Axis.XP, sin * -amount * 10f);
                matrices.rotateDegrees(Axis.YP, side * -45f);
            }
        }
    }
    public void applyHandOffset(PoseStack matrices,HumanoidArm arm){}
}
