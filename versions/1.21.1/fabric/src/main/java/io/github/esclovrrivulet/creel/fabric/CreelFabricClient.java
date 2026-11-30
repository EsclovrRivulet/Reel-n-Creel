package io.github.esclovrrivulet.creel.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.model.loading.v1.FabricBakedModelManager;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.object.builder.v1.client.model.FabricModelPredicateProviderRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import io.github.esclovrrivulet.creel.CreelMod;
import io.github.esclovrrivulet.creel.CreelModClient;
import io.github.esclovrrivulet.creel.client.HeldRodModels;
import io.github.esclovrrivulet.creel.client.RodDebug;
import io.github.esclovrrivulet.creel.client.SpawnItemProperty;

public class CreelFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            dispatcher.register(ClientCommandManager.literal(RodDebug.LINE_COMMAND).executes(c -> {
                c.getSource().sendFeedback(RodDebug.toggleLine());
                return 1;
            }));
            dispatcher.register(ClientCommandManager.literal(RodDebug.STAGE_COMMAND).executes(c -> {
                c.getSource().sendFeedback(RodDebug.toggleStage());
                return 1;
            }));
        });
        ClientTickEvents.END_CLIENT_TICK.register(RodDebug::onEndClientTick);
        HeldRodModels.registerProperties(FabricModelPredicateProviderRegistry::register);
        ModelLoadingPlugin.register(context -> context.addModels(HeldRodModels.rootModels()));
        HeldRodModels.lookup(id -> ((FabricBakedModelManager) Minecraft.getInstance().getModelManager()).getModel(id));
        CreelModClient.registerModelLayers((layer, definition) -> EntityModelLayerRegistry.registerModelLayer(layer, definition::get));
        CreelModClient.registerRenderers(EntityRendererRegistry::register);
        BlockRenderLayerMap.INSTANCE.putBlock(CreelMod.FISH_SPAWN, RenderType.tripwire());
        FabricModelPredicateProviderRegistry.register(CreelMod.FISH_SPAWN_ITEM, SpawnItemProperty.ID,
            (stack, level, entity, seed) -> SpawnItemProperty.value(stack));
    }
}
