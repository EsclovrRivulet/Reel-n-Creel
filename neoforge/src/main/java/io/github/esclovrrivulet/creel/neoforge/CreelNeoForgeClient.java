package io.github.esclovrrivulet.creel.neoforge;

import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterRangeSelectItemModelPropertyEvent;
import net.neoforged.neoforge.common.NeoForge;
import io.github.esclovrrivulet.creel.CreelMod;
import io.github.esclovrrivulet.creel.CreelModClient;
import io.github.esclovrrivulet.creel.client.RodBendProperty;
import io.github.esclovrrivulet.creel.client.RodDebug;

@Mod(value = CreelMod.MOD_ID, dist = Dist.CLIENT)
public class CreelNeoForgeClient {
    public CreelNeoForgeClient(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener((RegisterClientCommandsEvent e) -> {
            e.getDispatcher().register(Commands.literal(RodDebug.LINE_COMMAND).executes(c -> {
                Component msg = RodDebug.toggleLine();
                c.getSource().sendSuccess(() -> msg, false);
                return 1;
            }));
            e.getDispatcher().register(Commands.literal(RodDebug.STAGE_COMMAND).executes(c -> {
                Component msg = RodDebug.toggleStage();
                c.getSource().sendSuccess(() -> msg, false);
                return 1;
            }));
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> RodDebug.onEndClientTick(Minecraft.getInstance()));
        modBus.addListener((RegisterRangeSelectItemModelPropertyEvent e) -> e.register(RodBendProperty.ID, RodBendProperty.MAP_CODEC));
        modBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions e) ->
            CreelModClient.registerModelLayers((layer, definition) -> e.registerLayerDefinition(layer, definition)));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) ->
            CreelModClient.registerRenderers((type, renderer) -> e.registerEntityRenderer(type, renderer)));
    }
}
