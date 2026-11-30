package io.github.esclovrrivulet.creel.fishing;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import io.github.esclovrrivulet.creel.CreelMod;

public final class Treasure {
    public static final ResourceKey<LootTable> TABLE = ResourceKey.create(Registries.LOOT_TABLE,
        Identifier.fromNamespaceAndPath(CreelMod.MOD_ID, "gameplay/fishing/treasure"));

    static double forced = -1;

    private Treasure() {}

    static double chance(CastingHook hook) {
        return forced >= 0 ? forced : FishingData.treasureChance(hook.rod(), hook.luck());
    }

    static LootParams params(ServerLevel level, Vec3 at, ItemStack rod, Entity hook, float luck) {
        return new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, at).withParameter(LootContextParams.TOOL, rod)
            .withOptionalParameter(LootContextParams.THIS_ENTITY, hook).withLuck(luck).create(LootContextParamSets.FISHING);
    }

    static int roll(ServerLevel level, CastingHook hook, Entity fish, Player player, ItemStack rod) {
        if (hook.getRandom().nextDouble() >= chance(hook)) {
            return 0;
        }
        LootTable table = level.getServer().reloadableRegistries().getLootTable(TABLE);
        int thrown = 0;
        for (ItemStack stack : table.getRandomItems(params(level, fish.position(), rod, hook, hook.luck() + player.getLuck()))) {
            toss(level, fish, player, stack);
            thrown++;
        }
        return thrown;
    }

    static void toss(ServerLevel level, Entity from, Player player, ItemStack stack) {
        ItemEntity item = new ItemEntity(level, from.getX(), from.getY(), from.getZ(), stack);
        double dx = player.getX() - from.getX(), dy = player.getY() - from.getY(), dz = player.getZ() - from.getZ();
        item.setDeltaMovement(dx * 0.1, dy * 0.1 + Math.sqrt(Math.sqrt(dx * dx + dy * dy + dz * dz)) * 0.08, dz * 0.1);
        level.addFreshEntity(item);
    }
}
