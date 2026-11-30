package io.github.esclovrrivulet.creel.neoforge;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import io.github.esclovrrivulet.creel.CreelMod;

@Mod(CreelMod.MOD_ID)
public class CreelNeoForge {
    public CreelNeoForge(IEventBus modBus) {
        modBus.addListener(CreelNeoForge::register);
        modBus.addListener(CreelNeoForge::spawnPlacements);
        modBus.addListener(CreelNeoForge::attributes);
        modBus.addListener(CreelNeoForge::creativeTabContents);

        IEventBus game = NeoForge.EVENT_BUS;
        game.addListener((AddServerReloadListenersEvent e) -> CreelMod.dataReloadListeners().forEach(e::addListener));
        game.addListener((ServerStartingEvent e) -> CreelMod.onServerStarting(e.getServer()));
        game.addListener((PlayerInteractEvent.EntityInteract e) -> CreelMod.onUseEntity(e.getEntity(), e.getLevel(), e.getTarget()));
        game.addListener((ServerTickEvent.Post e) -> CreelMod.onEndServerTick(e.getServer()));
        game.addListener((OnDatapackSyncEvent e) -> {
            if (e.getPlayer() == null) {
                CreelMod.onDataPackReloaded(e.getPlayerList().getServer());
            }
        });
        game.addListener((ServerStoppedEvent e) -> CreelMod.onServerStopped(e.getServer()));
        game.addListener((RegisterCommandsEvent e) -> CreelMod.registerCommands(e.getDispatcher()));
    }

    private static void register(RegisterEvent event) {
        event.register(Registries.BLOCK, helper -> CreelMod.registerBlocks(helper::register));
        event.register(Registries.ENTITY_TYPE, helper -> CreelMod.registerEntityTypes(helper::register));
        event.register(Registries.ITEM, helper -> {
            if (CreelMod.FISH.isEmpty()) {
                throw new IllegalStateException("creel: the items were to be registered before the entity types (the spawn eggs need them)");
            }
            CreelMod.registerItems(helper::register);
        });
        event.register(Registries.CREATIVE_MODE_TAB, helper -> CreelMod.registerCreativeTab(CreativeModeTab.builder(), helper::register));
    }

    private static void spawnPlacements(RegisterSpawnPlacementsEvent event) {
        for (CreelMod.SpawnPlacement p : CreelMod.spawnPlacements()) {
            event.register(p.type(), p.placementType(), p.heightmap(), p.predicate(), RegisterSpawnPlacementsEvent.Operation.REPLACE);
        }
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        CreelMod.attributes().forEach((type, builder) -> event.put(type, builder.build()));
    }

    private static void creativeTabContents(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreelMod.CREATIVE_TAB) {
            for (ItemStack stack : CreelMod.creativeTabContents()) {
                event.accept(stack);
            }
        }
    }

    public static void onTrackingStart(net.minecraft.world.entity.Entity entity, ServerLevel level) {
        CreelMod.onEntityLoad(entity, level);
    }

    public static void onTrackingEnd(net.minecraft.world.entity.Entity entity, ServerLevel level) {
        CreelMod.onEntityUnload(entity, level);
    }
}
