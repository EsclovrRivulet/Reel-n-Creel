package io.github.esclovrrivulet.creel.fishing;

import io.github.esclovrrivulet.creel.fish.Tier;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class RodTable {
    private RodTable() {}

    public static final int FLEX_MIN = -2, FLEX_MAX = 6, FLEX_LINE_IN_MAX = 0;

    public record Rod(String id, int tier, List<Tier> classes, double[] chances, float cast, float tipX, float tipY, float tipZ,
                      float gripX, float gripY, float gripZ, float[] flexTips) {
        public Tier lower() {
            return this.classes.getFirst();
        }

        public Tier upper() {
            return this.classes.getLast();
        }

        public int durability() {
            return 32 + 32 * this.tier;
        }

        public float flexTip(int step, int axis) {
            int k = Math.max(FLEX_MIN, Math.min(FLEX_MAX, step)) - FLEX_MIN;
            return this.flexTips[k * 3 + axis];
        }
    }

    public static final List<Rod> ALL = List.of(
        new Rod("panfish_rod", 1, List.of(Tier.TINY, Tier.SMALL), new double[] {65.0, 35.0}, 0.8F, 21.2383F, 21.2383F, 8.0000F, 4.6213F, 4.6213F, 8.0000F,
            new float[] {20.2520F, 22.0731F, 8.0000F, 20.7622F, 21.6765F, 8.0000F, 21.2383F, 21.2383F, 8.0000F, 22.2300F, 19.7855F, 8.0000F, 22.8909F, 18.1420F, 8.0000F, 23.3072F, 16.4184F, 8.0000F, 23.5160F, 14.6528F, 8.0000F, 23.5192F, 12.8937F, 8.0000F, 23.3671F, 11.1246F, 8.0000F}),
        new Rod("trout_rod", 2, List.of(Tier.SMALL, Tier.MEDIUM), new double[] {65.0, 35.0}, 1.0F, 33.2591F, 33.2591F, 8.0000F, 4.6213F, 4.6213F, 8.0000F,
            new float[] {31.3472F, 34.8758F, 8.0000F, 32.3363F, 34.1080F, 8.0000F, 33.2591F, 33.2591F, 8.0000F, 35.1770F, 30.4401F, 8.0000F, 36.4539F, 27.2679F, 8.0000F, 37.2554F, 23.9414F, 8.0000F, 37.6466F, 20.5426F, 8.0000F, 37.6789F, 17.1212F, 8.0000F, 37.3785F, 13.7110F, 8.0000F}),
        new Rod("salmon_rod", 3, List.of(Tier.MEDIUM, Tier.LARGE), new double[] {65.0, 35.0}, 1.15F, 33.2591F, 33.2591F, 8.0000F, 4.6213F, 4.6213F, 8.0000F,
            new float[] {31.2054F, 34.9956F, 8.0000F, 32.2679F, 34.1709F, 8.0000F, 33.2591F, 33.2591F, 8.0000F, 35.3208F, 30.2274F, 8.0000F, 36.6908F, 26.8205F, 8.0000F, 37.5465F, 23.2527F, 8.0000F, 37.9675F, 19.6030F, 8.0000F, 38.0038F, 15.9294F, 8.0000F, 37.6843F, 12.2663F, 8.0000F}),
        new Rod("surf_rod", 4, List.of(Tier.LARGE, Tier.VERY_LARGE), new double[] {65.0, 35.0}, 1.4F, 34.6734F, 34.6734F, 8.0000F, 4.6213F, 4.6213F, 8.0000F,
            new float[] {32.5837F, 36.4400F, 8.0000F, 33.6648F, 35.6010F, 8.0000F, 34.6734F, 34.6734F, 8.0000F, 36.7682F, 31.5947F, 8.0000F, 38.1631F, 28.1295F, 8.0000F, 39.0374F, 24.4969F, 8.0000F, 39.4668F, 20.7820F, 8.0000F, 39.5029F, 17.0436F, 8.0000F, 39.1765F, 13.3163F, 8.0000F}),
        new Rod("big_game_rod", 5, List.of(Tier.VERY_LARGE, Tier.GIANT), new double[] {65.0, 35.0}, 1.0F, 26.8952F, 26.8952F, 8.0000F, 4.6213F, 4.6213F, 8.0000F,
            new float[] {25.6602F, 27.9401F, 8.0000F, 26.2990F, 27.4437F, 8.0000F, 26.8952F, 26.8952F, 8.0000F, 28.1385F, 25.0740F, 8.0000F, 28.9660F, 23.0179F, 8.0000F, 29.4849F, 20.8599F, 8.0000F, 29.7417F, 18.6522F, 8.0000F, 29.7444F, 16.4523F, 8.0000F, 29.5496F, 14.2454F, 8.0000F}),
        new Rod("mariner_rod", 6, List.of(Tier.TINY, Tier.SMALL, Tier.MEDIUM, Tier.LARGE, Tier.VERY_LARGE, Tier.GIANT), new double[] {24.0, 24.0, 22.0, 16.0, 9.0, 5.0}, 1.0F, 31.8449F, 31.8449F, 8.0000F, 4.6213F, 4.6213F, 8.0000F,
            new float[] {29.9688F, 33.4313F, 8.0000F, 30.9394F, 32.6778F, 8.0000F, 31.8449F, 31.8449F, 8.0000F, 33.7263F, 29.0791F, 8.0000F, 34.9781F, 25.9680F, 8.0000F, 35.7660F, 22.7034F, 8.0000F, 36.1512F, 19.3677F, 8.0000F, 36.1845F, 16.0087F, 8.0000F, 35.8908F, 12.6605F, 8.0000F}));

    public static final Map<String, Rod> BY_ID = ALL.stream().collect(Collectors.toMap(Rod::id, Function.identity()));
}
