package io.github.esclovrrivulet.creel.fabric;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import io.github.esclovrrivulet.creel.CreelMod;
import io.github.esclovrrivulet.creel.mixin.SpawnPlacementsAccessor;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

public class CreelFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        CreelMod.registerBlocks((id, block) -> Registry.register(BuiltInRegistries.BLOCK, id, block));
        CreelMod.registerEntityTypes((id, type) -> Registry.register(BuiltInRegistries.ENTITY_TYPE, id, type));
        for (CreelMod.SpawnPlacement p : CreelMod.spawnPlacements()) {
            SpawnPlacementsAccessor.creel$register(p.type(), p.placementType(), p.heightmap(), p.predicate());
        }
        CreelMod.attributes().forEach(FabricDefaultAttributeRegistry::register);
        CreelMod.registerItems((id, item) -> Registry.register(BuiltInRegistries.ITEM, id, item));

        ResourceManagerHelper data = ResourceManagerHelper.get(PackType.SERVER_DATA);
        for (Map.Entry<ResourceLocation, PreparableReloadListener> e : CreelMod.dataReloadListeners().entrySet()) {
            data.registerReloadListener(withId(e.getKey(), e.getValue()));
        }

        ServerLifecycleEvents.SERVER_STARTING.register(CreelMod::onServerStarting);
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            CreelMod.onUseEntity(player, level, entity);
            return InteractionResult.PASS;
        });
        ServerTickEvents.END_SERVER_TICK.register(CreelMod::onEndServerTick);
        ServerEntityEvents.ENTITY_LOAD.register(CreelMod::onEntityLoad);
        ServerEntityEvents.ENTITY_UNLOAD.register(CreelMod::onEntityUnload);
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> CreelMod.onDataPackReloaded(server));
        ServerLifecycleEvents.SERVER_STOPPED.register(CreelMod::onServerStopped);
        CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> CreelMod.registerCommands(dispatcher));

        CreelMod.registerCreativeTab(FabricItemGroup.builder(), (id, tab) -> Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id, tab));
        ItemGroupEvents.modifyEntriesEvent(CreelMod.CREATIVE_TAB).register(entries -> {
            for (ItemStack stack : CreelMod.creativeTabContents()) {
                entries.accept(stack);
            }
        });
    }

    private static IdentifiableResourceReloadListener withId(ResourceLocation id, PreparableReloadListener listener) {
        return new IdentifiableResourceReloadListener() {
            @Override
            public ResourceLocation getFabricId() {
                return id;
            }

            @Override
            public CompletableFuture<Void> reload(PreparationBarrier barrier, ResourceManager manager, ProfilerFiller prepareProfiler,
                                                  ProfilerFiller applyProfiler, Executor prepareExecutor, Executor applyExecutor) {
                return listener.reload(barrier, manager, prepareProfiler, applyProfiler, prepareExecutor, applyExecutor);
            }

            @Override
            public String getName() {
                return listener.getName();
            }
        };
    }
}
