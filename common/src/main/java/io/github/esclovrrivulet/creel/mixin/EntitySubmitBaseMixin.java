package io.github.esclovrrivulet.creel.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import io.github.esclovrrivulet.creel.client.RodPose;

@Mixin(EntityRenderDispatcher.class)
public abstract class EntitySubmitBaseMixin {
    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lnet/minecraft/client/renderer/state/level/CameraRenderState;DDDLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;)V",
        at = @At("HEAD"), require = 0, expect = 0)
    private void creel$entityBase(EntityRenderState state, CameraRenderState camera, double x, double y, double z, PoseStack poseStack,
                                  SubmitNodeCollector collector, CallbackInfo ci) {
        if (state instanceof AvatarRenderState avatar) {
            RodPose.entityBase(avatar.id, poseStack.last().pose(), x, y, z);
        }
    }

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lnet/minecraft/client/renderer/state/level/CameraRenderState;DDDLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;)V",
        at = @At("RETURN"), require = 0, expect = 0)
    private void creel$entityBaseEnd(EntityRenderState state, CameraRenderState camera, double x, double y, double z, PoseStack poseStack,
                                     SubmitNodeCollector collector, CallbackInfo ci) {
        if (state instanceof AvatarRenderState avatar) {
            RodPose.entityBaseEnd(avatar.id);
        }
    }
}
