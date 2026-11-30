package io.github.esclovrrivulet.creel.compat;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.AbstractSchoolingFish;
import net.minecraft.world.level.Level;

public abstract class SchoolingFishBase extends AbstractSchoolingFish {
    protected SchoolingFishBase(EntityType<? extends AbstractSchoolingFish> type, Level level) {
        super(type, level);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        this.addAdditionalSaveData(new ValueOutput(tag));
    }

    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out.tag());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        this.readAdditionalSaveData(new ValueInput(tag));
    }

    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in.tag());
    }
}
