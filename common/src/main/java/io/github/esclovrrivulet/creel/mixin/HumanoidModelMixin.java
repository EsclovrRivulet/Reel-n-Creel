package io.github.esclovrrivulet.creel.mixin;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import io.github.esclovrrivulet.creel.client.RodAnim;
import io.github.esclovrrivulet.creel.fishing.CastingRodItem;

@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
    @Shadow
    @Final
    public ModelPart rightArm;
    @Shadow
    @Final
    public ModelPart leftArm;

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/HumanoidModel;setupAttackAnimation(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V"),
        require = 0, expect = 0)
    private void creel$chargeArm(HumanoidRenderState state, CallbackInfo ci) {
        creel$charge(this.rightArm, state.rightArmPose, state.rightHandItemStack, state);
        creel$charge(this.leftArm, state.leftArmPose, state.leftHandItemStack, state);
    }

    @Unique
    private static void creel$charge(ModelPart arm, HumanoidModel.ArmPose pose, ItemStack stack, HumanoidRenderState state) {
        if (pose != HumanoidModel.ArmPose.THROW_TRIDENT || stack == null || !(stack.getItem() instanceof CastingRodItem)) {
            return;
        }
        float drawn = RodAnim.armEase(state.ticksUsingItem / RodAnim.CHARGE_TICKS) * RodAnim.ARM_DRAW_DEGREES * Mth.DEG_TO_RAD;
        arm.xRot += Mth.PI * 0.9F - drawn;
    }
}
