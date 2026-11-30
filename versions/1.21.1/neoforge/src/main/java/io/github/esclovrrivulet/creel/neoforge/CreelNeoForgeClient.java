package io.github.esclovrrivulet.creel.neoforge;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.common.NeoForge;
import io.github.esclovrrivulet.creel.CreelMod;
import io.github.esclovrrivulet.creel.CreelModClient;
import io.github.esclovrrivulet.creel.client.HeldRodModels;
import io.github.esclovrrivulet.creel.client.RodDebug;
import io.github.esclovrrivulet.creel.client.SpawnItemProperty;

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
        modBus.addListener((ModelEvent.RegisterAdditional e) ->
            HeldRodModels.rootModels().forEach(id -> e.register(ModelResourceLocation.standalone(id))));
        HeldRodModels.lookup(id -> Minecraft.getInstance().getModelManager().getModel(ModelResourceLocation.standalone(id)));
        modBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions e) ->
            CreelModClient.registerModelLayers((layer, definition) -> e.registerLayerDefinition(layer, definition)));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) ->
            CreelModClient.registerRenderers((type, renderer) -> e.registerEntityRenderer(type, renderer)));
        modBus.addListener((FMLClientSetupEvent e) -> e.enqueueWork(() -> {
            ItemBlockRenderTypes.setRenderLayer(CreelMod.FISH_SPAWN, RenderType.tripwire());
            ItemProperties.register(CreelMod.FISH_SPAWN_ITEM, SpawnItemProperty.ID, (stack, level, entity, seed) -> SpawnItemProperty.value(stack));
            HeldRodModels.registerProperties(ItemProperties::register);
        }));
    }
}
