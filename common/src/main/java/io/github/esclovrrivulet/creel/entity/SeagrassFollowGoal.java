package io.github.esclovrrivulet.creel.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;

import java.util.EnumSet;

public class SeagrassFollowGoal extends Goal {
    public static final int LOOK_EVERY = 20;
    public static final double RANGE = 8.0, STOP = 1.5, SPEED = 1.2;
    public static final double NEARER = 1.0;
    private final FishEntity fish;
    private Player player;
    private int repath;

    public SeagrassFollowGoal(FishEntity fish) {
        this.fish = fish;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    public static boolean holds(Player p) {
        return p.getMainHandItem().is(Items.SEAGRASS) || p.getOffhandItem().is(Items.SEAGRASS);
    }

    public Player following() {
        return this.player;
    }

    @Override
    public boolean canUse() {
        if ((this.fish.tickCount + this.fish.getId()) % LOOK_EVERY != 0 || this.fish.pairing() != null
            || !(this.fish.level() instanceof ServerLevel level)) {
            return false;
        }
        Player p = level.getNearestPlayer(this.fish.getX(), this.fish.getY(), this.fish.getZ(), RANGE,
            e -> !e.isSpectator() && e.isAlive() && e instanceof Player q && holds(q));
        if (p == null || FishBreeding.onLine(level, this.fish)) {
            return false;
        }
        this.player = p;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        Player p = this.player;
        if (p == null || !p.isAlive() || p.isSpectator() || !holds(p) || this.fish.pairing() != null
            || this.fish.distanceToSqr(p) > RANGE * RANGE) {
            return false;
        }
        long now = this.fish.level().getGameTime();
        if (this.fish.mateGate() > now && (this.fish.tickCount + this.fish.getId()) % FishMating.SEARCH_EVERY == 0
            && this.fish.level() instanceof ServerLevel sl && FishMating.findMate(sl, this.fish, now) != null) {
            return false;
        }
        return (this.fish.tickCount + this.fish.getId()) % 10 != 0 || !(this.fish.level() instanceof ServerLevel level)
            || !FishBreeding.onLine(level, this.fish);
    }

    @Override
    public void start() {
        this.repath = 0;
    }

    @Override
    public void stop() {
        this.player = null;
        this.fish.getNavigation().stop();
    }

    @Override
    public void tick() {
        Player p = this.player;
        if (p == null) {
            return;
        }
        this.fish.getLookControl().setLookAt(p, this.fish.getMaxHeadYRot() + 20, this.fish.getMaxHeadXRot());
        double stop = STOP + this.fish.getBbWidth();
        if (this.fish.distanceToSqr(p) < stop * stop) {
            this.fish.getNavigation().stop();
        } else if (--this.repath <= 0) {
            this.repath = this.adjustedTickDelay(10);
            Path path = this.fish.getNavigation().createPath(p, 1);
            Node end = path == null ? null : path.getEndNode();
            if (end == null || p.distanceToSqr(end.x + 0.5, end.y, end.z + 0.5) > this.fish.distanceToSqr(p) - NEARER) {
                this.fish.getNavigation().stop();
            } else {
                this.fish.getNavigation().moveTo(path, SPEED);
            }
        }
    }
}
