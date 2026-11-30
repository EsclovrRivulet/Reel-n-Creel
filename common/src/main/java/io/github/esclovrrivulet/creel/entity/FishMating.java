package io.github.esclovrrivulet.creel.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;
import io.github.esclovrrivulet.creel.CreelMod;
import io.github.esclovrrivulet.creel.fish.Species;

import java.util.EnumSet;
import java.util.List;

public final class FishMating {
    private FishMating() {}

    public static final int SEARCH_EVERY = 10;
    public static final int DEADLINE = 300;
    public static final int COURT_TICKS = 60;
    public static final double NOSE = 0.35;
    public static final double NEAR = 2.0;
    public static final double SPEED = 1.15;

    public enum Stage { APPROACH, RISE, COURT, DONE }

    public enum Result { IN_PROGRESS, LAID, NO_PLACE, BROKEN }

    static Pairing findMate(ServerLevel level, FishEntity fish, long now) {
        double r = FishBreeding.PAIR_RANGE;
        List<FishEntity> near = level.getEntitiesOfClass(FishEntity.class, fish.getBoundingBox().inflate(r),
            f -> f != fish && f.getType() == fish.getType() && f.isAlive() && f.pairing() == null && f.inLove(now) && f.distanceToSqr(fish) <= r * r);
        if (near.isEmpty() || FishBreeding.onLine(level, fish)) {
            return null;
        }
        near.sort((x, y) -> Double.compare(x.distanceToSqr(fish), y.distanceToSqr(fish)));
        for (FishEntity f : near) {
            if (!FishBreeding.onLine(level, f)) {
                return new Pairing(fish, f, now);
            }
        }
        return null;
    }

    public static final class Pairing {
        public final FishEntity a, b;
        public final Species species;
        public final long pairedAt, deadline;
        private Stage stage = Stage.APPROACH;
        private Result result = Result.IN_PROGRESS;
        private long lastAdvance = Long.MIN_VALUE, nextHeart;
        private BlockPos place;
        private Vec3 mid;
        private long metAt = -1, courtAt = -1, endedAt = -1;
        private double metDistance = -1, courtGap = -1;
        private boolean byDeadline;
        private BlockPos laidAt;
        private double angle0;
        private Vec3 side = Vec3.ZERO;

        Pairing(FishEntity a, FishEntity b, long now) {
            this.a = a;
            this.b = b;
            this.species = a.species();
            this.pairedAt = now;
            this.deadline = now + DEADLINE;
            a.setPairing(this);
            b.setPairing(this);
        }

        public FishEntity other(FishEntity f) {
            return f == this.a ? this.b : this.a;
        }

        public Stage stage() { return this.stage; }
        public Result result() { return this.result; }
        public BlockPos place() { return this.place; }
        public Vec3 mid() { return this.mid; }
        public long metAt() { return this.metAt; }
        public double metDistance() { return this.metDistance; }
        public long courtAt() { return this.courtAt; }
        public double courtGap() { return this.courtGap; }
        public long endedAt() { return this.endedAt; }
        public boolean byDeadline() { return this.byDeadline; }
        public BlockPos laidAt() { return this.laidAt; }

        boolean holds(FishEntity f) {
            return f.isAlive() && !f.isRemoved() && f.pairing() == this;
        }

        void breakUp() {
            if (this.result != Result.IN_PROGRESS) {
                return;
            }
            this.result = Result.BROKEN;
            this.stage = Stage.DONE;
            this.endedAt = this.a.level().getGameTime();
            for (FishEntity f : new FishEntity[] {this.a, this.b}) {
                if (f.pairing() == this) {
                    f.setPairing(null);
                    f.getNavigation().stop();
                }
            }
        }

        void advance(ServerLevel level, long now) {
            if (this.lastAdvance == now || this.result != Result.IN_PROGRESS) {
                return;
            }
            this.lastAdvance = now;
            if (now >= this.deadline) {
                this.byDeadline = true;
                this.lay(level, now);
                return;
            }
            switch (this.stage) {
                case APPROACH -> {
                    double d = centre(this.a).distanceTo(centre(this.b));
                    if (d <= (this.a.getBbWidth() + this.b.getBbWidth()) / 2.0 + NOSE) {
                        this.met(level, now, d);
                    }
                }
                case RISE -> {
                    if (this.arrived(this.a) && this.arrived(this.b)) {
                        this.stage = Stage.COURT;
                        this.courtAt = now;
                        this.courtGap = Math.max(gap(this.a, this.spot(this.a)), gap(this.b, this.spot(this.b)));
                        this.nextHeart = now + 10 + this.a.getRandom().nextInt(6);
                        Vec3 c = this.centreOfPlace();
                        this.angle0 = Math.atan2(this.a.getZ() - c.z, this.a.getX() - c.x);
                    }
                }
                case COURT -> {
                    if (now >= this.nextHeart) {
                        level.broadcastEntityEvent(this.a, FishBreeding.HEARTS);
                        level.broadcastEntityEvent(this.b, FishBreeding.HEARTS);
                        this.nextHeart = now + 10 + this.a.getRandom().nextInt(6);
                    }
                    if (now - this.courtAt >= COURT_TICKS) {
                        this.lay(level, now);
                    }
                }
                default -> { }
            }
        }

        private void met(ServerLevel level, long now, double d) {
            this.metAt = now;
            this.metDistance = d;
            this.mid = centre(this.a).add(centre(this.b)).scale(0.5);
            level.broadcastEntityEvent(this.a, FishBreeding.HEARTS);
            level.broadcastEntityEvent(this.b, FishBreeding.HEARTS);
            this.place = CreelMod.FISH_SPAWN.find(level, this.mid);
            if (this.place == null) {
                this.finish(level, now, null);
                return;
            }
            Vec3 ab = this.b.position().subtract(this.a.position()).multiply(1, 0, 1);
            this.side = ab.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : ab.normalize();
            this.stage = Stage.RISE;
        }

        private void lay(ServerLevel level, long now) {
            BlockPos at = this.place;
            if (at == null) {
                this.mid = centre(this.a).add(centre(this.b)).scale(0.5);
                at = CreelMod.FISH_SPAWN.find(level, this.mid);
            } else if (!CreelMod.FISH_SPAWN.placeable(level, at)) {
                at = CreelMod.FISH_SPAWN.find(level, Vec3.atCenterOf(at.below()));
            }
            this.finish(level, now, at != null && CreelMod.FISH_SPAWN.place(level, at, this.species, this.a) ? at : null);
        }

        private void finish(ServerLevel level, long now, BlockPos laid) {
            this.result = laid != null ? Result.LAID : Result.NO_PLACE;
            this.stage = Stage.DONE;
            this.laidAt = laid;
            this.endedAt = now;
            for (FishEntity f : new FishEntity[] {this.a, this.b}) {
                if (f.pairing() == this) {
                    f.setPairing(null);
                }
                f.setLoveUntil(0);
                f.setCooldownUntil(now + FishBreeding.COOLDOWN_TICKS);
                f.getNavigation().stop();
            }
            if (level.getGameRules().get(GameRules.MOB_DROPS)) {
                level.addFreshEntity(new ExperienceOrb(level, this.a.getX(), this.a.getY(), this.a.getZ(), this.a.getRandom().nextInt(7) + 1));
            }
            if (laid == null) {
                Vec3 m = this.mid != null ? this.mid : centre(this.a).add(centre(this.b)).scale(0.5);
                level.sendParticles(ParticleTypes.SMOKE, m.x, m.y + 0.3, m.z, 7, 0.3, 0.2, 0.3, 0.02);
            }
        }

        private Vec3 centreOfPlace() {
            return new Vec3(this.place.getX() + 0.5, this.place.getY() - 1, this.place.getZ() + 0.5);
        }

        private Vec3 spot(FishEntity f) {
            Vec3 c = this.centreOfPlace();
            double half = (this.a.getBbWidth() + this.b.getBbWidth()) / 4.0 + 0.05;
            Vec3 off = this.side.scale(f == this.a ? -half : half);
            return new Vec3(c.x + off.x, c.y + depth(f), c.z + off.z);
        }

        private boolean arrived(FishEntity f) {
            Vec3 t = this.spot(f);
            double dx = f.getX() - t.x, dz = f.getZ() - t.z;
            return dx * dx + dz * dz < 0.75 * 0.75 && Math.abs(f.getY() - t.y) < 0.6;
        }

        void steer(FishEntity f, long now) {
            switch (this.stage) {
                case APPROACH -> FishMating.steer(f, this.other(f).position(), true);
                case RISE -> FishMating.steer(f, this.spot(f), true);
                case COURT -> {
                    Vec3 c = this.centreOfPlace();
                    double r = (this.a.getBbWidth() + this.b.getBbWidth()) / 4.0 + 0.05;
                    double t = this.angle0 + (now - this.courtAt) * 0.07 + (f == this.a ? 0.0 : Math.PI);
                    Vec3 to = new Vec3(c.x + Math.cos(t) * r, c.y + depth(f), c.z + Math.sin(t) * r);
                    FishMating.steer(f, to, false);
                    face(f, -Math.sin(t), Math.cos(t), 8.0F);
                }
                default -> { }
            }
        }
    }

    static double depth(FishEntity f) {
        return Math.max(0.02, 0.75 - f.getBbHeight());
    }

    static Vec3 centre(FishEntity f) {
        return f.getBoundingBox().getCenter();
    }

    static double gap(FishEntity f, Vec3 spot) {
        return f.position().distanceTo(spot);
    }

    static void steer(FishEntity f, Vec3 target, boolean faceWay) {
        Vec3 to = target.subtract(f.position());
        double d = to.length();
        if (d > NEAR) {
            if ((f.tickCount + f.getId()) % 10 == 0 || f.getNavigation().isDone()) {
                f.getNavigation().moveTo(target.x, target.y, target.z, SPEED);
            }
            return;
        }
        if (!f.getNavigation().isDone()) {
            f.getNavigation().stop();
        }
        if (!f.isInWater() || d < 1.0E-3) {
            return;
        }
        double push = Math.min(0.009, d * 0.02 + 0.002);
        f.setDeltaMovement(f.getDeltaMovement().scale(0.92).add(to.scale(push / d)));
        if (faceWay && to.x * to.x + to.z * to.z > 0.0025) {
            face(f, to.x, to.z, 10.0F);
        }
    }

    static void face(FishEntity f, double dx, double dz, float step) {
        float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
        float y = Mth.approachDegrees(f.getYRot(), yaw, step);
        f.setYRot(y);
        f.yBodyRot = y;
        f.yHeadRot = y;
    }

    public static final class MatingGoal extends Goal {
        private final FishEntity fish;

        public MatingGoal(FishEntity fish) {
            this.fish = fish;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            long now = this.fish.level().getGameTime();
            if (this.fish.mateGate() <= now) {
                return false;
            }
            if (this.fish.pairing() != null) {
                return true;
            }
            if ((this.fish.tickCount + this.fish.getId()) % SEARCH_EVERY != 0 || !(this.fish.level() instanceof ServerLevel level)) {
                return false;
            }
            return findMate(level, this.fish, now) != null;
        }

        @Override
        public boolean canContinueToUse() {
            return this.fish.pairing() != null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            this.fish.getNavigation().stop();
        }

        @Override
        public void tick() {
            Pairing p = this.fish.pairing();
            if (p == null || !(this.fish.level() instanceof ServerLevel level)) {
                return;
            }
            FishEntity other = p.other(this.fish);
            if (!p.holds(other) || (this.fish.tickCount + this.fish.getId()) % 10 == 0
                && (FishBreeding.onLine(level, this.fish) || FishBreeding.onLine(level, other))) {
                p.breakUp();
                return;
            }
            long now = level.getGameTime();
            p.advance(level, now);
            if (this.fish.pairing() == p) {
                p.steer(this.fish, now);
            }
        }
    }
}
