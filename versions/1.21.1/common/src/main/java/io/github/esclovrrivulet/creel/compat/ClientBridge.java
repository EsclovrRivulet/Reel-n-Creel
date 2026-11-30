package io.github.esclovrrivulet.creel.compat;

import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import io.github.esclovrrivulet.creel.fishing.CastingRodItem;

public final class ClientBridge {
    private ClientBridge() {}

    public static ItemStack heldByArm(LivingEntity entity, HumanoidArm arm) {
        return arm == entity.getMainArm() ? entity.getMainHandItem() : entity.getOffhandItem();
    }

    public static boolean leftHand(ItemDisplayContext context) {
        return context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
    }

    public static HumanoidArm fishingArm(Player player) {
        return player.getMainHandItem().getItem() instanceof CastingRodItem || player.getMainHandItem().getItem() instanceof FishingRodItem
            ? player.getMainArm() : player.getMainArm().getOpposite();
    }
}
