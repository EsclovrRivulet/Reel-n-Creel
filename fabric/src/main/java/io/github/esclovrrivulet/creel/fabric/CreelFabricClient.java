package io.github.esclovrrivulet.creel.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import io.github.esclovrrivulet.creel.CreelModClient;
import io.github.esclovrrivulet.creel.client.RodBendProperty;
import io.github.esclovrrivulet.creel.client.RodDebug;

public class CreelFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {
            dispatcher.register(ClientCommands.literal(RodDebug.LINE_COMMAND).executes(c -> {
                c.getSource().sendFeedback(RodDebug.toggleLine());
                return 1;
            }));
            dispatcher.register(ClientCommands.literal(RodDebug.STAGE_COMMAND).executes(c -> {
                c.getSource().sendFeedback(RodDebug.toggleStage());
                return 1;
            }));
        });
        ClientTickEvents.END_CLIENT_TICK.register(RodDebug::onEndClientTick);
        RodBendProperty.register();
        CreelModClient.registerModelLayers((layer, definition) -> ModelLayerRegistry.registerModelLayer(layer, definition::get));
        CreelModClient.registerRenderers(EntityRendererRegistry::register);
    }
}
