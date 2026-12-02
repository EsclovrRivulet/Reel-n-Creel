package io.github.esclovrrivulet.creel;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import io.github.esclovrrivulet.creel.habitat.CreelCommands;
import io.github.esclovrrivulet.creel.habitat.Habitat;
import io.github.esclovrrivulet.creel.habitat.HabitatData;
import io.github.esclovrrivulet.creel.habitat.Budgets;
import io.github.esclovrrivulet.creel.habitat.ClimateTable;
import io.github.esclovrrivulet.creel.habitat.FishSpawner;
import io.github.esclovrrivulet.creel.habitat.VanillaCaps;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.item.Item;
import net.minecraft.world.food.FoodProperties;
import io.github.esclovrrivulet.creel.entity.FishEntity;
import io.github.esclovrrivulet.creel.fish.FishTable;
import io.github.esclovrrivulet.creel.fish.Species;
import io.github.esclovrrivulet.creel.fish.Size;
import io.github.esclovrrivulet.creel.fish.Sizes;
import io.github.esclovrrivulet.creel.item.FishBucketItem;
import io.github.esclovrrivulet.creel.item.FishSpawnItem;
import io.github.esclovrrivulet.creel.fishing.CastingRodItem;
import io.github.esclovrrivulet.creel.fishing.FishermanTrades;
import io.github.esclovrrivulet.creel.fishing.FishingData;
import io.github.esclovrrivulet.creel.fishing.RodTable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import io.github.esclovrrivulet.creel.block.FishSpawnBlock;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import io.github.esclovrrivulet.creel.compat.Compat;

public final class CreelMod {
    private CreelMod() {}

    public static final String MOD_ID = "creel";
    public static final Map<String, EntityType<FishEntity>> FISH = new LinkedHashMap<>();
    public static Item FISH_MORSEL, COOKED_FISH_MORSEL, RAW_FISH, FISH_STEAK;
    public static Item FISH_BUCKET;
    public static final Map<String, Item> RODS = new LinkedHashMap<>();
    public static FishSpawnBlock FISH_SPAWN;
    public static Item FISH_SPAWN_ITEM;
    public static final List<Item> EGGS = new ArrayList<>();
    public static final ResourceKey<CreativeModeTab> CREATIVE_TAB = ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath(MOD_ID, MOD_ID));

    @FunctionalInterface
    public interface Registrar<T> {
        void register(Identifier id, T value);
    }

    public record SpawnPlacement(EntityType<FishEntity> type, SpawnPlacementType placementType, Heightmap.Types heightmap,
                                 SpawnPlacements.SpawnPredicate<FishEntity> predicate) {}

    private static Registrar<Item> items;

    public static void registerBlocks(Registrar<Block> registrar) {
        Identifier id = Identifier.fromNamespaceAndPath(MOD_ID, "fish_spawn");
        FISH_SPAWN = new FishSpawnBlock(BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id))
            .mapColor(MapColor.WATER).instabreak().noOcclusion().noCollision().sound(SoundType.FROGSPAWN).pushReaction(Compat.POPPED));
        registrar.register(id, FISH_SPAWN);
    }

    public static void registerEntityTypes(Registrar<EntityType<?>> registrar) {
        for (Species s : FishTable.ALL) {
            Identifier id = Identifier.fromNamespaceAndPath(MOD_ID, s.id());
            EntityType<FishEntity> type = EntityType.Builder.of(FishEntity::new, MobCategory.MISC)
                .sized(s.width(), s.height()).eyeHeight(s.eyeHeight())
                .clientTrackingRange(4).build(ResourceKey.create(Registries.ENTITY_TYPE, id));
            registrar.register(id, type);
            FISH.put(s.id(), type);
        }
    }

    public static List<SpawnPlacement> spawnPlacements() {
        List<SpawnPlacement> out = new ArrayList<>();
        for (EntityType<FishEntity> type : FISH.values()) {
            out.add(new SpawnPlacement(type, SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Habitat::canSpawn));
        }
        return out;
    }

    public static Map<EntityType<FishEntity>, AttributeSupplier.Builder> attributes() {
        Map<EntityType<FishEntity>, AttributeSupplier.Builder> out = new LinkedHashMap<>();
        for (Species s : FishTable.ALL) {
            out.put(FISH.get(s.id()), AbstractFish.createAttributes().add(Attributes.MAX_HEALTH, s.health()));
        }
        return out;
    }

    public static void registerItems(Registrar<Item> registrar) {
        items = registrar;
        for (Species s : FishTable.ALL) {
            Identifier egg = Identifier.fromNamespaceAndPath(MOD_ID, s.egg());
            Item item = Compat.spawnEgg(FISH.get(s.id()), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, egg)));
            registrar.register(egg, item);
            EGGS.add(item);
        }

        Identifier bucket = Identifier.fromNamespaceAndPath(MOD_ID, "fish_bucket");
        FISH_BUCKET = new FishBucketItem(new Item.Properties().stacksTo(1)
            .component(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY).setId(ResourceKey.create(Registries.ITEM, bucket)));
        registrar.register(bucket, FISH_BUCKET);

        for (RodTable.Rod r : RodTable.ALL) {
            Identifier id = Identifier.fromNamespaceAndPath(MOD_ID, r.id());
            Item rod = new CastingRodItem(r, new Item.Properties()
                .durability(r.durability()).enchantable(1)
                .component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.creel." + r.id() + ".catches")
                    .withStyle(s -> s.withColor(ChatFormatting.GRAY).withItalic(false)))))
                .setId(ResourceKey.create(Registries.ITEM, id)));
            registrar.register(id, rod);
            RODS.put(r.id(), rod);
        }

        FISH_MORSEL = food("fish_morsel", new Item.Properties().food(food(1, 0.1F)));
        COOKED_FISH_MORSEL = food("cooked_fish_morsel", Compat.quickFood(new Item.Properties(), food(2, 0.6F)));
        RAW_FISH = food("raw_fish", new Item.Properties().food(food(2, 0.1F)));
        FISH_STEAK = food("fish_steak", new Item.Properties().food(food(5, 0.6F)));

        Identifier spawn = Identifier.fromNamespaceAndPath(MOD_ID, "fish_spawn");
        FishSpawnItem spawnItem = new FishSpawnItem(FISH_SPAWN, Compat.blockItem(new Item.Properties(), FISH_SPAWN)
            .setId(ResourceKey.create(Registries.ITEM, spawn)));
        registrar.register(spawn, spawnItem);
        if (Item.BY_BLOCK.get(FISH_SPAWN) != spawnItem) {
            spawnItem.registerBlocks(Item.BY_BLOCK, spawnItem);
        }
        FISH_SPAWN_ITEM = spawnItem;
        items = null;
    }

    public static void registerCreativeTab(CreativeModeTab.Builder builder, Registrar<CreativeModeTab> registrar) {
        registrar.register(CREATIVE_TAB.identifier(), builder
            .title(Component.translatable("itemGroup.creel"))
            .icon(() -> FishBucketItem.of(FishTable.BY_ID.get("perch"), Size.ORDINARY, 1.0F))
            .build());
    }

    public static List<ItemStack> creativeTabContents() {
        List<ItemStack> out = new ArrayList<>();
        for (Item rod : RODS.values()) {
            out.add(new ItemStack(rod));
        }
        out.add(new ItemStack(FISH_MORSEL));
        out.add(new ItemStack(COOKED_FISH_MORSEL));
        out.add(new ItemStack(RAW_FISH));
        out.add(new ItemStack(FISH_STEAK));
        for (Species s : FishTable.ALL) {
            out.add(FishBucketItem.of(s, Size.ORDINARY, 1.0F));
        }
        for (Species s : FishTable.ALL) {
            if (s.breeds()) {
                out.add(FishSpawnItem.of(s.id()));
            }
        }
        for (Item egg : EGGS) {
            out.add(new ItemStack(egg));
        }
        return out;
    }

    public static Map<Identifier, PreparableReloadListener> dataReloadListeners() {
        Map<Identifier, PreparableReloadListener> out = new LinkedHashMap<>();
        out.put(Sizes.RELOAD_ID, Sizes.RELOADER);
        out.put(FishingData.RELOAD_ID, FishingData.RELOADER);
        out.put(io.github.esclovrrivulet.creel.entity.school.SchoolData.RELOAD_ID, io.github.esclovrrivulet.creel.entity.school.SchoolData.RELOADER);
        out.put(HabitatData.RELOAD_ID, HabitatData.RELOADER);
        out.put(Budgets.RELOAD_ID, Budgets.RELOADER);
        out.put(VanillaCaps.RELOAD_ID, VanillaCaps.RELOADER);
        return out;
    }

    public static void onServerStarting(MinecraftServer server) {
        DispenseItemBehavior fishBucket = DispenserBlock.DISPENSER_REGISTRY.get(Items.COD_BUCKET);
        if (fishBucket != null) {
            DispenserBlock.registerBehavior(FISH_BUCKET, fishBucket);
        }
    }

    public static void onEndServerTick(MinecraftServer server) {
        FishSpawner.tick(server);
    }

    public static void onEntityLoad(Entity entity, ServerLevel level) {
        VanillaCaps.onEntityLoad(entity, level);
    }

    public static void onEntityUnload(Entity entity, ServerLevel level) {
        VanillaCaps.onEntityUnload(entity, level);
    }

    public static void onDataPackReloaded(MinecraftServer server) {
        VanillaCaps.recount(server);
    }

    public static void onServerStopped(MinecraftServer server) {
        VanillaCaps.clearCounts();
        Habitat.clearCaches();
        ClimateTable.clear();
    }

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        CreelCommands.register(dispatcher);
    }

    public static void onUseEntity(Player player, Level level, Entity entity) {
        FishermanTrades.onUseEntity(player, level, entity);
    }

    private static FoodProperties food(int nutrition, float saturationModifier) {
        return new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturationModifier).build();
    }

    private static Item food(String name, Item.Properties properties) {
        Identifier id = Identifier.fromNamespaceAndPath(MOD_ID, name);
        Item item = new Item(properties.setId(ResourceKey.create(Registries.ITEM, id)));
        items.register(id, item);
        return item;
    }
}
