package io.github.esclovrrivulet.creel.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class FishBreeding {
    private FishBreeding() {}

    public static final int LOVE_TICKS = 600;
    public static final int COOLDOWN_TICKS = 6000;
    public static final double PAIR_RANGE = 8.0;
    public static final byte HEARTS = 18;

    public static boolean canFeed(ServerLevel level, FishEntity fish) {
        long now = level.getGameTime();
        return fish.isAlive() && fish.species().breeds() && !fish.onCooldown(now) && !fish.inLove(now) && fish.pairing() == null
            && !onLine(level, fish);
    }

    public static InteractionResult feed(FishEntity fish, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(Items.SEAGRASS) || !(fish.level() instanceof ServerLevel level) || !canFeed(level, fish)) {
            return InteractionResult.PASS;
        }
        stack.consume(1, player);
        level.broadcastEntityEvent(fish, HEARTS);
        fish.setLoveUntil(level.getGameTime() + LOVE_TICKS);
        return InteractionResult.SUCCESS_SERVER;
    }

    public static boolean onLine(ServerLevel level, FishEntity fish) {
        for (FishingHook hook : level.getEntitiesOfClass(FishingHook.class, fish.getBoundingBox().inflate(4.0))) {
            if (hook.getHookedIn() == fish) {
                return true;
            }
        }
        return false;
    }
}
