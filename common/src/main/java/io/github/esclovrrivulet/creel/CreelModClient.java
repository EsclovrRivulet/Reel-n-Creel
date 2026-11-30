package io.github.esclovrrivulet.creel;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.EntityType;
import io.github.esclovrrivulet.creel.client.FishLayers;
import io.github.esclovrrivulet.creel.client.FishModel;
import io.github.esclovrrivulet.creel.client.FishRenderer;
import io.github.esclovrrivulet.creel.entity.FishEntity;
import io.github.esclovrrivulet.creel.fish.FishTable;
import io.github.esclovrrivulet.creel.fish.Species;

import java.util.function.Supplier;

public final class CreelModClient {
    private CreelModClient() {}

    @FunctionalInterface
    public interface LayerSink {
        void register(ModelLayerLocation layer, Supplier<LayerDefinition> definition);
    }

    @FunctionalInterface
    public interface RendererSink {
        void register(EntityType<FishEntity> type, EntityRendererProvider<FishEntity> renderer);
    }

    public static void registerModelLayers(LayerSink sink) {
        for (Species s : FishTable.ALL) {
            sink.register(FishModel.layer(s), () -> FishLayers.create(s.id()));
        }
    }

    public static void registerRenderers(RendererSink sink) {
        for (Species s : FishTable.ALL) {
            sink.register(CreelMod.FISH.get(s.id()), context -> new FishRenderer(context, s));
        }
    }
}
