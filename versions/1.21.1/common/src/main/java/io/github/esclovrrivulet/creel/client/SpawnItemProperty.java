package io.github.esclovrrivulet.creel.client;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import io.github.esclovrrivulet.creel.CreelMod;
import io.github.esclovrrivulet.creel.fish.FishTable;
import io.github.esclovrrivulet.creel.fish.Species;
import io.github.esclovrrivulet.creel.item.FishSpawnItem;

public final class SpawnItemProperty {
    private SpawnItemProperty() {}

    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CreelMod.MOD_ID, "species");

    public static float value(ItemStack stack) {
        String id = FishSpawnItem.species(stack);
        Species s = id == null ? null : FishTable.BY_ID.get(id);
        return s == null ? 0.0F : (FishTable.ALL.indexOf(s) + 1) / 128.0F;
    }
}
