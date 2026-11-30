package io.github.esclovrrivulet.creel.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.entity.HumanoidArm;
import io.github.esclovrrivulet.creel.fishing.CastingRodItem;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import org.joml.Quaternionf;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.FishingHookRenderer;
import net.minecraft.client.renderer.entity.state.FishingHookRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import io.github.esclovrrivulet.creel.client.RodBobber;
import io.github.esclovrrivulet.creel.client.RodLine;
import io.github.esclovrrivulet.creel.client.RodLineState;
import io.github.esclovrrivulet.creel.compat.ClientCompat;
import io.github.esclovrrivulet.creel.compat.Compat;

@Mixin(FishingHookRenderer.class)
public abstract class FishingHookRendererMixin {
    @ModifyReturnValue(method = "getHoldingArm(Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/entity/HumanoidArm;", at = @At("RETURN"),
        require = 0, expect = 0)
    private static HumanoidArm creel$holdingArm(HumanoidArm arm, Player player) {
        return player.getMainHandItem().getItem() instanceof CastingRodItem ? player.getMainArm() : arm;
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/projectile/FishingHook;Lnet/minecraft/client/renderer/entity/state/FishingHookRenderState;F)V",
        at = @At("TAIL"), require = 0, expect = 0)
    private void creel$ourLineStart(FishingHook hook, FishingHookRenderState state, float partialTick, CallbackInfo ci) {
        if (!((Object) state instanceof RodLineState mark)) {
            return;
        }
        Player owner = hook.getPlayerOwner();
        boolean rodOfOurs = owner != null && RodLine.rodHeld(owner) != null;
        boolean ours = owner != null && (rodOfOurs || RodLine.vanillaRodHeld(owner)) && state.lineOriginOffset != null;
        mark.creel$setOurLine(ours);
        mark.creel$setTaut(ours && rodOfOurs ? RodLine.taut(hook, partialTick) : 0.0F);
        if (!ours) {
            return;
        }
        Vec3 hookPoint = hook.getPosition(partialTick).add(0.0, 0.25, 0.0);
        Vec3 hand = hookPoint.add(state.lineOriginOffset);
        float swing = Mth.sin(Mth.sqrt(Compat.swingProgress(owner, partialTick)) * Mth.PI);
        state.lineOriginOffset = RodLine.start(owner, swing, partialTick, hand).subtract(hookPoint);
    }

    @WrapOperation(method = "submit(Lnet/minecraft/client/renderer/entity/state/FishingHookRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitCustomGeometry(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;Lnet/minecraft/client/renderer/SubmitNodeCollector$CustomGeometryRenderer;)V",
            ordinal = 0), require = 0, expect = 0)
    private void creel$ourBobber(SubmitNodeCollector collector, PoseStack poseStack, RenderType type, SubmitNodeCollector.CustomGeometryRenderer renderer,
                                 Operation<Void> original, @Local(argsOnly = true) FishingHookRenderState state,
                                 @Local(argsOnly = true) CameraRenderState camera) {
        if (!((Object) state instanceof RodLineState mark) || !mark.creel$ourLine() || state.lineOriginOffset == null || camera == null
            || camera.orientation == null) {
            original.call(collector, poseStack, type, renderer);
            return;
        }
        int light = state.lightCoords;
        float toOwner = (float) Math.atan2(state.lineOriginOffset.x, state.lineOriginOffset.z);
        poseStack.pushPose();
        ClientCompat.rotate(poseStack, new Quaternionf(camera.orientation).conjugate());
        ClientCompat.rotate(poseStack, Axis.YP.rotation(toOwner));
        collector.submitCustomGeometry(poseStack, type, (pose, out) -> RodBobber.draw(pose, out, light));
        poseStack.popPose();
    }

    @WrapOperation(method = "submit(Lnet/minecraft/client/renderer/entity/state/FishingHookRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitCustomGeometry(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;Lnet/minecraft/client/renderer/SubmitNodeCollector$CustomGeometryRenderer;)V",
            ordinal = 1), require = 0, expect = 0)
    private void creel$ourLine(SubmitNodeCollector collector, PoseStack poseStack, RenderType type, SubmitNodeCollector.CustomGeometryRenderer renderer,
                               Operation<Void> original, @Local(argsOnly = true) FishingHookRenderState state) {
        if (!((Object) state instanceof RodLineState mark) || !mark.creel$ourLine() || state.lineOriginOffset == null) {
            original.call(collector, poseStack, type, renderer);
            return;
        }
        float x = (float) state.lineOriginOffset.x, y = (float) state.lineOriginOffset.y, z = (float) state.lineOriginOffset.z;
        double hx = state.x, hy = state.y, hz = state.z;
        int light = state.lightCoords;
        float taut = mark.creel$taut();
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(RodLine.DOT_TEXTURE),
            (pose, out) -> RodLine.draw(x, y, z, hx, hy, hz, light, taut, pose, out));
    }
}
