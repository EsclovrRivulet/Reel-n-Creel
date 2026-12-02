package io.github.esclovrrivulet.creel.entity.school;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.esclovrrivulet.creel.CreelMod;
import io.github.esclovrrivulet.creel.fish.Tier;
import java.io.Reader;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SchoolData {
    private static final Logger LOG = LoggerFactory.getLogger("creel");

    public record Weights(double separation, double alignment, double cohesion, double wander, double avoid, double depth, double flee) {}

    public record Tuning(double trackBeyond, int calmAfter, double catchUp, double burstAccel, double awayPace, double bigTurn, double remember,
                         double home, double sideways, double burstAlignment, double awayAlignment, double turnInPlace) {}

    public record Data(boolean schooling, boolean fleeing, boolean mixSpecies, int neighbours, double radius, int refreshTicks, int lookTicks,
                       double spacing, double spacingMin, Weights weights, double wanderTurn, double wanderPitch, double levelling, double maxSlope,
                       double lookAhead, float turnCalm, float turnFlee,
                       Map<Tier, Double> pace, Map<Tier, Double> fleePace, double notice, double close, double calmSpeed, double rearCone,
                       int scanTicks, int burstTicks, int againTicks, int regroupTicks, Tuning tuning, double waveDelay, int waveHops,
                       double waveRadius, Map<Tier, Double> noticeScale) {
        public double notice(Tier t) {
            return this.notice * this.noticeScale.getOrDefault(t, 1.0);
        }

        public double close(Tier t) {
            return this.close * this.noticeScale.getOrDefault(t, 1.0);
        }

        public double pace(Tier t) {
            return this.pace.getOrDefault(t, 1.5) / 20.0;
        }

        public double fleePace(Tier t) {
            return this.fleePace.getOrDefault(t, 8.0) / 20.0;
        }
    }

    private static Map<Tier, Double> byTier(double tiny, double small, double medium, double large, double veryLarge, double giant) {
        Map<Tier, Double> m = new EnumMap<>(Tier.class);
        m.put(Tier.TINY, tiny);
        m.put(Tier.SMALL, small);
        m.put(Tier.MEDIUM, medium);
        m.put(Tier.LARGE, large);
        m.put(Tier.VERY_LARGE, veryLarge);
        m.put(Tier.GIANT, giant);
        return m;
    }

    static final Data DEFAULTS = new Data(true, true, false, 6, 8.0, 10, 5, 1.8, 0.6,
        new Weights(2.2, 1.0, 0.9, 0.35, 3.0, 1.5, 5.0), 4.0, 15.0, 0.8, 0.6, 2.0, 10.0F, 45.0F,
        byTier(1.4, 1.6, 1.8, 2.0, 2.4, 2.4), byTier(8.0, 9.0, 9.0, 9.0, 10.5, 10.5),
        7.0, 3.0, 0.08, 60.0, 10, 30, 40, 300, new Tuning(4.0, 10, 0.6, 0.35, 1.4, 0.6, 2.0, 1.75, 1.2, 0.3, 0.5, 0.15), 2.0, 3, 5.0,
        byTier(1.0, 1.0, 1.0, 1.0, 1.7, 1.9));

    private static volatile Data current = DEFAULTS;

    private SchoolData() {}

    public static Data get() {
        return current;
    }

    public static Data swap(Data d) {
        Data was = current;
        current = d;
        return was;
    }

    private static double num(JsonObject o, String key, double def) {
        return o != null && o.has(key) ? o.get(key).getAsDouble() : def;
    }

    private static boolean bool(JsonObject o, String key, boolean def) {
        return o != null && o.has(key) ? o.get(key).getAsBoolean() : def;
    }

    private static Map<Tier, Double> tiers(JsonObject o, String key, Map<Tier, Double> def) {
        Map<Tier, Double> m = new EnumMap<>(def);
        if (o != null && o.has(key)) {
            JsonObject j = o.getAsJsonObject(key);
            for (String k : j.keySet()) {
                Tier t = Tier.valueOf(k.toUpperCase(Locale.ROOT));
                double v = j.get(k).getAsDouble();
                if (v <= 0) {
                    throw new IllegalArgumentException(key + "." + k + " must be above 0");
                }
                m.put(t, v);
            }
        }
        return m;
    }

    public static Data parse(JsonObject o) {
        Data d = DEFAULTS;
        JsonObject w = o != null && o.has("weights") ? o.getAsJsonObject("weights") : null;
        Weights dw = d.weights();
        Weights weights = new Weights(num(w, "separation", dw.separation()), num(w, "alignment", dw.alignment()), num(w, "cohesion", dw.cohesion()),
            num(w, "wander", dw.wander()), num(w, "avoid", dw.avoid()), num(w, "depth", dw.depth()), num(w, "flee", dw.flee()));
        JsonObject turn = o != null && o.has("turn") ? o.getAsJsonObject("turn") : null;
        JsonObject wave = o != null && o.has("wave") ? o.getAsJsonObject("wave") : null;
        JsonObject tu = o != null && o.has("tuning") ? o.getAsJsonObject("tuning") : null;
        Tuning dt = d.tuning();
        Tuning tuning = new Tuning(num(tu, "track_beyond", dt.trackBeyond()), (int) num(tu, "calm_after", dt.calmAfter()),
            num(tu, "catch_up", dt.catchUp()), num(tu, "burst_accel", dt.burstAccel()), num(tu, "away_pace", dt.awayPace()),
            num(tu, "big_turn", dt.bigTurn()), num(tu, "remember", dt.remember()), num(tu, "home", dt.home()), num(tu, "sideways", dt.sideways()),
            num(tu, "burst_alignment", dt.burstAlignment()), num(tu, "away_alignment", dt.awayAlignment()), num(tu, "turn_in_place", dt.turnInPlace()));
        Data r = new Data(bool(o, "schooling", d.schooling()), bool(o, "fleeing", d.fleeing()), bool(o, "mix_species", d.mixSpecies()),
            (int) num(o, "neighbours", d.neighbours()), num(o, "radius", d.radius()), (int) num(o, "refresh_ticks", d.refreshTicks()),
            (int) num(o, "look_ticks", d.lookTicks()), num(o, "spacing", d.spacing()), num(o, "spacing_min", d.spacingMin()), weights,
            num(o, "wander_turn", d.wanderTurn()), num(o, "wander_pitch", d.wanderPitch()), num(o, "levelling", d.levelling()),
            num(o, "max_slope", d.maxSlope()), num(o, "look_ahead", d.lookAhead()), (float) num(turn, "calm", d.turnCalm()),
            (float) num(turn, "flee", d.turnFlee()), tiers(o, "pace", d.pace()), tiers(o, "flee_pace", d.fleePace()), num(o, "notice", d.notice()),
            num(o, "close", d.close()), num(o, "calm_speed", d.calmSpeed()), num(o, "rear_cone", d.rearCone()), (int) num(o, "scan_ticks", d.scanTicks()),
            (int) num(o, "burst_ticks", d.burstTicks()), (int) num(o, "again_ticks", d.againTicks()), (int) num(o, "regroup_ticks", d.regroupTicks()),
            tuning, num(wave, "delay", d.waveDelay()),
            (int) num(wave, "hops", d.waveHops()), num(wave, "radius", d.waveRadius()), tiers(o, "notice_scale", d.noticeScale()));
        if (r.neighbours() < 1 || r.neighbours() > 32 || r.radius() <= 0 || r.radius() > 32 || r.refreshTicks() < 1 || r.lookTicks() < 1
            || r.spacing() < 0 || r.spacingMin() < 0 || r.wanderTurn() < 0 || r.wanderPitch() < 0 || r.wanderPitch() > 80 || r.levelling() < 0
            || r.levelling() > 1 || r.maxSlope() < 0 || r.maxSlope() > 1 || r.lookAhead() < 0 || r.turnCalm() <= 0 || r.turnFlee() <= 0
            || r.notice() < 0 || r.close() < 0 || r.calmSpeed() < 0 || r.rearCone() < 0 || r.rearCone() > 360 || r.scanTicks() < 1
            || r.burstTicks() < 1 || r.againTicks() < 1 || r.regroupTicks() < 0 || tuning.trackBeyond() < 0 || tuning.calmAfter() < 0
            || tuning.catchUp() < 0 || tuning.burstAccel() < 0 || tuning.burstAccel() > 1 || tuning.awayPace() <= 0 || tuning.bigTurn() <= 0
            || tuning.remember() < 1 || tuning.home() < 0 || tuning.sideways() < 0 || tuning.burstAlignment() < 0 || tuning.awayAlignment() < 0
            || tuning.turnInPlace() < 0 || tuning.turnInPlace() > 1 || r.waveDelay() < 0 || r.waveHops() < 0 || r.waveRadius() < 0 || r.waveRadius() > 32) {
            throw new IllegalArgumentException("a number out of range (neighbours 1..32, radius and wave.radius up to 32, the ticks 1 or more, "
                + "rear_cone 0..360, wander_pitch 0..80, levelling and max_slope 0..1, tuning.burst_accel and turn_in_place 0..1, tuning.remember 1 or more, away_pace and big_turn above 0, "
                + "the rest 0 or more)");
        }
        return r;
    }

    public static final Identifier RELOAD_ID = Identifier.fromNamespaceAndPath(CreelMod.MOD_ID, "schooling");
    private static final Identifier FILE = Identifier.fromNamespaceAndPath(CreelMod.MOD_ID, "schooling.json");

    public static final PreparableReloadListener RELOADER = new SimplePreparableReloadListener<Data>() {
        @Override
        protected Data prepare(ResourceManager manager, ProfilerFiller profiler) {
            Optional<Resource> res = manager.getResource(FILE);
            if (res.isEmpty()) {
                return DEFAULTS;
            }
            try (Reader r = res.get().openAsReader()) {
                return parse(JsonParser.parseReader(r).getAsJsonObject());
            } catch (Exception ex) {
                LOG.error("creel: bad data/creel/schooling.json, the default schooling numbers apply: {}", ex.getMessage());
                return DEFAULTS;
            }
        }

        @Override
        protected void apply(Data data, ResourceManager manager, ProfilerFiller profiler) {
            current = data;
        }
    };
}
