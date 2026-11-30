package io.github.esclovrrivulet.creel.compat;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public abstract class RodItemBase extends Item {
    protected RodItemBase(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        InteractionResult result = this.useRod(level, player, hand);
        return new InteractionResultHolder<>(result, player.getItemInHand(hand));
    }

    public InteractionResult useRod(Level level, Player player, InteractionHand hand) {
        return InteractionResult.PASS;
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remaining) {
        this.releaseRod(stack, level, entity, remaining);
    }

    public boolean releaseRod(ItemStack stack, Level level, LivingEntity entity, int remaining) {
        return false;
    }

    @Override
    public int getEnchantmentValue() {
        return 1;
    }
}
