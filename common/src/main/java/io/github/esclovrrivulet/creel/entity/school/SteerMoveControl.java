package io.github.esclovrrivulet.creel.entity.school;

import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.phys.Vec3;

public class SteerMoveControl extends MoveControl {
    private final MoveControl own;
    private Vec3 dir;
    private double pace, accel, inPlace = 0.15;
    private float turn;

    public SteerMoveControl(Mob mob, MoveControl own) {
        super(mob);
        this.own = own;
    }

    public void steer(Vec3 dir, double pace, float turn, double accel, double inPlace) {
        this.inPlace = inPlace;
        this.dir = dir;
        this.pace = pace;
        this.turn = turn;
        this.accel = accel;
    }

    public MoveControl own() {
        return this.own;
    }

    public void release() {
        this.dir = null;
    }

    public boolean steering() {
        return this.dir != null;
    }

    @Override
    public void tick() {
        Vec3 d = this.dir;
        if (d == null) {
            this.own.tick();
            return;
        }
        Mob m = this.mob;
        m.setSpeed(0.0F);
        m.setZza(0.0F);
        Vec3 v = m.getDeltaMovement();
        if (m.isEyeInFluid(FluidTags.WATER)) {
            v = v.add(0.0, 0.005, 0.0);
        }
        double h = Math.sqrt(d.x * d.x + d.z * d.z);
        double facing = 1.0;
        if (h > 1.0E-6) {
            float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90.0F;
            m.setYRot(this.rotlerp(m.getYRot(), yaw, this.turn));
            m.yBodyRot = m.getYRot();
            m.yHeadRot = m.getYRot();
            facing = Mth.clamp(Mth.cos(Mth.wrapDegrees(yaw - m.getYRot()) * Mth.DEG_TO_RAD), (float) this.inPlace, 1.0F);
        }
        double len = Math.sqrt(h * h + d.y * d.y);
        double slope = len > 1.0E-6 ? d.y / len : 0.0;
        float yawRad = m.getYRot() * Mth.DEG_TO_RAD;
        double fx = -Mth.sin(yawRad), fz = Mth.cos(yawRad);
        double along = v.x * fx + v.z * fz;
        double push = (this.pace / 9.0 + Math.max(0.0, this.pace - along) * this.accel) * facing;
        double flat = push * Math.sqrt(Math.max(0.0, 1.0 - slope * slope));
        m.setDeltaMovement(v.add(fx * flat, this.pace / 9.0 * slope, fz * flat));
    }

    @Override
    public void setWantedPosition(double x, double y, double z, double speedModifier) {
        this.own.setWantedPosition(x, y, z, speedModifier);
    }

    @Override
    public void strafe(float forward, float right) {
        this.own.strafe(forward, right);
    }

    @Override
    public boolean hasWanted() {
        return this.own.hasWanted();
    }

    @Override
    public double getSpeedModifier() {
        return this.own.getSpeedModifier();
    }

    @Override
    public double getWantedX() {
        return this.own.getWantedX();
    }

    @Override
    public double getWantedY() {
        return this.own.getWantedY();
    }

    @Override
    public double getWantedZ() {
        return this.own.getWantedZ();
    }
}
