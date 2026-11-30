package io.github.esclovrrivulet.creel.compat;

import net.minecraft.nbt.CompoundTag;

public final class ValueOutput {
    private final CompoundTag tag;

    public ValueOutput(CompoundTag tag) {
        this.tag = tag;
    }

    public CompoundTag tag() {
        return this.tag;
    }

    public void putString(String key, String value) {
        this.tag.putString(key, value);
    }

    public void putFloat(String key, float value) {
        this.tag.putFloat(key, value);
    }

    public void putLong(String key, long value) {
        this.tag.putLong(key, value);
    }

    public void putBoolean(String key, boolean value) {
        this.tag.putBoolean(key, value);
    }
}
