package io.github.esclovrrivulet.creel.habitat;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import io.github.esclovrrivulet.creel.compat.Compat;

public final class Water {
    private static final int MAX_SCAN = 96;
    public static final int DEEP = 6;
    public static final int NARROW = 12;
    public static final int OPEN_CELLS = 15;

    private Water() {}

    public record Column(int surface, int floor) {
        public int depth() {
            return this.surface - this.floor + 1;
        }
    }

    public static boolean isWater(BlockGetter level, BlockPos pos) {
        return level.getFluidState(pos).is(FluidTags.WATER);
    }

    public static Column column(BlockGetter level, BlockPos spot) {
        if (!isWater(level, spot)) {
            return null;
        }
        BlockPos.MutableBlockPos m = spot.mutable();
        int top = spot.getY();
        int maxY = Compat.maxY(level);
        for (int i = 0; i < MAX_SCAN && top < maxY && isWater(level, m.setY(top + 1)); i++) {
            top++;
        }
        int bottom = spot.getY();
        int minY = Compat.minY(level);
        for (int i = 0; i < MAX_SCAN && bottom > minY && isWater(level, m.setY(bottom - 1)); i++) {
            bottom--;
        }
        return new Column(top, bottom);
    }

    public static int surface(BlockGetter level, BlockPos spot) {
        if (!isWater(level, spot)) {
            return NO_SURFACE;
        }
        BlockPos.MutableBlockPos m = spot.mutable();
        int top = spot.getY();
        int maxY = Compat.maxY(level);
        for (int i = 0; i < MAX_SCAN && top < maxY && isWater(level, m.setY(top + 1)); i++) {
            top++;
        }
        return top;
    }

    public static final int NO_SURFACE = Integer.MIN_VALUE;

    public static Grade grade(BlockGetter level, BlockPos spot, Column col) {
        if (col == null) {
            return Grade.NONE;
        }
        if (surfaceCells(level, spot.getX(), col.surface(), spot.getZ()) >= OPEN_CELLS) {
            return col.depth() >= DEEP ? Grade.DEEP : Grade.OPEN;
        }
        return waterAround(level, spot) >= NARROW ? Grade.NARROW : Grade.NONE;
    }

    public static int surfaceCells(BlockGetter level, int x, int surface, int z) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int n = 0, left = 25;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                left--;
                boolean counts;
                if (isWater(level, m.set(x + dx, surface, z + dz))) {
                    counts = openAbove(level, m.set(x + dx, surface + 1, z + dz));
                } else {
                    counts = openAbove(level, m) && isWater(level, m.set(x + dx, surface - 1, z + dz));
                }
                if (counts && ++n >= OPEN_CELLS) {
                    return n;
                }
                if (n + left < OPEN_CELLS) {
                    return n;
                }
            }
        }
        return n;
    }

    private static boolean openAbove(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isAir() || state.is(Blocks.LILY_PAD) || state.is(BlockTags.ICE);
    }

    private static int waterAround(BlockGetter level, BlockPos spot) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int n = 0;
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (isWater(level, m.set(spot.getX() + dx, spot.getY() + dy, spot.getZ() + dz)) && ++n >= NARROW) {
                        return n;
                    }
                }
            }
        }
        return n;
    }
}
