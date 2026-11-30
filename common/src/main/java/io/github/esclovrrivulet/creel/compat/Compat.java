package io.github.esclovrrivulet.creel.compat;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Bucketable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.fish.Salmon;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;

public final class Compat {
    private Compat() {}

    public static final EntityType<Salmon> SALMON = EntityTypes.SALMON;
    public static final EntityType<FallingBlockEntity> FALLING_BLOCK = EntityTypes.FALLING_BLOCK;

    public static final PushReaction POPPED = PushReaction.POPPED;

    public static Climate.Sampler climateSampler(RandomState state) {
        return state.createClimateSampler(SamplerContext.EMPTY_UNCACHED);
    }

    public static double temperature(Climate.Sampler sampler, BlockPos pos) {
        return sampler.temperature().sampleValue(pos.getX(), pos.getY(), pos.getZ());
    }

    public static void swing(Player player, InteractionHand hand) {
        player.swing(hand, SwingAnimation.DEFAULT, true);
    }

    public static BundleContents.Mutable mutable(BundleContents contents) {
        return contents.asMutable();
    }

    public static <T extends LivingEntity & Bucketable> boolean bucketMobPickup(Player player, InteractionHand hand, T mob) {
        return Bucketable.bucketMobPickup(player, hand, mob).isPresent();
    }

    public static float swingProgress(LivingEntity entity, float partialTick) {
        return entity.getSwingAnimation(partialTick);
    }

    public static <T extends Entity> T create(EntityType<T> type, Level level, EntitySpawnReason reason) {
        return type.create(level, reason);
    }

    public static boolean isType(Entity entity, EntityType<?> type) {
        return entity.is(type);
    }

    public static VoxelShape column(double width, double y0, double y1) {
        return Block.column(width, y0, y1);
    }

    public static boolean supportsFrogspawn(BlockGetter level, BlockPos below) {
        return level.getFluidState(below).is(FluidTags.SUPPORTS_FROGSPAWN) || level.getBlockState(below).is(BlockTags.SUPPORTS_FROGSPAWN);
    }

    public static SpawnEggItem spawnEgg(EntityType<? extends Mob> type, Item.Properties properties) {
        return new SpawnEggItem(properties.spawnEgg(type));
    }

    public static Item.Properties quickFood(Item.Properties properties, FoodProperties food) {
        return properties.food(food, Consumables.DRIED_KELP);
    }

    public static Item.Properties blockItem(Item.Properties properties, Block block) {
        return properties.useBlockDescriptionPrefix().requiredFeatures(block.requiredFeatures());
    }

    public static boolean canInteractWithLevel(Player player) {
        return player.canInteractWithLevel();
    }

    public static void hurtAndBreak(ItemStack stack, int damage, LivingEntity owner, InteractionHand hand) {
        stack.hurtAndBreak(damage, owner, hand);
    }

    public static void spawnProjectile(Projectile projectile, ServerLevel level, ItemStack stack) {
        Projectile.spawnProjectile(projectile, level, stack);
    }

    public static void useVibration(ItemStack stack, Entity user, Holder.Reference<GameEvent> event) {
        stack.causeUseVibration(user, event);
    }

    public static boolean isBundle(ItemStack stack) {
        return stack.is(ItemTags.BUNDLES);
    }

    public static boolean isShulkerBox(ItemStack stack) {
        return stack.is(ItemTags.SHULKER_BOXES);
    }

    public static void killDrops(ServerLevel level, Player player, LivingEntity entity, Consumer<ItemStack> out) {
        Optional<ResourceKey<LootTable>> table = entity.getLootTable();
        if (table.isPresent()) {
            entity.setLastHurtByPlayer(player, LivingEntity.PLAYER_HURT_EXPERIENCE_TIME);
            DamageSource kill = player.damageSources().playerAttack(player);
            entity.dropFromLootTable(level, kill, true, table.get(), out);
        }
    }

    public static boolean isFisherman(Villager villager) {
        return villager.getVillagerData().profession().is(VillagerProfession.FISHERMAN);
    }

    public static Predicate<CommandSourceStack> gameMasters() {
        return Commands.hasPermission(Commands.LEVEL_GAMEMASTERS);
    }

    public static int maxY(LevelHeightAccessor level) {
        return level.getMaxY();
    }

    public static int minY(LevelHeightAccessor level) {
        return level.getMinY();
    }

    public static CustomModelData modelData(String key, int number) {
        return new CustomModelData(List.of(), List.of(), List.of(key), List.of());
    }

    public static Field hookStateField() throws ReflectiveOperationException {
        return FishingHook.class.getDeclaredField("currentState");
    }

    @SuppressWarnings("unchecked")
    public static Climate.ParameterList<Holder<Biome>> biomeParameters(MultiNoiseBiomeSource source) throws ReflectiveOperationException {
        Method m = MultiNoiseBiomeSource.class.getDeclaredMethod("parameters");
        m.setAccessible(true);
        return (Climate.ParameterList<Holder<Biome>>) m.invoke(source);
    }
}
