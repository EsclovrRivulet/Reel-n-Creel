package io.github.esclovrrivulet.creel.fish;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import io.github.esclovrrivulet.creel.CreelMod;

import java.io.Reader;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

public final class Sizes {
    private static final Logger LOG = LoggerFactory.getLogger("creel");

    public record Table(Map<Size, Float> scale, Map<Size, Integer> weight, Map<Tier, Map<Size, Integer>> tierWeight, float wobble) {
        Map<Size, Integer> weights(Tier t) {
            return this.tierWeight.getOrDefault(t, this.weight);
        }
    }

    private static final Table DEFAULTS = new Table(
        Map.of(Size.SMALL, 0.8F, Size.ORDINARY, 1.0F, Size.LARGE, 1.25F, Size.TROPHY, 1.5F),
        Map.of(Size.SMALL, 15, Size.ORDINARY, 60, Size.LARGE, 20, Size.TROPHY, 5),
        Map.of(Tier.GIANT, Map.of(Size.SMALL, 15, Size.ORDINARY, 60, Size.LARGE, 25, Size.TROPHY, 0)),
        0.04F);

    private static volatile Table current = DEFAULTS;

    private Sizes() {}

    public static float scale(Size s) {
        return current.scale().get(s);
    }

    public static float wobble() {
        return current.wobble();
    }

    public static float hatchling() {
        Table t = current;
        return t.scale().get(Size.SMALL) * (1.0F - t.wobble());
    }

    public static Rolled roll(Tier tier, RandomSource r) {
        Table t = current;
        Map<Size, Integer> w = t.weights(tier);
        int total = 0;
        for (Size s : Size.values()) {
            total += w.get(s);
        }
        Size pick = Size.ORDINARY;
        if (total > 0) {
            int n = r.nextInt(total);
            for (Size s : Size.values()) {
                n -= w.get(s);
                if (n < 0) {
                    pick = s;
                    break;
                }
            }
        }
        float wob = t.wobble() <= 0 ? 0 : Mth.nextFloat(r, -t.wobble(), t.wobble());
        return new Rolled(pick, t.scale().get(pick) * (1.0F + wob));
    }

    public record Rolled(Size size, float factor) {}

    public static float health(float tierHealth, float factor) {
        return Math.max(1, Math.round(tierHealth * Math.pow(factor, 1.5)));
    }

    public static String text() {
        Table t = current;
        StringBuilder sb = new StringBuilder();
        for (Size s : Size.values()) {
            sb.append(sb.isEmpty() ? "" : ", ").append(s.key).append(" x").append(t.scale().get(s)).append(' ').append(t.weight().get(s));
        }
        sb.append(", wobble ").append(t.wobble());
        for (Map.Entry<Tier, Map<Size, Integer>> e : t.tierWeight().entrySet()) {
            sb.append("; ").append(e.getKey().name().toLowerCase()).append(' ').append(e.getValue());
        }
        return sb.toString();
    }

    static Table parse(JsonObject json) {
        Map<Size, Float> scale = new EnumMap<>(DEFAULTS.scale());
        Map<Size, Integer> weight = new EnumMap<>(DEFAULTS.weight());
        JsonObject sizes = json.getAsJsonObject("sizes");
        for (Size s : Size.values()) {
            if (sizes != null && sizes.has(s.key)) {
                JsonObject o = sizes.getAsJsonObject(s.key);
                if (o.has("scale")) {
                    scale.put(s, o.get("scale").getAsFloat());
                }
                if (o.has("weight")) {
                    weight.put(s, o.get("weight").getAsInt());
                }
            }
            if (scale.get(s) <= 0 || weight.get(s) < 0) {
                throw new IllegalArgumentException(s.key + ": scale must be above 0 and weight 0 or more");
            }
        }
        Map<Tier, Map<Size, Integer>> tiers = new EnumMap<>(Tier.class);
        JsonObject tj = json.getAsJsonObject("tiers");
        if (tj != null) {
            for (String k : tj.keySet()) {
                Tier tier = Tier.valueOf(k.toUpperCase());
                Map<Size, Integer> w = new EnumMap<>(weight);
                JsonObject o = tj.getAsJsonObject(k);
                for (Size s : Size.values()) {
                    if (o.has(s.key)) {
                        int v = o.get(s.key).getAsInt();
                        if (v < 0) {
                            throw new IllegalArgumentException(k + "." + s.key + ": weight must be 0 or more");
                        }
                        w.put(s, v);
                    }
                }
                tiers.put(tier, w);
            }
        }
        float wobble = json.has("wobble") ? json.get("wobble").getAsFloat() : DEFAULTS.wobble();
        if (wobble < 0 || wobble >= 1) {
            throw new IllegalArgumentException("wobble must be 0 or more and below 1");
        }
        return new Table(scale, weight, tiers, wobble);
    }

    public static final Identifier RELOAD_ID = Identifier.fromNamespaceAndPath(CreelMod.MOD_ID, "sizes");
    private static final Identifier FILE = Identifier.fromNamespaceAndPath(CreelMod.MOD_ID, "sizes.json");
    public static final PreparableReloadListener RELOADER = new SimplePreparableReloadListener<Table>() {
        @Override
        protected Table prepare(ResourceManager manager, ProfilerFiller profiler) {
            Optional<Resource> res = manager.getResource(FILE);
            if (res.isEmpty()) {
                LOG.warn("creel: no data/creel/sizes.json, the default sizes apply");
                return DEFAULTS;
            }
            try (Reader r = res.get().openAsReader()) {
                return parse(JsonParser.parseReader(r).getAsJsonObject());
            } catch (Exception ex) {
                LOG.error("creel: bad data/creel/sizes.json, the default sizes apply: {}", ex.getMessage());
                return DEFAULTS;
            }
        }

        @Override
        protected void apply(Table data, ResourceManager manager, ProfilerFiller profiler) {
            current = data;
            LOG.info("creel: fish sizes {}", text());
        }
    };
}
