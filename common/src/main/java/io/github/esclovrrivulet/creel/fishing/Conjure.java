package io.github.esclovrrivulet.creel.fishing;

import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import io.github.esclovrrivulet.creel.CreelMod;
import io.github.esclovrrivulet.creel.fish.FishTable;
import io.github.esclovrrivulet.creel.fish.Species;
import io.github.esclovrrivulet.creel.fish.Tier;
import io.github.esclovrrivulet.creel.habitat.FishHabitat;
import io.github.esclovrrivulet.creel.habitat.FishSpawner;
import io.github.esclovrrivulet.creel.habitat.Habitat;
import io.github.esclovrrivulet.creel.habitat.HabitatData;
import io.github.esclovrrivulet.creel.habitat.SizeClass;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import io.github.esclovrrivulet.creel.compat.Compat;

public final class Conjure {
    private Conjure() {}

    public record Catch(Species species, EntityType<? extends AbstractFish> type, Tier tier) {
        public String id() {
            return this.species == null ? "minecraft:salmon" : this.species.id();
        }
    }

    public static final Tier VANILLA_SALMON_TIER = Tier.MEDIUM;

    private static final Map<Tier, List<Species>> BY_TIER = new EnumMap<>(Tier.class);

    static {
        for (Tier t : Tier.values()) {
            BY_TIER.put(t, new ArrayList<>());
        }
        for (Species s : FishTable.ALL) {
            BY_TIER.get(s.tier()).add(s);
        }
    }

    private record Option(Species species, double weight) {}

    private static List<Option> options(Habitat.Reading r, Tier t, boolean salmonRun) {
        List<Option> out = new ArrayList<>();
        for (Species s : BY_TIER.get(t)) {
            FishHabitat h = HabitatData.get(s.id());
            if (h != null && h.enabled() && r.suits(h)) {
                out.add(new Option(s, FishSpawner.weight(s, h)));
            }
        }
        if (t == VANILLA_SALMON_TIER && salmonRun) {
            out.add(new Option(null, FishSpawner.VANILLA_SALMON_WEIGHT));
        }
        return out;
    }

    private static boolean salmonRun(Habitat.Reading r) {
        for (Species s : FishSpawner.species(SizeClass.SALMON)) {
            FishHabitat h = HabitatData.get(s.id());
            if (h != null && h.enabled() && r.suits(h)) {
                return true;
            }
        }
        return false;
    }

    public static List<Tier> tiers(Habitat.Reading r, FishingData.RodData rod) {
        List<Tier> out = new ArrayList<>(rod == null ? 0 : rod.classes().size());
        if (r.place() == null || rod == null) {
            return out;
        }
        boolean run = salmonRun(r);
        for (Tier t : rod.classes()) {
            if (!out.contains(t) && !options(r, t, run).isEmpty()) {
                out.add(t);
            }
        }
        return out;
    }

    public static boolean anyBites(Habitat.Reading r, FishingData.RodData rod) {
        return !tiers(r, rod).isEmpty();
    }

    public static Catch pick(Habitat.Reading r, FishingData.RodData rod, int luck, RandomSource random) {
        List<Tier> tiers = tiers(r, rod);
        double total = 0;
        for (Tier t : tiers) {
            total += FishingData.biteWeight(rod, t, luck);
        }
        if (tiers.isEmpty()) {
            return null;
        }
        Tier chosen = tiers.getLast();
        if (total > 0) {
            double roll = random.nextDouble() * total;
            for (Tier t : tiers) {
                roll -= FishingData.biteWeight(rod, t, luck);
                if (roll < 0) {
                    chosen = t;
                    break;
                }
            }
        }
        List<Option> o = options(r, chosen, salmonRun(r));
        double sum = 0;
        for (Option x : o) {
            sum += x.weight();
        }
        double pick = random.nextDouble() * sum;
        Option got = o.getLast();
        for (Option x : o) {
            pick -= x.weight();
            if (pick < 0) {
                got = x;
                break;
            }
        }
        return got.species() == null ? new Catch(null, Compat.SALMON, chosen)
            : new Catch(got.species(), CreelMod.FISH.get(got.species().id()), chosen);
    }
}
