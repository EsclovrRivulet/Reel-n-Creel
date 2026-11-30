package io.github.esclovrrivulet.creel.habitat;

import io.github.esclovrrivulet.creel.fish.Species;
import io.github.esclovrrivulet.creel.fish.Tier;

public enum SizeClass {
    LITTLE("A", "tiny_and_small"),
    MEDIUM("B", "medium"),
    LARGE("C", "large"),
    VERY_LARGE("D", "very_large"),
    GIANT("E", "giant"),
    SALMON("S", "salmon");

    public final String letter;
    public final String key;

    SizeClass(String letter, String key) {
        this.letter = letter;
        this.key = key;
    }

    public static SizeClass of(Species s) {
        return "salmon".equals(s.group()) ? SALMON : of(s.tier());
    }

    public static SizeClass of(Tier tier) {
        return switch (tier) {
            case TINY, SMALL -> LITTLE;
            case MEDIUM -> MEDIUM;
            case LARGE -> LARGE;
            case VERY_LARGE -> VERY_LARGE;
            case GIANT -> GIANT;
        };
    }

    public String label() {
        return this.letter + " " + this.key;
    }
}
