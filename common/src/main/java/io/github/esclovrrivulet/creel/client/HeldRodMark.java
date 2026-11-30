package io.github.esclovrrivulet.creel.client;

import net.minecraft.world.item.ItemDisplayContext;
import io.github.esclovrrivulet.creel.fishing.RodTable;

public interface HeldRodMark {
    void creel$markRod(RodTable.Rod rod, ItemDisplayContext context, int playerId);

    void creel$markStep(int step);

    int creel$step();

    RodTable.Rod creel$rod();

    ItemDisplayContext creel$context();

    int creel$playerId();
}
