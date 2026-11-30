package io.github.esclovrrivulet.creel.habitat;

public enum Place {
    FRESH, HIGHLAND, SWAMP, COAST, OCEAN, DEEP_SEA;

    public String key() {
        return this.name().toLowerCase(java.util.Locale.ROOT);
    }

    public static Place byKey(String key) {
        for (Place p : values()) {
            if (p.key().equals(key)) {
                return p;
            }
        }
        return null;
    }
}
