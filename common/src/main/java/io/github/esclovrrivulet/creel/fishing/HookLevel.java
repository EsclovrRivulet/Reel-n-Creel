package io.github.esclovrrivulet.creel.fishing;

public interface HookLevel {
    int NONE = 0, CALM = 1, TENSION = 2, DANGER = 3;

    int creel$fishLevel();

    void creel$setFishLevel(int value);

    static int level(Object hook) {
        return hook instanceof HookLevel h ? Math.max(NONE, Math.min(DANGER, h.creel$fishLevel())) : NONE;
    }

    static int stage(int level, boolean reeling) {
        return level <= NONE ? 0 : level * 2 - 1 + (reeling ? 1 : 0);
    }

    static float taut(int level) {
        return level >= DANGER ? 1.0F : level == TENSION ? 0.5F : 0.0F;
    }
}
