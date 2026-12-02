package io.github.esclovrrivulet.creel.fishing;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import io.github.esclovrrivulet.creel.fish.Tier;

public final class FightCore {
    public static final int NONE = 0, CHANGED = 1, SNAP = 2, BEATEN = 3;

    private final RandomSource random;
    private final Tier tier;
    CastingHook.Line line = CastingHook.Line.BITE;
    boolean easing;
    boolean restedOn;
    int phaseTicks;
    double stamina, fullStamina;
    int elapsed, runTicks, pullTicks, pullReeled;
    int runs;
    int strain;
    int calmTicks;

    public FightCore(RandomSource random, Tier tier) {
        this.random = random;
        this.tier = tier;
    }

    public void begin(FishingData.Fight cfg, double stamina) {
        this.stamina = this.fullStamina = stamina;
        if (stamina <= 0) {
            this.line = CastingHook.Line.ON_LINE;
            return;
        }
        this.startRest(cfg);
    }

    public void spook(FishingData.Fight cfg) {
        if (this.line == CastingHook.Line.REST) {
            this.startPull(cfg);
            this.spooks++;
        }
    }

    int spooks;

    public double staminaShare() {
        return this.fullStamina <= 0 ? 0 : Mth.clamp(this.stamina / this.fullStamina, 0, 1);
    }

    public static double pacedReel(FishingData.Fight cfg, double reelSpeed, double toCover, double stamina) {
        if (toCover <= 0) {
            return 0;
        }
        double pace = toCover / Math.max(cfg.paceTailTicks(), stamina * cfg.reelPace());
        return Math.min(Math.min(reelSpeed, toCover), Math.max(pace, reelSpeed * PACE_CRAWL));
    }

    public static final double PACE_CRAWL = 0.1;

    public boolean fighting() {
        return this.line == CastingHook.Line.REST || this.line == CastingHook.Line.PULL || this.line == CastingHook.Line.RUN;
    }

    public double credit(FishingData.Fight cfg) {
        return cfg.cap(this.tier) * this.elapsed - this.runTicks;
    }

    public int coveredRun(FishingData.Fight cfg) {
        double c = cfg.cap(this.tier);
        return (int) Math.floor(this.credit(cfg) / (1 - c));
    }

    public double runShare(FishingData.Fight cfg) {
        double left = this.fullStamina <= 0 ? 0 : Mth.clamp(this.stamina / this.fullStamina, 0, 1);
        return Mth.lerp(left, cfg.tiredSpeed(), 1.0);
    }

    private int roll(int min, int max, double skew) {
        double x = (this.random.nextDouble() + this.random.nextDouble()) / 2;
        return min + (int) Math.round((max - min) * Math.pow(x, skew));
    }

    private void startPull(FishingData.Fight cfg) {
        this.line = CastingHook.Line.PULL;
        this.easing = false;
        this.pullTicks = 0;
        this.pullReeled = 0;
        this.phaseTicks = this.roll(cfg.pullMin(), cfg.pullMax(), cfg.lengthSkew());
    }

    private void startEase(FishingData.Fight cfg) {
        this.line = CastingHook.Line.PULL;
        this.easing = true;
        this.pullTicks = 0;
        this.pullReeled = 0;
        this.phaseTicks = Math.max(1, cfg.easeTicks());
    }

    private void startRest(FishingData.Fight cfg) {
        this.line = CastingHook.Line.REST;
        this.easing = false;
        this.restedOn = false;
        this.phaseTicks = this.roll(cfg.restMin(), cfg.restMax(), cfg.lengthSkew());
    }

    private void startRun(int len) {
        this.line = CastingHook.Line.RUN;
        this.easing = false;
        this.phaseTicks = len;
        this.runs++;
    }

    public double runChance(FishingData.Fight cfg) {
        double left = this.fullStamina <= 0 ? 0 : Mth.clamp(this.stamina / this.fullStamina, 0, 1);
        double p = Mth.lerp(left, cfg.runTired(), cfg.runFresh());
        double reeled = this.pullTicks == 0 ? 0 : this.pullReeled / (double) this.pullTicks;
        if (reeled > cfg.provokeAbove()) {
            p += cfg.provoke();
        } else if (reeled < cfg.settleBelow()) {
            p -= cfg.provoke();
        }
        return Mth.clamp(p, 0, 1);
    }

    private int endPull(FishingData.Fight cfg) {
        boolean spent = this.stamina <= 0;
        boolean wants = spent || this.random.nextDouble() < this.runChance(cfg);
        int covered = this.coveredRun(cfg);
        if (wants && this.pullTicks >= cfg.warnTicks() && covered >= cfg.runMin()) {
            this.startRun(Math.min(covered, this.roll(cfg.runMin(), cfg.runMax(), cfg.lengthSkew())));
            return CHANGED;
        }
        if (spent) {
            this.line = CastingHook.Line.ON_LINE;
            this.easing = false;
            return BEATEN;
        }
        this.startRest(cfg);
        return CHANGED;
    }

    public int tick(FishingData.Fight cfg, boolean reeling) {
        int ev = NONE;
        double drain = reeling ? cfg.reeledDrain() : 1.0;
        this.elapsed++;
        if (this.line != CastingHook.Line.RUN && this.strain > 0 && ++this.calmTicks >= cfg.strainRecoverTicks()) {
            this.calmTicks = 0;
            this.strain--;
        }
        switch (this.line) {
            case RUN -> {
                this.runTicks++;
                this.stamina = Math.max(0, this.stamina - drain);
                if (reeling) {
                    this.strain++;
                    this.calmTicks = 0;
                }
                if (this.strain >= cfg.snapReelTicks()) {
                    return SNAP;
                }
                if (--this.phaseTicks <= 0) {
                    this.startEase(cfg);
                    ev = CHANGED;
                }
            }
            case PULL -> {
                this.pullTicks++;
                if (reeling) {
                    this.pullReeled++;
                }
                this.stamina = Math.max(0, this.stamina - drain);
                if (--this.phaseTicks <= 0) {
                    if (this.easing) {
                        if (this.stamina <= 0) {
                            this.line = CastingHook.Line.ON_LINE;
                            this.easing = false;
                            ev = BEATEN;
                        } else {
                            this.startRest(cfg);
                            ev = CHANGED;
                        }
                    } else {
                        ev = this.endPull(cfg);
                    }
                }
            }
            case REST -> {
                if (!reeling) {
                    this.stamina = Math.min(this.fullStamina, this.stamina + cfg.restRecover());
                }
                if (--this.phaseTicks <= 0) {
                    if (!this.restedOn && this.random.nextDouble() < cfg.restAgain()) {
                        this.restedOn = true;
                        this.phaseTicks = this.roll(cfg.restMoreMin(), cfg.restMoreMax(), 1.0);
                    } else {
                        this.startPull(cfg);
                        ev = CHANGED;
                    }
                }
            }
            default -> {
                return NONE;
            }
        }
        return ev;
    }

    public int strain() {
        return this.strain;
    }

    void hold(CastingHook.Line state) {
        this.stamina = this.fullStamina = 1.0E6;
        this.phaseTicks = 1_000_000;
        this.easing = false;
        this.line = state;
        if (state == CastingHook.Line.RUN) {
            this.runs++;
        }
    }

    public CastingHook.Line line() {
        return this.line;
    }

    public boolean easing() {
        return this.line == CastingHook.Line.PULL && this.easing;
    }

    public double stamina() {
        return this.stamina;
    }

    public int runs() {
        return this.runs;
    }

    public int elapsed() {
        return this.elapsed;
    }

    public int runTicks() {
        return this.runTicks;
    }

    public int phaseTicks() {
        return this.phaseTicks;
    }
}
