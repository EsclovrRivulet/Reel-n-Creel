package io.github.esclovrrivulet.creel.habitat;

public enum Grade {
    NONE, NARROW, OPEN, DEEP;

    public String key() {
        return this.name().toLowerCase(java.util.Locale.ROOT);
    }

    public static Grade byKey(String key) {
        for (Grade g : values()) {
            if (g.key().equals(key)) {
                return g;
            }
        }
        return null;
    }

    public boolean suits(Grade needed) {
        return this != NONE && this.ordinal() >= needed.ordinal();
    }
}
