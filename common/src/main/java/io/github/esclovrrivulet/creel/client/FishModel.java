package io.github.esclovrrivulet.creel.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import io.github.esclovrrivulet.creel.CreelMod;
import io.github.esclovrrivulet.creel.fish.Species;
import io.github.esclovrrivulet.creel.fish.SwimRig;

public class FishModel extends EntityModel<LivingEntityRenderState> {
    private final FishSwim swim;

    public FishModel(ModelPart root, SwimRig rig) {
        super(root);
        this.swim = new FishSwim(root, rig);
    }

    public static ModelLayerLocation layer(Species species) {
        return new ModelLayerLocation(Identifier.fromNamespaceAndPath(CreelMod.MOD_ID, species.id()), "main");
    }

    @Override
    public void setupAnim(LivingEntityRenderState state) {
        super.setupAnim(state);
        this.swim.swim(state.isInWater, state.ageInTicks);
    }
}
