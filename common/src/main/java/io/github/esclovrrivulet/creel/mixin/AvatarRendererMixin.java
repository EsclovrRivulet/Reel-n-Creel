package io.github.esclovrrivulet.creel.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import io.github.esclovrrivulet.creel.client.RodAnim;
import io.github.esclovrrivulet.creel.fishing.CastingRodItem;

@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {
    @ModifyReturnValue(method = "getArmPose(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/client/model/HumanoidModel$ArmPose;",
        at = @At("RETURN"), require = 0, expect = 0)
    private static HumanoidModel.ArmPose creel$chargePose(HumanoidModel.ArmPose pose, Avatar avatar, ItemStack stack, InteractionHand hand) {
        if (stack.getItem() instanceof CastingRodItem && avatar instanceof Player player && player.isUsingItem() && player.getUsedItemHand() == hand
            && RodAnim.charging(player)) {
            return HumanoidModel.ArmPose.THROW_TRIDENT;
        }
        return pose;
    }
}
