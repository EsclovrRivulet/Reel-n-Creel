package io.github.esclovrrivulet.creel.entity.school;

import io.github.esclovrrivulet.creel.entity.FishEntity;
import io.github.esclovrrivulet.creel.entity.SeagrassFollowGoal;
import io.github.esclovrrivulet.creel.fish.Species;
import io.github.esclovrrivulet.creel.fish.Tier;
import io.github.esclovrrivulet.creel.habitat.Water;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class Schooling {
    private Schooling() {}

    public static final List<Player> STAND_INS = new ArrayList<>();

    public static long neighbourQueries, waveQueries, playerLooks, blockReads, startles, avoidQueries, flockQueries, flockPaths;

    public static void resetCounters() {
        neighbourQueries = waveQueries = playerLooks = blockReads = startles = avoidQueries = flockQueries = flockPaths = 0;
    }

    private static int waves;

    public static boolean boids(FishEntity f) {
        Species s = f.species();
        return s.schools();
    }

    public static boolean schoolingOn(FishEntity f) {
        return SchoolData.get().schooling() && boids(f);
    }

    private static boolean pet(FishEntity f) {
        return f.fromBucket() || f.hasCustomName();
    }

    static boolean free(FishEntity f, long now) {
        return f.isInWater() && f.mind().onLineAt < now - 2 && !f.landing() && f.landedBlock() == null && f.pairing() == null
            && f.followingSeagrass() == null;
    }

    static boolean startleable(FishEntity f, long now) {
        return free(f, now) && !pet(f);
    }

    public static boolean fleeing(FishEntity f) {
        return f.level().getGameTime() < f.mind().fleeUntil;
    }

    public static void tick(FishEntity f) {
        SchoolData.Data d = SchoolData.get();
        if (!d.schooling() && !d.fleeing() || !(f.level() instanceof ServerLevel level)) {
            return;
        }
        SchoolMind m = f.mind();
        long now = level.getGameTime();
        int phase = f.tickCount + f.getId();
        if (d.fleeing()) {
            if (f.hurtTime == 9) {
                hurt(level, f, m, d, now);
            }
            if (m.pendingAt != 0 && now >= m.pendingAt) {
                m.pendingAt = 0;
                if (m.wave != m.pendingWave && startleable(f, now) && now >= m.nextBurst) {
                    startle(level, f, m, d, m.pendingThreat, m.pendingVel, m.pendingWave, m.pendingHop, false, now);
                } else {
                    m.wave = m.pendingWave;
                }
            }
            if (phase % d.scanTicks() == 0) {
                scan(level, f, m, d, now);
            }
        }
        if (d.schooling() && phase % d.refreshTicks() == 0 && boids(f)) {
            refresh(level, f, m, d, now);
        }
    }

    private static boolean kin(FishEntity f, FishEntity x, SchoolData.Data d) {
        return x.getType() == f.getType() || d.mixSpecies() && boids(x) && x.species().tier() == f.species().tier();
    }

    static void refresh(ServerLevel level, FishEntity f, SchoolMind m, SchoolData.Data d, long now) {
        m.lookedAt = now;
        if (!f.isInWater()) {
            for (int i = 0; i < m.count; i++) {
                m.near[i] = null;
            }
            m.count = 0;
            return;
        }
        int oldCount = m.count;
        FishEntity[] old = oldCount == 0 ? null : java.util.Arrays.copyOf(m.near, oldCount);
        neighbourQueries++;
        double r = d.radius();
        List<FishEntity> list = level.getEntitiesOfClass(FishEntity.class, f.getBoundingBox().inflate(r),
            x -> x != f && x.isAlive() && x.isInWater() && kin(f, x, d));
        int k = Math.min(d.neighbours(), m.near.length);
        int n = 0;
        double[] dist = new double[k];
        double r2 = r * r;
        for (FishEntity x : list) {
            double q = x.distanceToSqr(f);
            if (q > r2) {
                continue;
            }
            int i = n < k ? n++ : k;
            if (i == k && q >= dist[k - 1]) {
                continue;
            }
            if (i == k) {
                i = k - 1;
            }
            while (i > 0 && dist[i - 1] > q) {
                dist[i] = dist[i - 1];
                m.near[i] = m.near[i - 1];
                i--;
            }
            dist[i] = q;
            m.near[i] = x;
        }
        double far2 = r2 * d.tuning().remember() * d.tuning().remember();
        for (int j = 0; old != null && j < old.length && n < k; j++) {
            FishEntity x = old[j];
            if (x == null || !x.isAlive() || x.level() != level || !x.isInWater() || x.distanceToSqr(f) > far2) {
                continue;
            }
            boolean listed = false;
            for (int i = 0; i < n && !listed; i++) {
                listed = m.near[i] == x;
            }
            if (!listed) {
                m.near[n++] = x;
            }
        }
        for (int i = n; i < Math.max(oldCount, m.count); i++) {
            m.near[i] = null;
        }
        m.count = n;
    }

    private static boolean inWater(Player p) {
        return p.isInWater() || Water.isWater(p.level(), p.blockPosition());
    }

    private static boolean threatens(Player p, FishEntity f) {
        return p.level() == f.level() && p.isAlive() && !p.isSpectator() && p.getVehicle() == null && !SeagrassFollowGoal.holds(p) && inWater(p);
    }

    static void scan(ServerLevel level, FishEntity f, SchoolMind m, SchoolData.Data d, long now) {
        if (!startleable(f, now)) {
            m.threatId = -1;
            return;
        }
        playerLooks++;
        Player best = null;
        double track = d.notice(f.species().tier()) + d.tuning().trackBeyond();
        double bestQ = track * track;
        for (Player p : level.players()) {
            double q = p.distanceToSqr(f);
            if (q < bestQ && threatens(p, f)) {
                best = p;
                bestQ = q;
            }
        }
        for (Player p : STAND_INS) {
            double q = p.distanceToSqr(f);
            if (q < bestQ && threatens(p, f)) {
                best = p;
                bestQ = q;
            }
        }
        if (best == null) {
            m.threatId = -1;
            calmDown(m, now);
            return;
        }
        double dist = Math.sqrt(bestQ);
        long gap = now - m.threatSeenAt;
        boolean known = m.threatId == best.getId() && gap > 0 && gap <= d.scanTicks() * 2L;
        double closing = known ? (m.threatDist - dist) / gap : 0.0;
        Vec3 vel = known ? best.position().subtract(m.threatAt).scale(1.0 / gap) : Vec3.ZERO;
        m.threatId = best.getId();
        m.threatDist = dist;
        m.threatAt = best.position();
        m.threatSeenAt = now;
        boolean near = dist <= d.close(f.species().tier());
        boolean seen = near || !behind(f, best.position(), d.rearCone());
        if (now < m.fleeUntil) {
            m.threat = best.position();
            m.threatVel = vel;
        }
        if (dist <= d.notice(f.species().tier()) && seen && (near || closing > d.calmSpeed()) && now >= m.nextBurst) {
            startle(level, f, m, d, best.position(), vel, ++waves, 0, true, now);
        } else if (known && dist > d.close(f.species().tier()) && heading(vel, best.position(), f.position()) <= d.calmSpeed()) {
            calmDown(m, now);
        }
    }

    private static double heading(Vec3 vel, Vec3 at, Vec3 to) {
        double dx = to.x - at.x, dz = to.z - at.z;
        double l = Math.sqrt(dx * dx + dz * dz);
        return l < 1.0E-6 ? 0.0 : (vel.x * dx + vel.z * dz) / l;
    }

    private static void calmDown(SchoolMind m, long now) {
        int after = SchoolData.get().tuning().calmAfter();
        if (now < m.fleeUntil && now - m.startledAt >= after) {
            m.burstUntil = Math.min(m.burstUntil, now);
            m.fleeUntil = Math.min(m.fleeUntil, now + after);
        }
    }

    static boolean behind(FishEntity f, Vec3 at, double cone) {
        double dx = at.x - f.getX(), dz = at.z - f.getZ();
        double h = Math.sqrt(dx * dx + dz * dz);
        if (h < 1.0E-6 || cone <= 0) {
            return false;
        }
        float yaw = f.getYRot() * Mth.DEG_TO_RAD;
        double dot = (-Mth.sin(yaw) * dx + Mth.cos(yaw) * dz) / h;
        return dot < -Math.cos(Math.toRadians(cone / 2.0));
    }

    private static void hurt(ServerLevel level, FishEntity f, SchoolMind m, SchoolData.Data d, long now) {
        LivingEntity by = f.getLastHurtByMob();
        Vec3 from = by != null && by.distanceToSqr(f) < 32 * 32 ? by.position() : f.position();
        int wave = ++waves;
        if (startleable(f, now)) {
            startle(level, f, m, d, from, Vec3.ZERO, wave, 0, true, now);
        } else {
            m.wave = wave;
            m.hop = 0;
            pass(level, f, m, d, from, Vec3.ZERO, wave, 1, now);
        }
    }

    static void startle(ServerLevel level, FishEntity f, SchoolMind m, SchoolData.Data d, Vec3 threat, Vec3 vel, int wave, int hop, boolean saw,
                        long now) {
        if (m.wave == wave) {
            return;
        }
        m.wave = wave;
        m.hop = hop;
        m.threat = threat;
        m.threatVel = vel;
        m.saw = saw;
        m.startledAt = now;
        m.burstUntil = now + d.burstTicks();
        m.nextBurst = now + d.againTicks();
        m.fleeUntil = now + Math.max(d.againTicks(), d.burstTicks());
        m.pendingAt = 0;
        startles++;
        if (m.count > 0 && boids(f)) {
            double x = f.getX(), y = f.getY(), z = f.getZ();
            int n = 1;
            for (int i = 0; i < m.count; i++) {
                FishEntity o = m.near[i];
                if (o != null && o.isAlive()) {
                    x += o.getX();
                    y += o.getY();
                    z += o.getZ();
                    n++;
                }
            }
            m.home = new Vec3(x / n, y / n, z / n);
            m.homeUntil = now + d.burstTicks() + d.regroupTicks();
        }
        if (hop < d.waveHops()) {
            pass(level, f, m, d, threat, vel, wave, hop + 1, now);
        }
    }

    private static void pass(ServerLevel level, FishEntity f, SchoolMind m, SchoolData.Data d, Vec3 threat, Vec3 vel, int wave, int hop, long now) {
        if (d.schooling() && boids(f) && m.count > 0) {
            for (int i = 0; i < m.count; i++) {
                FishEntity n = m.near[i];
                if (n != null && n.isAlive() && n.level() == level) {
                    schedule(f, n, d, threat, vel, wave, hop, now);
                }
            }
            return;
        }
        if (d.waveRadius() <= 0) {
            return;
        }
        waveQueries++;
        for (FishEntity n : level.getEntitiesOfClass(FishEntity.class, f.getBoundingBox().inflate(d.waveRadius()), x -> x != f && x.isAlive())) {
            if (n.distanceToSqr(f) <= d.waveRadius() * d.waveRadius()) {
                schedule(f, n, d, threat, vel, wave, hop, now);
            }
        }
    }

    private static void schedule(FishEntity from, FishEntity n, SchoolData.Data d, Vec3 threat, Vec3 vel, int wave, int hop, long now) {
        SchoolMind nm = n.mind();
        if (nm.wave == wave || nm.pendingAt != 0 && nm.pendingWave == wave) {
            return;
        }
        long at = now + Math.max(1L, Math.round(Math.sqrt(n.distanceToSqr(from)) * d.waveDelay()));
        if (nm.pendingAt != 0 && nm.pendingAt <= at) {
            return;
        }
        nm.pendingAt = at;
        nm.pendingThreat = threat;
        nm.pendingVel = vel;
        nm.pendingWave = wave;
        nm.pendingHop = hop;
    }

    enum Mode { SCHOOL, BURST, AWAY }

    private static Vec3 forward(FishEntity f) {
        float yaw = f.getYRot() * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(yaw), 0.0, Mth.cos(yaw));
    }

    private static boolean water(Level level, BlockPos.MutableBlockPos p, double x, double y, double z) {
        blockReads++;
        return Water.isWater(level, p.set(x, y, z));
    }

    static void sense(FishEntity f, SchoolMind m, SchoolData.Data d, double pace) {
        Level level = f.level();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        Vec3 hd = forward(f);
        double w = f.getBbWidth(), h = f.getBbHeight();
        double cy = f.getY() + h * 0.5;
        double reach = w / 2.0 + d.lookAhead() + pace * d.lookTicks();
        m.wallPush = Vec3.ZERO;
        {
            double r = w / 2.0 + 1.0;
            boolean rightOpen = water(level, p, f.getX() - hd.z * r, cy, f.getZ() + hd.x * r);
            boolean leftOpen = water(level, p, f.getX() + hd.z * r, cy, f.getZ() - hd.x * r);
            if (rightOpen != leftOpen) {
                int away = rightOpen ? 1 : -1;
                m.wallPush = new Vec3(-hd.z * away, 0.0, hd.x * away);
            }
        }
        if (water(level, p, f.getX() + hd.x * reach, cy, f.getZ() + hd.z * reach)) {
            m.avoid = Vec3.ZERO;
            if ((m.side != 0 || m.vside != 0) && ++m.clear > 3) {
                m.side = 0;
                m.vside = 0;
            }
        } else {
            m.clear = 0;
            boolean up = water(level, p, f.getX() + hd.x * reach, f.getY() + h + 2.0, f.getZ() + hd.z * reach);
            boolean down = water(level, p, f.getX() + hd.x * reach, f.getY() - 2.0, f.getZ() + hd.z * reach);
            int vvote = 0, vote = 0;
            for (int i = 0; i < m.count; i++) {
                FishEntity n = m.near[i];
                if (n != null && n.isAlive()) {
                    vote += n.mind().side;
                    vvote += n.mind().vside;
                }
            }
            int vprefer = vvote != 0 ? Integer.signum(vvote) : m.vside;
            int vs = vprefer != 0 && (vprefer > 0 ? up : down) ? vprefer : up ? 1 : down ? -1 : 0;
            if (vs != 0) {
                m.vside = vs;
                m.side = 0;
                m.avoid = new Vec3(hd.x * 0.3, vs, hd.z * 0.3);
            } else {
                m.vside = 0;
                double c = Math.cos(Math.toRadians(60)), s = Math.sin(Math.toRadians(60));
                boolean right = water(level, p, f.getX() + (hd.x * c - hd.z * s) * reach, cy, f.getZ() + (hd.z * c + hd.x * s) * reach);
                boolean left = water(level, p, f.getX() + (hd.x * c + hd.z * s) * reach, cy, f.getZ() + (hd.z * c - hd.x * s) * reach);
                int prefer = vote != 0 ? Integer.signum(vote) : m.side;
                int side;
                if (prefer != 0 && (prefer > 0 ? right : left)) {
                    side = prefer;
                } else if (right != left) {
                    side = right ? 1 : -1;
                } else if (right) {
                    side = f.getRandom().nextBoolean() ? 1 : -1;
                } else {
                    side = 0;
                }
                m.side = side;
                m.avoid = side == 0 ? hd.scale(-1.0) : new Vec3(-hd.z * side, 0.0, hd.x * side).add(hd.scale(-0.3));
            }
        }
        boolean above = water(level, p, f.getX(), f.getY() + h + 1.5, f.getZ());
        boolean below = water(level, p, f.getX(), f.getY() - 1.0, f.getZ());
        m.depth = !above ? -1 : !below ? 1 : 0;
    }

    static Vec3 direction(FishEntity f, SchoolMind m, SchoolData.Data d, Mode mode, long now) {
        SchoolData.Weights w = d.weights();
        Vec3 pos = f.position();
        Vec3 fwd = forward(f);
        double sx = 0, sy = 0, sz = 0, ax = 0, ay = 0, az = 0, cx = 0, cy = 0, cz = 0;
        int n = 0;
        double reach2 = d.radius() * d.radius() * 2.25;
        for (int i = 0; i < m.count; i++) {
            FishEntity x = m.near[i];
            if (x == null || !x.isAlive() || x.level() != f.level()) {
                continue;
            }
            double dx = x.getX() - pos.x, dy = x.getY() - pos.y, dz = x.getZ() - pos.z;
            double q = dx * dx + dy * dy + dz * dz;
            if (q > reach2) {
                continue;
            }
            double dist = Math.sqrt(q);
            double sp = Math.max(d.spacingMin(), d.spacing() * Math.max(f.getBbWidth(), x.getBbWidth()));
            if (dist < sp && dist > 1.0E-4) {
                double k = (sp - dist) / sp / dist;
                sx -= dx * k;
                sy -= dy * k;
                sz -= dz * k;
            }
            Vec3 xv = x.getDeltaMovement();
            double xl = xv.length();
            if (xl > 0.02) {
                ax += xv.x / xl;
                ay += xv.y / xl;
                az += xv.z / xl;
            } else {
                float yaw = x.getYRot() * Mth.DEG_TO_RAD;
                ax += -Mth.sin(yaw);
                az += Mth.cos(yaw);
            }
            cx += dx;
            cy += dy;
            cz += dz;
            n++;
        }
        double vx = 0, vy = 0, vz = 0;
        vx += sx * w.separation();
        vy += sy * w.separation();
        vz += sz * w.separation();
        if (n > 0) {
            double al = Math.sqrt(ax * ax + ay * ay + az * az);
            if (al > 1.0E-6) {
                double k = w.alignment() * (mode == Mode.BURST ? d.tuning().burstAlignment() : mode == Mode.AWAY ? d.tuning().awayAlignment() : 1.0);
                vx += ax / al * k;
                vy += ay / al * k;
                vz += az / al * k;
            }
            cx /= n;
            cy /= n;
            cz /= n;
            double cl = Math.sqrt(cx * cx + cy * cy + cz * cz);
            double sp = Math.max(d.spacingMin(), d.spacing() * f.getBbWidth());
            m.apart = Mth.clamp((cl - sp) / d.radius(), 0.0, 1.0);
            if (cl > 1.0E-6) {
                double k = Mth.clamp((cl - sp) / (d.radius() * 0.5), 0.0, 2.0) * (mode == Mode.SCHOOL ? 1.0 : mode == Mode.AWAY ? 0.3 : 0.0);
                vx += cx / cl * k * w.cohesion();
                vy += cy / cl * k * w.cohesion();
                vz += cz / cl * k * w.cohesion();
            }
        }
        if (mode == Mode.SCHOOL && m.home != null) {
            double hx = m.home.x - pos.x, hy = m.home.y - pos.y, hz = m.home.z - pos.z;
            double hl = Math.sqrt(hx * hx + hy * hy + hz * hz);
            if (now >= m.homeUntil || hl < 2.0) {
                m.home = null;
            } else {
                double k = d.tuning().home() * Mth.clamp(hl / d.radius(), 0.3, 1.0);
                vx += hx / hl * k;
                vy += hy / hl * k;
                vz += hz / hl * k;
            }
        }
        if (mode == Mode.SCHOOL) {
            if (Float.isNaN(m.wanderYaw)) {
                m.wanderYaw = f.getYRot();
            }
            m.wanderYaw += (f.getRandom().nextFloat() * 2.0F - 1.0F) * (float) d.wanderTurn();
            m.wanderPitch = Mth.clamp(m.wanderPitch + (f.getRandom().nextFloat() * 2.0F - 1.0F) * (float) d.wanderTurn() * 0.5F,
                (float) -d.wanderPitch(), (float) d.wanderPitch());
            float wy = m.wanderYaw * Mth.DEG_TO_RAD, wp = m.wanderPitch * Mth.DEG_TO_RAD;
            vx += -Mth.sin(wy) * Mth.cos(wp) * w.wander();
            vy += Mth.sin(wp) * w.wander();
            vz += Mth.cos(wy) * Mth.cos(wp) * w.wander();
        }
        boolean blocked = m.avoid != Vec3.ZERO;
        if (mode != Mode.SCHOOL && m.threat != null) {
            double fx = pos.x - m.threat.x, fy = pos.y - m.threat.y, fz = pos.z - m.threat.z;
            fy = Math.min(fy, 0.3 * Math.sqrt(fx * fx + fz * fz) + 0.3);
            double fl = Math.sqrt(fx * fx + fy * fy + fz * fz);
            if (fl > 1.0E-6) {
                double k = w.flee() * (mode == Mode.BURST ? 1.0 : 0.3);
                vx += fx / fl * k;
                vy += fy / fl * k;
                vz += fz / fl * k;
                Vec3 tv = m.threatVel;
                double ts = Math.sqrt(tv.x * tv.x + tv.z * tv.z);
                if (ts > d.calmSpeed()) {
                    double ux = tv.x / ts, uz = tv.z / ts;
                    double along = fx * ux + fz * uz;
                    double px = fx - ux * along, pz = fz - uz * along;
                    double pl = Math.sqrt(px * px + pz * pz);
                    double off = Math.min(1.0, pl / 1.5);
                    if (n > 0 && off < 0.5) {
                        int sideOf = pl > 1.0E-3 ? 0 : (f.getId() & 1) == 0 ? 1 : -1;
                        if (sideOf != 0) {
                            px = -uz * sideOf;
                            pz = ux * sideOf;
                            pl = 1.0;
                        }
                        off = 0.5;
                    }
                    if (pl > 1.0E-3) {
                        double lk = k * d.tuning().sideways() * (along > 0 ? 1.0 : 1.0 / 3.0) * off * (mode == Mode.BURST ? 1.0 : 2.0);
                        vx += px / pl * lk;
                        vz += pz / pl * lk;
                    }
                }
            }
        }
        if (blocked) {
            double k = w.avoid() + (mode != Mode.SCHOOL ? w.flee() : 0.0);
            vx += m.avoid.x * k;
            vy += m.avoid.y * k;
            vz += m.avoid.z * k;
        }
        if (m.wallPush != Vec3.ZERO) {
            double k = w.avoid() * 0.5 + (mode != Mode.SCHOOL ? w.flee() * 0.5 : 0.0);
            vx += m.wallPush.x * k;
            vz += m.wallPush.z * k;
        }
        vy *= d.levelling();
        vy += m.depth * w.depth();
        if (m.depth < 0 && vy > 0) {
            vy = -0.2;
        } else if (m.depth > 0 && vy < 0) {
            vy = 0.2;
        }
        double hl = Math.sqrt(vx * vx + vz * vz);
        if (hl < 1.0E-3) {
            vx = fwd.x;
            vz = fwd.z;
            hl = 1.0;
        }
        double steep = mode == Mode.BURST || blocked && m.avoid.y != 0.0 ? 1.0 : d.maxSlope();
        vy = Mth.clamp(vy, -steep * hl, steep * hl);
        return new Vec3(vx, vy, vz);
    }

    static double pace(FishEntity f, SchoolMind m, SchoolData.Data d, Mode mode) {
        Tier t = f.species().tier();
        return switch (mode) {
            case BURST -> d.fleePace(t);
            case AWAY -> d.pace(t) * d.tuning().awayPace();
            case SCHOOL -> d.pace(t) * (1.0 + d.tuning().catchUp() * m.apart);
        };
    }

    private static float turn(FishEntity f, SchoolData.Data d, Mode mode) {
        Tier t = f.species().tier();
        float k = t == Tier.VERY_LARGE || t == Tier.GIANT ? (float) d.tuning().bigTurn() : 1.0F;
        return (mode == Mode.BURST ? d.turnFlee() : d.turnCalm()) * k;
    }

    static void steer(FishEntity f, SchoolMind m, SchoolData.Data d, Mode mode, long now) {
        double pace = pace(f, m, d, mode);
        if ((f.tickCount + f.getId()) % d.lookTicks() == 0) {
            sense(f, m, d, pace);
        }
        f.steerControl().steer(direction(f, m, d, mode, now), pace, turn(f, d, mode), mode == Mode.BURST ? d.tuning().burstAccel() : 0.0,
            d.tuning().turnInPlace());
    }

    public static class SchoolGoal extends Goal {
        private final FishEntity fish;

        public SchoolGoal(FishEntity fish) {
            this.fish = fish;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE));
        }

        private boolean ok() {
            SchoolMind m = this.fish.mind();
            return SchoolData.get().schooling() && m.count > 0 && free(this.fish, this.fish.level().getGameTime());
        }

        @Override
        public boolean canUse() {
            return this.ok();
        }

        @Override
        public boolean canContinueToUse() {
            return this.ok();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            this.fish.getNavigation().stop();
        }

        @Override
        public void stop() {
            this.fish.steerControl().release();
        }

        @Override
        public void tick() {
            steer(this.fish, this.fish.mind(), SchoolData.get(), Mode.SCHOOL, this.fish.level().getGameTime());
        }
    }

    public static class FleeGoal extends Goal {
        private final FishEntity fish;

        public FleeGoal(FishEntity fish) {
            this.fish = fish;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE));
        }

        private boolean ok() {
            long now = this.fish.level().getGameTime();
            return SchoolData.get().fleeing() && now < this.fish.mind().fleeUntil && startleable(this.fish, now);
        }

        @Override
        public boolean canUse() {
            return this.ok();
        }

        @Override
        public boolean canContinueToUse() {
            return this.ok();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            this.fish.getNavigation().stop();
        }

        @Override
        public void stop() {
            this.fish.steerControl().release();
        }

        @Override
        public void tick() {
            long now = this.fish.level().getGameTime();
            SchoolMind m = this.fish.mind();
            SchoolData.Data d = SchoolData.get();
            if (now < m.burstUntil && m.threat != null) {
                Vec3 at = m.threat.add(m.threatVel.scale(Math.min(now - m.threatSeenAt, 20L)));
                double far = d.notice(this.fish.species().tier());
                boolean chased = m.count == 0 && heading(m.threatVel, at, this.fish.position()) > d.calmSpeed();
                if (this.fish.distanceToSqr(at) > far * far && !chased) {
                    m.burstUntil = now;
                }
            }
            steer(this.fish, m, d, now < m.burstUntil ? Mode.BURST : Mode.AWAY, now);
        }
    }

    public static class PlayerAvoid extends AvoidEntityGoal<Player> {
        private final FishEntity fish;

        public PlayerAvoid(FishEntity fish) {
            super(fish, Player.class, 8.0F, 1.6, 1.4, EntitySelector.NO_SPECTATORS::test);
            this.fish = fish;
        }

        @Override
        public boolean canUse() {
            if (SchoolData.get().fleeing() && !pet(this.fish)) {
                return false;
            }
            avoidQueries++;
            return super.canUse();
        }
    }
}
