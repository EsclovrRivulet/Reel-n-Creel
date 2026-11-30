package io.github.esclovrrivulet.creel.fishing;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import io.github.esclovrrivulet.creel.compat.Compat;

public final class FishermanTrades {
    private FishermanTrades() {}

    public static void onUseEntity(Player player, Level level, Entity entity) {
        if (!level.isClientSide() && !player.isSpectator() && entity instanceof Villager v) {
            addTo(v);
        }
    }

    static boolean isFisherman(Villager v) {
        return Compat.isFisherman(v);
    }

    static int addTo(Villager v) {
        if (!isFisherman(v)) {
            return 0;
        }
        MerchantOffers offers = v.getOffers();
        FishingData.Trades t = FishingData.trades();
        int added = 0;
        for (FishingData.Buy b : t.buys()) {
            Item item = BuiltInRegistries.ITEM.getValue(b.item());
            if (item == Items.AIR || has(offers, item)) {
                continue;
            }
            offers.add(new MerchantOffer(new ItemCost(item, b.count()), new ItemStack(Items.EMERALD), t.maxUses(), t.xp(), t.priceMultiplier()));
            added++;
        }
        return added;
    }

    static boolean has(MerchantOffers offers, Item item) {
        for (MerchantOffer o : offers) {
            if (o.getItemCostA().item().value() == item && o.getResult().is(Items.EMERALD)) {
                return true;
            }
        }
        return false;
    }
}
