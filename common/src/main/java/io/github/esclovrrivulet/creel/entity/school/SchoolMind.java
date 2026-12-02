package io.github.esclovrrivulet.creel.entity.school;

import io.github.esclovrrivulet.creel.entity.FishEntity;
import net.minecraft.world.phys.Vec3;

public final class SchoolMind {
    final FishEntity[] near = new FishEntity[32];
    int count;
    long lookedAt = Long.MIN_VALUE / 2;

    Vec3 avoid = Vec3.ZERO, wallPush = Vec3.ZERO;
    int side, vside, clear;
    int depth;
    float wanderYaw = Float.NaN, wanderPitch;
    double apart;

    int threatId = -1;
    double threatDist;
    Vec3 threatAt = Vec3.ZERO;
    long threatSeenAt = Long.MIN_VALUE / 2;

    Vec3 threat, threatVel = Vec3.ZERO;
    long burstUntil, nextBurst, fleeUntil;
    int wave, hop;
    boolean saw;
    long startledAt = Long.MIN_VALUE / 2;

    Vec3 home;
    long homeUntil;

    long pendingAt;
    Vec3 pendingThreat, pendingVel = Vec3.ZERO;
    int pendingWave, pendingHop;

    long onLineAt = Long.MIN_VALUE / 2;

    public int neighbourCount() {
        return this.count;
    }

    public FishEntity neighbour(int i) {
        return this.near[i];
    }

    public int wave() {
        return this.wave;
    }

    public int hop() {
        return this.hop;
    }

    public long startledAt() {
        return this.startledAt;
    }

    public boolean saw() {
        return this.saw;
    }

    public int side() {
        return this.side;
    }

    public long burstUntil() {
        return this.burstUntil;
    }

    public void markOnLine(long now) {
        this.onLineAt = now;
    }

    public void calm() {
        this.burstUntil = this.nextBurst = this.fleeUntil = 0;
        this.pendingAt = 0;
        this.wave = 0;
        this.hop = 0;
        this.saw = false;
        this.threat = null;
        this.threatId = -1;
        this.startledAt = Long.MIN_VALUE / 2;
    }
}
