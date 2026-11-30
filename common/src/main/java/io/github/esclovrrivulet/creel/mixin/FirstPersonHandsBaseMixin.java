package io.github.esclovrrivulet.creel.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import io.github.esclovrrivulet.creel.client.RodPose;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class FirstPersonHandsBaseMixin {
    @Inject(method = "submitHandsWithItems", at = @At("HEAD"), require = 0, expect = 0)
    private void creel$handBase(float frameInterp, PoseStack poseStack, SubmitNodeCollector collector, PlayerRenderState player,
                                FirstPersonHandsAndItemsRenderState hands, CallbackInfo ci) {
        RodPose.handBase(poseStack.last().pose());
    }

    @Inject(method = "submitHandsWithItems", at = @At("RETURN"), require = 0, expect = 0)
    private void creel$handBaseEnd(float frameInterp, PoseStack poseStack, SubmitNodeCollector collector, PlayerRenderState player,
                                   FirstPersonHandsAndItemsRenderState hands, CallbackInfo ci) {
        RodPose.handBase(null);
    }
}
