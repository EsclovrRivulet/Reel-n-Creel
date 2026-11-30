package io.github.esclovrrivulet.creel.item;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PlaceOnWaterBlockItem;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.Block;
import io.github.esclovrrivulet.creel.CreelMod;
import io.github.esclovrrivulet.creel.block.FishSpawnBlock;
import io.github.esclovrrivulet.creel.entity.FishEntity;

public class FishSpawnItem extends PlaceOnWaterBlockItem {
    public FishSpawnItem(Block block, Properties properties) {
        super(block, properties);
    }

    public static ItemStack of(String species) {
        ItemStack stack = new ItemStack(CreelMod.FISH_SPAWN_ITEM);
        stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(FishSpawnBlock.SPECIES, species));
        return stack;
    }

    public static String species(ItemStack stack) {
        BlockItemStateProperties props = stack.get(DataComponents.BLOCK_STATE);
        return props == null ? null : props.properties().get(FishSpawnBlock.SPECIES.getName());
    }

    @Override
    public Component getName(ItemStack stack) {
        String id = species(stack);
        EntityType<FishEntity> type = id == null ? null : CreelMod.FISH.get(id);
        return type == null ? super.getName(stack) : Component.translatable("block.creel.fish_spawn.of", type.getDescription());
    }
}
