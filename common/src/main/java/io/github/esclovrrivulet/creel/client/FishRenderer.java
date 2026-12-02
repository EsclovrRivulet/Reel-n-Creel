package io.github.esclovrrivulet.creel.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import io.github.esclovrrivulet.creel.CreelMod;
import io.github.esclovrrivulet.creel.entity.FishEntity;
import io.github.esclovrrivulet.creel.fish.Species;

public class FishRenderer extends MobRenderer<FishEntity, LivingEntityRenderState, FishModel> {
    private final Species species;
    private final Identifier texture;

    public FishRenderer(EntityRendererProvider.Context context, Species species) {
        super(context, new FishModel(context.bakeLayer(FishModel.layer(species)), species.rig()), species.shadow());
        this.species = species;
        this.texture = Identifier.fromNamespaceAndPath(CreelMod.MOD_ID, species.texture());
    }

    @Override
    public Identifier getTextureLocation(LivingEntityRenderState state) {
        return this.texture;
    }

    public static class TiltState extends LivingEntityRenderState {
        public float pitchUp;
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new TiltState();
    }

    @Override
    public void extractRenderState(FishEntity fish, LivingEntityRenderState state, float partialTick) {
        super.extractRenderState(fish, state, partialTick);
        if (state instanceof TiltState t) {
            t.pitchUp = fish.pitchUp(partialTick);
        }
    }

    @Override
    protected void setupRotations(LivingEntityRenderState state, PoseStack pose, float bodyRot, float scale) {
        super.setupRotations(state, pose, bodyRot, scale);
        FishSwim.turn(pose, this.species.rig(), state.ageInTicks, state.isInWater);
        if (state instanceof TiltState t) {
            pitch(pose, t.pitchUp);
        }
    }

    static void pitch(PoseStack pose, float noseUp) {
        if (noseUp != 0.0F) {
            pose.translate(0.0F, 0.15F, 0.0F);
            io.github.esclovrrivulet.creel.compat.ClientCompat.rotateDegrees(pose, com.mojang.math.Axis.XP, noseUp);
            pose.translate(0.0F, -0.15F, 0.0F);
        }
    }

    @Override
    protected void scale(LivingEntityRenderState state, PoseStack pose) {
        float s = this.species.scale();
        pose.scale(s, s, s);
    }
}
