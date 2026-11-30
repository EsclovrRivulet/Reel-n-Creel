package io.github.esclovrrivulet.creel.habitat;

public enum Band {
    COLD, COOL, TEMPERATE, WARM;

    public String key() {
        return this.name().toLowerCase(java.util.Locale.ROOT);
    }

    public static Band byKey(String key) {
        for (Band b : values()) {
            if (b.key().equals(key)) {
                return b;
            }
        }
        return null;
    }

    public Band colder() {
        return this == COLD ? COLD : values()[this.ordinal() - 1];
    }

    public static Band ofClimate(double t) {
        return t < -0.45 ? COLD : t < -0.15 ? COOL : t < 0.2 ? TEMPERATE : WARM;
    }

    public static Band ofBiomeTemperature(float t) {
        return t < 0.15F ? COLD : t < 0.45F ? COOL : t < 0.9F ? TEMPERATE : WARM;
    }

    public static Band ofSpanMin(long min) {
        return min < -4500 ? COLD : min < -1500 ? COOL : min < 2000 ? TEMPERATE : WARM;
    }

    public static Band ofSpanMax(long max) {
        return max <= -4500 ? COLD : max <= -1500 ? COOL : max <= 2000 ? TEMPERATE : WARM;
    }
}
