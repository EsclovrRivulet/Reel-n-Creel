package io.github.esclovrrivulet.creel.fishing;

public final class BendStage {
    private BendStage() {}

    public static final float HYSTERESIS = 0.15F;

    public static float bend(float from, float to, double since, float glideTicks) {
        if (glideTicks <= 0) {
            return to;
        }
        float t = (float) Math.max(0, Math.min(1, since / glideTicks));
        return from + (to - from) * (t * t * (3 - 2 * t));
    }

    public static int step(int before, float bend) {
        int step = before;
        while (step < RodTable.FLEX_MAX && bend > step + 0.5F + HYSTERESIS) {
            step++;
        }
        while (step > RodTable.FLEX_MIN && bend < step - 0.5F - HYSTERESIS) {
            step--;
        }
        return step;
    }

    public static int target(int level, boolean reeling) {
        return Math.min(RodTable.FLEX_MAX, HookLevel.stage(Math.max(HookLevel.CALM, level), reeling));
    }

    public static int drawnAtOnce(int before, int level, boolean reeling) {
        int to = target(level, reeling);
        return step(before, bend(before, to, 0, 0));
    }
}
