package io.github.esclovrrivulet.creel.fishing;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import io.github.esclovrrivulet.creel.compat.Compat;

public class CastingRodItem extends Item {
    private final RodTable.Rod rod;

    private enum Hold { CHARGE, WIND, SPENT }

    private static final Map<UUID, Hold> HOLDS = new ConcurrentHashMap<>();

    public CastingRodItem(RodTable.Rod rod, Properties properties) {
        super(properties);
        this.rod = rod;
    }

    public RodTable.Rod rod() {
        return this.rod;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide()) {
            HOLDS.put(player.getUUID(), player.fishing == null ? Hold.CHARGE : Hold.WIND);
            if (player.fishing == null) {
                creak(level, player, 0.8F);
            }
        }
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.NONE;
    }

    private static void creak(Level level, Player player, float pitch) {
        Holder<SoundEvent> s = SoundEvents.CROSSBOW_LOADING_START;
        level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), s, SoundSource.PLAYERS, 0.45F, pitch);
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (level.isClientSide() || !(entity instanceof Player player)) {
            return;
        }
        Hold hold = HOLDS.get(player.getUUID());
        if (hold == Hold.CHARGE) {
            int held = this.getUseDuration(stack, entity) - remaining;
            int full = FishingData.handling().chargeTicks();
            if (held == Math.max(1, full / 2)) {
                creak(level, player, 1.1F);
            } else if (held == full) {
                level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.TRIPWIRE_CLICK_ON, SoundSource.PLAYERS, 0.65F, 1.6F);
            }
            return;
        }
        if (hold == Hold.SPENT) {
            return;
        }
        if (!(player.fishing instanceof CastingHook hook)) {
            if (hold == Hold.WIND) {
                HOLDS.put(player.getUUID(), Hold.SPENT);
            } else {
                HOLDS.remove(player.getUUID());
                player.stopUsingItem();
            }
            return;
        }
        boolean still = hook.fish() != null ? hook.reel(player) : hook.wind(player);
        if (!still) {
            HOLDS.put(player.getUUID(), Hold.SPENT);
        }
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remaining) {
        if (level.isClientSide() || !(entity instanceof Player player)) {
            return false;
        }
        Hold hold = HOLDS.remove(player.getUUID());
        if (hold != Hold.CHARGE || player.fishing != null || !(level instanceof ServerLevel server)) {
            return false;
        }
        int held = this.getUseDuration(stack, entity) - remaining;
        this.cast(server, player, stack, held);
        return true;
    }

    public void cast(ServerLevel level, Player player, ItemStack stack, int heldTicks) {
        FishingData.Handling h = FishingData.handling();
        double power = h.power(heldTicks);
        float pitch = (0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F)) * (0.85F + 0.3F * (float) h.charge(heldTicks));
        level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.NEUTRAL, 0.5F, pitch);
        int lure = (int) (EnchantmentHelper.getFishingTimeReduction(level, stack, player) * 20.0F);
        int luck = EnchantmentHelper.getFishingLuckBonus(level, stack, player);
        Compat.spawnProjectile(new CastingHook(player, level, luck, lure, this.rod.id(), power), level, stack);
        InteractionHand hand = player.getMainHandItem() == stack ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        Compat.swing(player, hand);
        player.awardStat(Stats.ITEM_USED.get(this));
        Compat.useVibration(stack, player, GameEvent.ITEM_INTERACT_START);
    }
}
