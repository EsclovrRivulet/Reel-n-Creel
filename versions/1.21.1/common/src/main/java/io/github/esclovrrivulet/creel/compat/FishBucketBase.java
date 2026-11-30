package io.github.esclovrrivulet.creel.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

public abstract class FishBucketBase extends MobBucketItem {
    protected FishBucketBase(EntityType<? extends Mob> type, Fluid fluid, SoundEvent sound, Properties properties) {
        super(type, fluid, sound, properties);
    }

    @Override
    public void checkExtraContent(Player player, Level level, ItemStack stack, BlockPos pos) {
        this.checkExtraContent((LivingEntity) player, level, stack, pos);
    }

    public void checkExtraContent(LivingEntity user, Level level, ItemStack stack, BlockPos pos) {
        super.checkExtraContent(user instanceof Player player ? player : null, level, stack, pos);
    }
}
