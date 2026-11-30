package io.github.esclovrrivulet.creel.fish;

import net.minecraft.network.chat.Component;

public enum Size {
    SMALL("small"), ORDINARY("ordinary"), LARGE("large"), TROPHY("trophy");

    public final String key;

    Size(String key) {
        this.key = key;
    }

    public static Size byKey(String key) {
        for (Size s : values()) {
            if (s.key.equals(key)) {
                return s;
            }
        }
        return null;
    }

    public static Size byOrdinal(int i) {
        return i >= 0 && i < values().length ? values()[i] : ORDINARY;
    }

    public Component name(Component name) {
        return this == ORDINARY ? name : Component.translatable("creel.size." + this.key, name);
    }
}
