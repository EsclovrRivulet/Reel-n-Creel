package io.github.esclovrrivulet.creel.fishing;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.gamerules.GameRules;

import java.util.ArrayList;
import java.util.List;
import io.github.esclovrrivulet.creel.compat.Compat;

public final class CatchInto {
    static final int BOX_SLOTS = 27;

    static List<ItemStack> lastDrops = List.of();

    private CatchInto() {}

    static InteractionHand otherHand(InteractionHand rodHand) {
        return rodHand == null ? null : rodHand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }

    static boolean take(ServerLevel level, Player player, InteractionHand rodHand, AbstractFish fish) {
        InteractionHand other = otherHand(rodHand);
        if (other == null) {
            return false;
        }
        ItemStack held = player.getItemInHand(other);
        if (held.is(Items.WATER_BUCKET)) {
            return Compat.bucketMobPickup(player, other, fish);
        }
        boolean bundle = Compat.isBundle(held);
        if (held.getCount() != 1 || !(bundle || Compat.isShulkerBox(held))) {
            return false;
        }
        if (fish.isBaby() || !level.getGameRules().get(GameRules.MOB_DROPS)) {
            return false;
        }
        List<ItemStack> drops = drops(level, player, fish);
        List<ItemStack> copies = new ArrayList<>();
        int total = 0;
        for (ItemStack s : drops) {
            copies.add(s.copy());
            total += s.getCount();
        }
        lastDrops = copies;
        List<ItemStack> left = bundle ? intoBundle(held, drops) : intoBox(held, drops);
        int notIn = 0;
        for (ItemStack s : left) {
            notIn += s.getCount();
            Treasure.toss(level, fish, player, s);
        }
        if (bundle && notIn < total) {
            level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 0.8F,
                0.8F + level.getRandom().nextFloat() * 0.4F);
        }
        if (fish.shouldDropExperience()) {
            int xp = fish.getExperienceReward(level, player);
            if (xp > 0) {
                ExperienceOrb.award(level, player.position(), xp);
            }
        }
        fish.discard();
        return true;
    }

    private static List<ItemStack> drops(ServerLevel level, Player player, AbstractFish fish) {
        List<ItemStack> out = new ArrayList<>();
        Compat.killDrops(level, player, fish, s -> {
            if (!s.isEmpty()) {
                out.add(s);
            }
        });
        return out;
    }

    private static List<ItemStack> intoBundle(ItemStack bundle, List<ItemStack> drops) {
        BundleContents.Mutable contents = Compat.mutable(bundle.getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY));
        List<ItemStack> left = new ArrayList<>();
        boolean any = false;
        for (ItemStack s : drops) {
            if (s.getItem().canFitInsideContainerItems()) {
                any |= contents.tryInsert(s) > 0;
            }
            if (!s.isEmpty()) {
                left.add(s);
            }
        }
        if (any) {
            bundle.set(DataComponents.BUNDLE_CONTENTS, contents.toImmutable());
        }
        return left;
    }

    private static List<ItemStack> intoBox(ItemStack box, List<ItemStack> drops) {
        NonNullList<ItemStack> slots = NonNullList.withSize(BOX_SLOTS, ItemStack.EMPTY);
        box.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(slots);
        List<ItemStack> left = new ArrayList<>();
        boolean any = false;
        for (ItemStack s : drops) {
            if (s.getItem().canFitInsideContainerItems()) {
                for (int i = 0; i < BOX_SLOTS && !s.isEmpty(); i++) {
                    ItemStack in = slots.get(i);
                    if (!in.isEmpty() && ItemStack.isSameItemSameComponents(in, s)) {
                        int n = Math.min(s.getCount(), in.getMaxStackSize() - in.getCount());
                        if (n > 0) {
                            in.grow(n);
                            s.shrink(n);
                            any = true;
                        }
                    }
                }
                for (int i = 0; i < BOX_SLOTS && !s.isEmpty(); i++) {
                    if (slots.get(i).isEmpty()) {
                        slots.set(i, s.split(Math.min(s.getCount(), s.getMaxStackSize())));
                        any = true;
                    }
                }
            }
            if (!s.isEmpty()) {
                left.add(s);
            }
        }
        if (any) {
            box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(slots));
        }
        return left;
    }
}
