package io.github.esclovrrivulet.creel.fish;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class FishTable {
    private FishTable() {}

    public static final SwimRig PERCOID = new SwimRig(0.6F, 4.3F, List.of(
            new SwimRig.Limb("body_back", 'y', -0.25F, 1.0F, 0.0F, true),
            new SwimRig.Limb("body_back/tail_fin", 'y', -0.45F, 1.0F, -0.9F, true),
            new SwimRig.Limb("pectoral_right", 'z', -0.22F, 2.0F, 0.0F, false),
            new SwimRig.Limb("pectoral_left", 'z', 0.22F, 2.0F, 0.0F, false)));

    public static final SwimRig SALMONID = new SwimRig(0.6F, 4.3F, List.of(
            new SwimRig.Limb("body_back", 'y', -0.3F, 1.0F, 0.0F, true),
            new SwimRig.Limb("body_back/tail_fin", 'y', -0.5F, 1.0F, -1.2F, true),
            new SwimRig.Limb("pectoral_right", 'z', -0.2F, 2.0F, 0.0F, false),
            new SwimRig.Limb("pectoral_left", 'z', 0.2F, 2.0F, 0.0F, false)));

    public static final SwimRig SUNFISH = new SwimRig(0.6F, 4.3F, List.of(
            new SwimRig.Limb("body_back", 'y', -0.25F, 1.0F, 0.0F, true),
            new SwimRig.Limb("body_back/tail_fin", 'y', -0.45F, 1.0F, -0.9F, true),
            new SwimRig.Limb("pectoral_right", 'z', -0.22F, 2.0F, 0.0F, false),
            new SwimRig.Limb("pectoral_left", 'z', 0.22F, 2.0F, 0.0F, false)));

    public static final SwimRig PIKE = new SwimRig(0.6F, 4.0F, List.of(
            new SwimRig.Limb("body_back", 'y', -0.32F, 1.0F, 0.0F, true),
            new SwimRig.Limb("body_back/tail_fin", 'y', -0.5F, 1.0F, -1.3F, true),
            new SwimRig.Limb("pectoral_right", 'z', -0.2F, 2.0F, 0.0F, false),
            new SwimRig.Limb("pectoral_left", 'z', 0.2F, 2.0F, 0.0F, false)));

    public static final SwimRig CATFISH = new SwimRig(0.6F, 4.3F, List.of(
            new SwimRig.Limb("body_back", 'y', -0.28F, 1.0F, 0.0F, true),
            new SwimRig.Limb("body_back/tail_fin", 'y', -0.45F, 1.0F, -1.0F, true),
            new SwimRig.Limb("pectoral_right", 'z', -0.2F, 2.0F, 0.0F, false),
            new SwimRig.Limb("pectoral_left", 'z', 0.2F, 2.0F, 0.0F, false)));

    public static final SwimRig SUCKER = new SwimRig(0.6F, 4.3F, List.of(
            new SwimRig.Limb("body_back", 'y', -0.25F, 1.0F, 0.0F, true),
            new SwimRig.Limb("body_back/tail_fin", 'y', -0.45F, 1.0F, -0.9F, true),
            new SwimRig.Limb("pectoral_right", 'z', -0.22F, 2.0F, 0.0F, false),
            new SwimRig.Limb("pectoral_left", 'z', 0.22F, 2.0F, 0.0F, false)));

    public static final SwimRig HERRING = new SwimRig(0.6F, 4.3F, List.of(
            new SwimRig.Limb("body_back", 'y', -0.25F, 1.0F, 0.0F, true),
            new SwimRig.Limb("body_back/tail_fin", 'y', -0.5F, 1.0F, -0.9F, true),
            new SwimRig.Limb("pectoral_right", 'z', -0.2F, 2.0F, 0.0F, false),
            new SwimRig.Limb("pectoral_left", 'z', 0.2F, 2.0F, 0.0F, false)));

    public static final SwimRig STURGEON = new SwimRig(0.45F, 3.0F, List.of(
            new SwimRig.Limb("body_back", 'y', -0.15F, 1.0F, 0.0F, true),
            new SwimRig.Limb("body_back/tail_stalk", 'y', -0.25F, 1.0F, -0.8F, true),
            new SwimRig.Limb("body_back/tail_stalk/tail_fin", 'y', -0.35F, 1.0F, -1.6F, true),
            new SwimRig.Limb("pectoral_right", 'z', -0.2F, 2.0F, 0.0F, false),
            new SwimRig.Limb("pectoral_left", 'z', 0.2F, 2.0F, 0.0F, false)));

    public static final SwimRig MAHI = new SwimRig(0.55F, 3.5F, List.of(
            new SwimRig.Limb("body_front/body_mid", 'y', -0.06F, 1.0F, 0.0F, true),
            new SwimRig.Limb("body_front/body_mid/body_back", 'y', -0.1F, 1.0F, -0.6F, true),
            new SwimRig.Limb("body_front/body_mid/body_back/tail_stalk", 'y', -0.14F, 1.0F, -1.2F, true),
            new SwimRig.Limb("body_front/body_mid/body_back/tail_stalk/tail_fin", 'y', -0.3F, 1.0F, -1.8F, true),
            new SwimRig.Limb("body_front/pectoral_right", 'z', -0.2F, 2.0F, 0.0F, false),
            new SwimRig.Limb("body_front/pectoral_left", 'z', 0.2F, 2.0F, 0.0F, false)));

    public static final SwimRig TUNA = new SwimRig(0.8F, 1.5F, List.of(
            new SwimRig.Limb("body_front/body_mid", 'y', -0.02F, 1.0F, 0.0F, true),
            new SwimRig.Limb("body_front/body_mid/body_back", 'y', -0.05F, 1.0F, -0.4F, true),
            new SwimRig.Limb("body_front/body_mid/body_back/tail_stalk", 'y', -0.18F, 1.0F, -0.8F, true),
            new SwimRig.Limb("body_front/body_mid/body_back/tail_stalk/tail_fin", 'y', -0.3F, 1.0F, -1.4F, true),
            new SwimRig.Limb("body_front/pectoral_right", 'z', -0.2F, 2.0F, 0.0F, false),
            new SwimRig.Limb("body_front/pectoral_left", 'z', 0.2F, 2.0F, 0.0F, false)));

    public static final SwimRig BILLFISH = new SwimRig(0.42F, 3.0F, List.of(
            new SwimRig.Limb("body_front/body_mid", 'y', -0.05F, 1.0F, 0.0F, true),
            new SwimRig.Limb("body_front/body_mid/body_back", 'y', -0.1F, 1.0F, -0.7F, true),
            new SwimRig.Limb("body_front/body_mid/body_back/tail_stalk", 'y', -0.14F, 1.0F, -1.4F, true),
            new SwimRig.Limb("body_front/body_mid/body_back/tail_stalk/tail_fin", 'y', -0.3F, 1.0F, -2.1F, true),
            new SwimRig.Limb("body_front/pectoral_right", 'z', -0.2F, 2.0F, 0.0F, false),
            new SwimRig.Limb("body_front/pectoral_left", 'z', 0.2F, 2.0F, 0.0F, false)));

    public static final SwimRig TARPON = new SwimRig(0.5F, 3.0F, List.of(
            new SwimRig.Limb("body_front/body_mid", 'y', -0.05F, 1.0F, 0.0F, true),
            new SwimRig.Limb("body_front/body_mid/body_back", 'y', -0.09F, 1.0F, -0.6F, true),
            new SwimRig.Limb("body_front/body_mid/body_back/tail_stalk", 'y', -0.13F, 1.0F, -1.2F, true),
            new SwimRig.Limb("body_front/body_mid/body_back/tail_stalk/tail_fin", 'y', -0.28F, 1.0F, -1.8F, true),
            new SwimRig.Limb("body_front/pectoral_right", 'z', -0.2F, 2.0F, 0.0F, false),
            new SwimRig.Limb("body_front/pectoral_left", 'z', 0.2F, 2.0F, 0.0F, false)));

    public static final SwimRig GAR = new SwimRig(0.5F, 3.0F, List.of(
            new SwimRig.Limb("body_mid", 'y', -0.08F, 1.0F, 0.0F, true),
            new SwimRig.Limb("body_back", 'X', -0.8F, 1.0F, 0.0F, true),
            new SwimRig.Limb("body_back", 'y', -0.25F, 1.0F, -0.7F, true),
            new SwimRig.Limb("body_back/tail_fin", 'y', -0.45F, 1.0F, -1.5F, true),
            new SwimRig.Limb("pectoral_right", 'z', -0.2F, 2.0F, 0.0F, false),
            new SwimRig.Limb("pectoral_left", 'z', 0.2F, 2.0F, 0.0F, false)));

    public static final List<Species> ALL = List.of(
        new Species("perch", "perch_spawn_egg", 0.78F, 0.5265F, 0.312F, 0.2028F, 0.3159F, PERCOID, 12, true, 3.0F, Tier.SMALL, "", "cream"),
        new Species("yellow_perch", "yellow_perch_spawn_egg", 0.74F, 0.5272F, 0.296F, 0.1924F, 0.3163F, PERCOID, 12, true, 3.0F, Tier.SMALL, "", "cream"),
        new Species("walleye", "walleye_spawn_egg", 0.86F, 0.7095F, 0.2752F, 0.1789F, 0.4257F, PERCOID, 12, true, 5.0F, Tier.MEDIUM, "", "cream"),
        new Species("smallmouth_bass", "smallmouth_bass_spawn_egg", 1.0F, 0.7125F, 0.4F, 0.26F, 0.4275F, PERCOID, 12, true, 5.0F, Tier.MEDIUM, "", "amber"),
        new Species("largemouth_bass", "largemouth_bass_spawn_egg", 1.0F, 0.7125F, 0.4F, 0.26F, 0.4275F, PERCOID, 12, true, 5.0F, Tier.MEDIUM, "", "amber"),
        new Species("white_bass", "white_bass_spawn_egg", 1.06F, 0.7155F, 0.5088F, 0.3307F, 0.4293F, PERCOID, 12, true, 5.0F, Tier.MEDIUM, "", "green"),
        new Species("striped_bass", "striped_bass_spawn_egg", 1.33F, 1.197F, 0.532F, 0.3458F, 0.7182F, PERCOID, 12, true, 8.0F, Tier.LARGE, "", "green"),
        new Species("yelloweye_rockfish", "yelloweye_rockfish_spawn_egg", 1.68F, 1.197F, 0.8064F, 0.5242F, 0.7182F, PERCOID, 12, true, 8.0F, Tier.LARGE, "", "cream"),
        new Species("lingcod", "lingcod_spawn_egg", 1.28F, 1.2F, 0.4096F, 0.2662F, 0.72F, PERCOID, 12, true, 8.0F, Tier.LARGE, "", "cream"),
        new Species("rainbow_trout", "rainbow_trout_spawn_egg", 1.0F, 0.7125F, 0.32F, 0.208F, 0.4275F, SALMONID, 12, true, 5.0F, Tier.MEDIUM, "", "orange"),
        new Species("steelhead", "steelhead_spawn_egg", 1.68F, 1.197F, 0.5376F, 0.3494F, 0.7182F, SALMONID, 12, true, 8.0F, Tier.LARGE, "salmon", "orange"),
        new Species("cutthroat_trout", "cutthroat_trout_spawn_egg", 1.0F, 0.7125F, 0.32F, 0.208F, 0.4275F, SALMONID, 12, true, 5.0F, Tier.MEDIUM, "", "orange"),
        new Species("brown_trout", "brown_trout_spawn_egg", 1.0F, 0.7125F, 0.32F, 0.208F, 0.4275F, SALMONID, 12, true, 5.0F, Tier.MEDIUM, "", "orange"),
        new Species("brook_trout", "brook_trout_spawn_egg", 0.74F, 0.5272F, 0.2368F, 0.1539F, 0.3163F, SALMONID, 12, true, 3.0F, Tier.SMALL, "", "orange"),
        new Species("tiger_trout", "tiger_trout_spawn_egg", 1.0F, 0.7125F, 0.32F, 0.208F, 0.4275F, SALMONID, 12, true, 5.0F, Tier.MEDIUM, "", "orange"),
        new Species("lake_trout", "lake_trout_spawn_egg", 1.0F, 0.7125F, 0.32F, 0.208F, 0.4275F, SALMONID, 12, true, 5.0F, Tier.MEDIUM, "", "orange"),
        new Species("arctic_char", "arctic_char_spawn_egg", 1.0F, 0.7125F, 0.32F, 0.208F, 0.4275F, SALMONID, 12, true, 5.0F, Tier.MEDIUM, "", "orange"),
        new Species("atlantic_salmon", "atlantic_salmon_spawn_egg", 1.68F, 1.197F, 0.5376F, 0.3494F, 0.7182F, SALMONID, 12, true, 8.0F, Tier.LARGE, "salmon", "orange"),
        new Species("king_salmon", "king_salmon_spawn_egg", 1.68F, 1.197F, 0.5376F, 0.3494F, 0.7182F, SALMONID, 12, true, 8.0F, Tier.LARGE, "salmon", "orange"),
        new Species("coho_salmon", "coho_salmon_spawn_egg", 1.68F, 1.197F, 0.5376F, 0.3494F, 0.7182F, SALMONID, 12, true, 8.0F, Tier.LARGE, "salmon", "orange"),
        new Species("chum_salmon", "chum_salmon_spawn_egg", 1.68F, 1.197F, 0.5376F, 0.3494F, 0.7182F, SALMONID, 12, true, 8.0F, Tier.LARGE, "salmon", "orange"),
        new Species("pink_salmon", "pink_salmon_spawn_egg", 1.0F, 0.7125F, 0.32F, 0.208F, 0.4275F, SALMONID, 13, true, 5.0F, Tier.MEDIUM, "salmon", "orange"),
        new Species("masu_salmon", "masu_salmon_spawn_egg", 1.0F, 0.7125F, 0.32F, 0.208F, 0.4275F, SALMONID, 12, true, 5.0F, Tier.MEDIUM, "salmon", "orange"),
        new Species("arctic_grayling", "arctic_grayling_spawn_egg", 1.0F, 0.7125F, 0.32F, 0.208F, 0.4275F, SALMONID, 12, true, 5.0F, Tier.MEDIUM, "", "amber"),
        new Species("lake_whitefish", "lake_whitefish_spawn_egg", 1.0F, 0.7125F, 0.32F, 0.208F, 0.4275F, SALMONID, 12, true, 5.0F, Tier.MEDIUM, "", "amber"),
        new Species("mountain_whitefish", "mountain_whitefish_spawn_egg", 0.74F, 0.5272F, 0.2368F, 0.1539F, 0.3163F, SALMONID, 12, true, 3.0F, Tier.SMALL, "", "amber"),
        new Species("bluegill_sunfish", "bluegill_sunfish_spawn_egg", 1.0F, 0.525F, 0.48F, 0.312F, 0.315F, SUNFISH, 12, true, 3.0F, Tier.SMALL, "", "amber"),
        new Species("rock_bass", "rock_bass_spawn_egg", 0.75F, 0.3375F, 0.36F, 0.234F, 0.2025F, SUNFISH, 12, true, 2.0F, Tier.TINY, "", "amber"),
        new Species("crappie", "crappie_spawn_egg", 1.0F, 0.525F, 0.48F, 0.312F, 0.315F, SUNFISH, 12, true, 3.0F, Tier.SMALL, "", "amber"),
        new Species("northern_pike", "northern_pike_spawn_egg", 1.23F, 1.1992F, 0.3936F, 0.2558F, 0.7195F, PIKE, 11, false, 8.0F, Tier.LARGE, "", "amber"),
        new Species("muskie", "muskie_spawn_egg", 1.54F, 1.4F, 0.4928F, 0.3203F, 0.84F, PIKE, 11, false, 12.0F, Tier.VERY_LARGE, "", "amber"),
        new Species("channel_catfish", "channel_catfish_spawn_egg", 1.23F, 1.1992F, 0.3936F, 0.2558F, 0.7195F, CATFISH, 20, true, 8.0F, Tier.LARGE, "", "amber"),
        new Species("bullhead_catfish", "bullhead_catfish_spawn_egg", 0.93F, 0.5231F, 0.2976F, 0.1934F, 0.3139F, CATFISH, 20, true, 3.0F, Tier.SMALL, "", "amber"),
        new Species("burbot", "burbot_spawn_egg", 1.0F, 0.7125F, 0.24F, 0.156F, 0.4275F, CATFISH, 15, true, 5.0F, Tier.MEDIUM, "", "cream"),
        new Species("white_sucker", "white_sucker_spawn_egg", 1.0F, 0.7125F, 0.32F, 0.208F, 0.4275F, SUCKER, 12, true, 5.0F, Tier.MEDIUM, "", "amber"),
        new Species("shorthead_redhorse", "shorthead_redhorse_spawn_egg", 1.0F, 0.7125F, 0.32F, 0.208F, 0.4275F, SUCKER, 12, true, 5.0F, Tier.MEDIUM, "", "amber"),
        new Species("northern_pikeminnow", "northern_pikeminnow_spawn_egg", 1.0F, 0.7125F, 0.32F, 0.208F, 0.4275F, SUCKER, 11, true, 5.0F, Tier.MEDIUM, "", "clear"),
        new Species("creek_chub", "creek_chub_spawn_egg", 0.75F, 0.3375F, 0.24F, 0.156F, 0.2025F, SUCKER, 11, true, 2.0F, Tier.TINY, "", "clear"),
        new Species("longnose_dace", "longnose_dace_spawn_egg", 0.75F, 0.3375F, 0.2F, 0.13F, 0.2025F, SUCKER, 12, true, 2.0F, Tier.TINY, "", "clear"),
        new Species("common_carp", "common_carp_spawn_egg", 1.0F, 0.7228F, 0.48F, 0.312F, 0.4337F, SUCKER, 16, true, 5.0F, Tier.MEDIUM, "", "green"),
        new Species("pacific_herring", "pacific_herring_spawn_egg", 1.0F, 0.525F, 0.24F, 0.156F, 0.315F, HERRING, 11, true, 3.0F, Tier.SMALL, "", "clear"),
        new Species("american_shad", "american_shad_spawn_egg", 1.12F, 0.714F, 0.448F, 0.2912F, 0.4284F, HERRING, 11, true, 5.0F, Tier.MEDIUM, "", "clear"),
        new Species("threadfin_shad", "threadfin_shad_spawn_egg", 0.9F, 0.3375F, 0.216F, 0.1404F, 0.2025F, HERRING, 11, true, 2.0F, Tier.TINY, "", "clear"),
        new Species("goldeye", "goldeye_spawn_egg", 1.19F, 0.714F, 0.3808F, 0.2475F, 0.4284F, HERRING, 11, true, 5.0F, Tier.MEDIUM, "", "clear"),
        new Species("capelin", "capelin_spawn_egg", 0.75F, 0.3375F, 0.2F, 0.13F, 0.2025F, HERRING, 12, true, 2.0F, Tier.TINY, "", "clear"),
        new Species("white_sturgeon", "white_sturgeon_spawn_egg", 1.27F, 1.4F, 0.6096F, 0.3962F, 0.84F, STURGEON, 12, false, 20.0F, Tier.GIANT, "", ""),
        new Species("mahi_mahi", "mahi_mahi_spawn_egg", 1.18F, 1.4F, 0.7552F, 0.4909F, 0.84F, MAHI, 18, true, 12.0F, Tier.VERY_LARGE, "", "clear"),
        new Species("bluefin_tuna", "bluefin_tuna_spawn_egg", 1.3F, 1.4F, 1.248F, 0.8112F, 0.84F, TUNA, 17, true, 20.0F, Tier.GIANT, "", ""),
        new Species("yellowfin_tuna", "yellowfin_tuna_spawn_egg", 1.3F, 1.4F, 1.04F, 0.676F, 0.84F, TUNA, 17, true, 20.0F, Tier.GIANT, "", ""),
        new Species("sailfish", "sailfish_spawn_egg", 1.22F, 1.4F, 0.5856F, 0.3806F, 0.84F, BILLFISH, 16, false, 20.0F, Tier.GIANT, "", ""),
        new Species("tarpon", "tarpon_spawn_egg", 1.27F, 1.4F, 1.016F, 0.6604F, 0.84F, TARPON, 14, true, 20.0F, Tier.GIANT, "", ""),
        new Species("barracuda", "barracuda_spawn_egg", 1.33F, 1.4F, 0.4256F, 0.2766F, 0.84F, PIKE, 12, false, 12.0F, Tier.VERY_LARGE, "", "clear"),
        new Species("alligator_gar", "alligator_gar_spawn_egg", 1.33F, 1.4F, 0.6384F, 0.415F, 0.84F, GAR, 12, false, 20.0F, Tier.GIANT, "", "")
    );

    public static final Map<String, Species> BY_ID = ALL.stream().collect(Collectors.toUnmodifiableMap(Species::id, Function.identity()));
}
