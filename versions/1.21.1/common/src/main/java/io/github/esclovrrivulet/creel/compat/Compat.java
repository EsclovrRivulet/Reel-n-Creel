package io.github.esclovrrivulet.creel.compat;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Bucketable;
import net.minecraft.world.entity.animal.Salmon;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.shapes.VoxelShape;
import io.github.esclovrrivulet.creel.mixin.MultiNoiseBiomeSourceAccessor;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.function.Consumer;
import java.util.function.Predicate;

public final class Compat {
    private Compat() {}

    public static final EntityType<Salmon> SALMON = EntityType.SALMON;
    public static final EntityType<FallingBlockEntity> FALLING_BLOCK = EntityType.FALLING_BLOCK;

    public static final PushReaction POPPED = PushReaction.DESTROY;

    public static Climate.Sampler climateSampler(RandomState state) {
        return state.sampler();
    }

    public static double temperature(Climate.Sampler sampler, BlockPos pos) {
        return sampler.temperature().compute(new DensityFunction.SinglePointContext(pos.getX(), pos.getY(), pos.getZ()));
    }

    public static void swing(Player player, InteractionHand hand) {
        player.swing(hand, true);
    }

    public static BundleContents.Mutable mutable(BundleContents contents) {
        return new BundleContents.Mutable(contents);
    }

    public static <T extends LivingEntity & Bucketable> boolean bucketMobPickup(Player player, InteractionHand hand, T mob) {
        return Bucketable.bucketMobPickup(player, hand, mob).isPresent();
    }

    public static float swingProgress(LivingEntity entity, float partialTick) {
        return entity.getAttackAnim(partialTick);
    }

    public static <T extends Entity> T create(EntityType<T> type, Level level, MobSpawnType reason) {
        return type.create(level);
    }

    public static boolean isType(Entity entity, EntityType<?> type) {
        return entity.getType() == type;
    }

    public static VoxelShape column(double width, double y0, double y1) {
        return Block.box(8.0 - width / 2.0, y0, 8.0 - width / 2.0, 8.0 + width / 2.0, y1, 8.0 + width / 2.0);
    }

    public static boolean supportsFrogspawn(BlockGetter level, BlockPos below) {
        return level.getFluidState(below).getType() == Fluids.WATER;
    }

    public static SpawnEggItem spawnEgg(EntityType<? extends Mob> type, Item.Properties properties) {
        return new SpawnEggItem(type, 0xFFFFFF, 0xFFFFFF, properties);
    }

    public static Item.Properties quickFood(Item.Properties properties, FoodProperties food) {
        return properties.food(new FoodProperties(food.nutrition(), food.saturation(), food.canAlwaysEat(), 0.8F, food.usingConvertsTo(),
            food.effects()));
    }

    public static Item.Properties blockItem(Item.Properties properties, Block block) {
        return properties;
    }

    public static boolean canInteractWithLevel(Player player) {
        return player.isAlive() && !player.isRemoved() && !player.isSpectator();
    }

    public static void hurtAndBreak(ItemStack stack, int damage, LivingEntity owner, InteractionHand hand) {
        stack.hurtAndBreak(damage, owner, LivingEntity.getSlotForHand(hand));
    }

    public static void spawnProjectile(Projectile projectile, ServerLevel level, ItemStack stack) {
        level.addFreshEntity(projectile);
    }

    public static void useVibration(ItemStack stack, Entity user, Holder.Reference<GameEvent> event) {
        user.gameEvent(event);
    }

    public static boolean isBundle(ItemStack stack) {
        return stack.is(Items.BUNDLE);
    }

    public static boolean isShulkerBox(ItemStack stack) {
        return Block.byItem(stack.getItem()) instanceof ShulkerBoxBlock;
    }

    public static void killDrops(ServerLevel level, Player player, LivingEntity entity, Consumer<ItemStack> out) {
        ResourceKey<LootTable> key = entity.getLootTable();
        if (key == null) {
            return;
        }
        entity.setLastHurtByPlayer(player);
        DamageSource kill = player.damageSources().playerAttack(player);
        LootTable table = level.getServer().reloadableRegistries().getLootTable(key);
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, entity)
            .withParameter(LootContextParams.ORIGIN, entity.position()).withParameter(LootContextParams.DAMAGE_SOURCE, kill)
            .withOptionalParameter(LootContextParams.ATTACKING_ENTITY, kill.getEntity())
            .withOptionalParameter(LootContextParams.DIRECT_ATTACKING_ENTITY, kill.getDirectEntity())
            .withParameter(LootContextParams.LAST_DAMAGE_PLAYER, player).withLuck(player.getLuck())
            .create(LootContextParamSets.ENTITY);
        table.getRandomItems(params, entity.getLootTableSeed(), out);
    }

    public static boolean isFisherman(Villager villager) {
        return villager.getVillagerData().getProfession() == VillagerProfession.FISHERMAN;
    }

    public static Predicate<CommandSourceStack> gameMasters() {
        return source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS);
    }

    public static int maxY(LevelHeightAccessor level) {
        return level.getMaxBuildHeight() - 1;
    }

    public static int minY(LevelHeightAccessor level) {
        return level.getMinBuildHeight();
    }

    public static CustomModelData modelData(String key, int number) {
        return new CustomModelData(number);
    }

    public static Field hookStateField() throws ReflectiveOperationException {
        for (Field f : FishingHook.class.getDeclaredFields()) {
            if (!Modifier.isStatic(f.getModifiers()) && f.getType().isEnum() && f.getType().getEnclosingClass() == FishingHook.class) {
                for (Object o : f.getType().getEnumConstants()) {
                    if (((Enum<?>) o).name().equals("BOBBING")) {
                        return f;
                    }
                }
            }
        }
        throw new NoSuchFieldException("FishingHook's state");
    }

    public static Climate.ParameterList<Holder<Biome>> biomeParameters(MultiNoiseBiomeSource source) throws ReflectiveOperationException {
        return ((MultiNoiseBiomeSourceAccessor) source).creel$parameters();
    }
}
