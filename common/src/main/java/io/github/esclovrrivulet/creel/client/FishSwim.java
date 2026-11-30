package io.github.esclovrrivulet.creel.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import io.github.esclovrrivulet.creel.compat.ClientCompat;
import io.github.esclovrrivulet.creel.fish.SwimRig;

public final class FishSwim {
    private final SwimRig rig;
    private final ModelPart[] limbs;

    public FishSwim(ModelPart root, SwimRig rig) {
        this.rig = rig;
        this.limbs = new ModelPart[rig.limbs().size()];
        for (int i = 0; i < this.limbs.length; i++) {
            ModelPart part = root;
            for (String name : rig.limbs().get(i).part().split("/")) {
                part = part.getChild(name);
            }
            this.limbs[i] = part;
        }
    }

    public void swim(boolean inWater, float ageInTicks) {
        float effort = inWater ? 1.0F : 1.5F;
        float beat = this.rig.beat() * ageInTicks;
        for (int i = 0; i < this.limbs.length; i++) {
            SwimRig.Limb limb = this.rig.limbs().get(i);
            float angle = (limb.effort() ? effort : 1.0F) * limb.amp() * Mth.sin(limb.freq() * beat + limb.phase());
            ModelPart part = this.limbs[i];
            switch (limb.axis()) {
                case 'x' -> part.xRot += angle;
                case 'y' -> part.yRot += angle;
                case 'z' -> part.zRot += angle;
                case 'X' -> part.x += angle;
                case 'Y' -> part.y += angle;
                case 'Z' -> part.z += angle;
                default -> { }
            }
        }
    }

    public static void turn(PoseStack pose, SwimRig rig, float ageInTicks, boolean inWater) {
        ClientCompat.rotateDegrees(pose, Axis.YP, rig.bodyYaw() * Mth.sin(rig.beat() * ageInTicks));
        if (!inWater) {
            pose.translate(0.1F, 0.1F, -0.1F);
            ClientCompat.rotateDegrees(pose, Axis.ZP, 90.0F);
        }
    }
}
