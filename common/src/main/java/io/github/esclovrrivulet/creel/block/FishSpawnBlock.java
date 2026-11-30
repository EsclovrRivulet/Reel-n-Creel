package io.github.esclovrrivulet.creel.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import io.github.esclovrrivulet.creel.item.FishSpawnItem;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import io.github.esclovrrivulet.creel.CreelMod;
import io.github.esclovrrivulet.creel.entity.FishEntity;
import io.github.esclovrrivulet.creel.fish.FishTable;
import io.github.esclovrrivulet.creel.fish.Size;
import io.github.esclovrrivulet.creel.fish.Sizes;
import io.github.esclovrrivulet.creel.fish.Species;

import java.util.ArrayList;
import java.util.List;
import io.github.esclovrrivulet.creel.compat.Compat;

public class FishSpawnBlock extends Block {
    public static final SpeciesProperty SPECIES = new SpeciesProperty("species");
    public static final BooleanProperty NORTH = PipeBlock.NORTH, EAST = PipeBlock.EAST, SOUTH = PipeBlock.SOUTH, WEST = PipeBlock.WEST;
    private static final VoxelShape SHAPE = Compat.column(16.0, 0.0, 1.5);
    public static final int MIN_HATCH_DELAY = 3600, MAX_HATCH_DELAY = 12000;
    public static final int MIN_HATCH = 1, MAX_HATCH = 3;
    public static final int SEARCH_RADIUS = 3, SEARCH_RISE = 16;

    public FishSpawnBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(SPECIES, SPECIES.getPossibleValues().getFirst())
            .setValue(NORTH, false).setValue(EAST, false).setValue(SOUTH, false).setValue(WEST, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SPECIES, NORTH, EAST, SOUTH, WEST);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return mayPlaceOn(level, pos.below());
    }

    private static boolean mayPlaceOn(BlockGetter level, BlockPos below) {
        FluidState here = level.getFluidState(below.above());
        return Compat.supportsFrogspawn(level, below) && here.is(Fluids.EMPTY);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean movedByPiston) {
        if (!old.is(this)) {
            level.scheduleTick(pos, this, level.getRandom().nextInt(MIN_HATCH_DELAY, MAX_HATCH_DELAY));
        }
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction dir,
                                     BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        if (!this.canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        BooleanProperty side = side(dir);
        if (side != null) {
            state = state.setValue(side, neighbor.is(this));
        }
        return super.updateShape(state, level, ticks, pos, dir, neighborPos, neighbor, random);
    }

    public static BooleanProperty side(Direction dir) {
        return switch (dir) {
            case NORTH -> NORTH;
            case EAST -> EAST;
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            default -> null;
        };
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!this.canSurvive(state, level, pos)) {
            level.destroyBlock(pos, false);
        } else {
            this.hatch(level, pos, state, random);
        }
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean first) {
        if (Compat.isType(entity, Compat.FALLING_BLOCK)) {
            level.destroyBlock(pos, false);
        }
    }

    public List<FishEntity> hatch(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
        level.destroyBlock(pos, false);
        level.playSound(null, pos, SoundEvents.FROGSPAWN_HATCH, SoundSource.BLOCKS, 1.0F, 1.0F);
        Species s = FishTable.BY_ID.get(state.getValue(SPECIES));
        EntityType<FishEntity> type = s == null ? null : CreelMod.FISH.get(s.id());
        List<FishEntity> out = new ArrayList<>(MAX_HATCH);
        if (type == null) {
            return out;
        }
        float factor = Sizes.hatchling();
        int n = random.nextInt(MIN_HATCH, MAX_HATCH + 1);
        for (int i = 0; i < n; i++) {
            FishEntity fish = Compat.create(type, level, EntitySpawnReason.BREEDING);
            if (fish == null) {
                continue;
            }
            fish.setSize(Size.SMALL, factor, true);
            fish.setFromBucket(true);
            double y = pos.getY() - 1 + Math.max(0.05, 0.85 - fish.getBbHeight());
            fish.snapTo(pos.getX() + offset(random), y, pos.getZ() + offset(random), random.nextInt(1, 361), 0.0F);
            level.addFreshEntity(fish);
            out.add(fish);
        }
        return out;
    }

    private static double offset(RandomSource random) {
        return Mth.clamp(random.nextDouble(), 0.2, 0.8);
    }

    public BlockPos find(ServerLevel level, Vec3 mid) {
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        int x0 = Mth.floor(mid.x), y0 = Mth.floor(mid.y), z0 = Mth.floor(mid.z);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -SEARCH_RADIUS; dx <= SEARCH_RADIUS; dx++) {
            for (int dz = -SEARCH_RADIUS; dz <= SEARCH_RADIUS; dz++) {
                for (int y = y0; y <= y0 + SEARCH_RISE; y++) {
                    p.set(x0 + dx, y, z0 + dz);
                    if (!level.isInWorldBounds(p) || !level.isLoaded(p)) {
                        break;
                    }
                    BlockState here = level.getBlockState(p);
                    if (here.getFluidState().is(FluidTags.WATER)) {
                        continue;
                    }
                    if (this.placeable(level, p)) {
                        double d = Vec3.atBottomCenterOf(p).distanceToSqr(mid);
                        if (d < bestD) {
                            bestD = d;
                            best = p.immutable();
                        }
                    }
                    break;
                }
            }
        }
        return best;
    }

    public boolean placeable(LevelReader level, BlockPos at) {
        return level.getBlockState(at).isAir() && level.getFluidState(at.below()).isSourceOfType(Fluids.WATER)
            && this.defaultBlockState().canSurvive(level, at);
    }

    public boolean place(ServerLevel level, BlockPos at, Species species, Entity layer) {
        if (!this.placeable(level, at)) {
            return false;
        }
        BlockState state = Block.updateFromNeighbourShapes(this.defaultBlockState().setValue(SPECIES, species.id()), level, at);
        level.setBlock(at, state, Block.UPDATE_ALL);
        level.gameEvent(GameEvent.BLOCK_PLACE, at, GameEvent.Context.of(layer, state));
        level.playSound(null, at, SoundEvents.FROG_LAY_SPAWN, SoundSource.BLOCKS, 1.0F, 1.0F);
        return true;
    }

    public BlockPos lay(ServerLevel level, Vec3 mid, Species species, Entity layer) {
        BlockPos at = this.find(level, mid);
        return at != null && this.place(level, at, species, layer) ? at : null;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return Block.updateFromNeighbourShapes(this.defaultBlockState(), context.getLevel(), context.getClickedPos());
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return FishSpawnItem.of(state.getValue(SPECIES));
    }
}
