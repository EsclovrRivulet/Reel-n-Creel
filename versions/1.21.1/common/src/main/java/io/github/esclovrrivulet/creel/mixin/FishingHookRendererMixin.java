package io.github.esclovrrivulet.creel.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.FishingHookRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import io.github.esclovrrivulet.creel.client.RodBobber;
import io.github.esclovrrivulet.creel.client.RodLine;
import io.github.esclovrrivulet.creel.compat.Compat;
import io.github.esclovrrivulet.creel.fishing.CastingRodItem;

@Mixin(FishingHookRenderer.class)
public abstract class FishingHookRendererMixin {
    @Unique
    private static final String RENDER = "render(Lnet/minecraft/world/entity/projectile/FishingHook;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V";

    @Unique
    private static boolean creel$ours;
    @Unique
    private static float creel$taut;
    @Unique
    private static Vec3 creel$start;

    @ModifyVariable(method = "getPlayerHandPos", at = @At("STORE"), ordinal = 0, require = 0, expect = 0)
    private int creel$handSide(int side, @Local(argsOnly = true) Player player) {
        if (player.getMainHandItem().getItem() instanceof CastingRodItem) {
            return player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        }
        return side;
    }

    @Inject(method = RENDER, at = @At("HEAD"), require = 0, expect = 0)
    private void creel$decide(FishingHook hook, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light,
                              CallbackInfo ci) {
        Player owner = hook.getPlayerOwner();
        boolean rodOfOurs = owner != null && RodLine.rodHeld(owner) != null;
        creel$ours = owner != null && (rodOfOurs || RodLine.vanillaRodHeld(owner));
        creel$taut = creel$ours && rodOfOurs ? RodLine.taut(hook, partialTick) : 0.0F;
        creel$start = null;
    }

    @WrapWithCondition(method = RENDER, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/entity/FishingHookRenderer;vertex(Lcom/mojang/blaze3d/vertex/VertexConsumer;Lcom/mojang/blaze3d/vertex/PoseStack$Pose;IFIII)V"),
        require = 0, expect = 0)
    private boolean creel$vanillaBobber(VertexConsumer out, PoseStack.Pose pose, int light, float x, int y, int u, int v) {
        return !creel$ours;
    }

    @ModifyExpressionValue(method = RENDER, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/entity/FishingHookRenderer;getPlayerHandPos(Lnet/minecraft/world/entity/player/Player;FF)Lnet/minecraft/world/phys/Vec3;"),
        require = 0, expect = 0)
    private Vec3 creel$ourLineStart(Vec3 hand, @Local(argsOnly = true) FishingHook hook, @Local(argsOnly = true, ordinal = 1) float partialTick) {
        Player owner = hook.getPlayerOwner();
        if (!creel$ours || owner == null) {
            return hand;
        }
        float swing = Mth.sin(Mth.sqrt(Compat.swingProgress(owner, partialTick)) * Mth.PI);
        creel$start = RodLine.start(owner, swing, partialTick, hand);
        return creel$start;
    }

    @WrapWithCondition(method = RENDER, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/entity/FishingHookRenderer;stringVertex(FFFLcom/mojang/blaze3d/vertex/VertexConsumer;Lcom/mojang/blaze3d/vertex/PoseStack$Pose;FF)V"),
        require = 0, expect = 0)
    private boolean creel$vanillaLine(float x, float y, float z, VertexConsumer out, PoseStack.Pose pose, float t0, float t1) {
        return !(creel$ours && creel$start != null);
    }

    @Inject(method = RENDER, at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V", ordinal = 1),
        require = 0, expect = 0)
    private void creel$ourLineAndBobber(FishingHook hook, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
                                       int light, CallbackInfo ci) {
        if (!creel$ours || creel$start == null) {
            return;
        }
        Vec3 offset = creel$start.subtract(hook.getPosition(partialTick).add(0.0, 0.25, 0.0));
        double hx = Mth.lerp(partialTick, hook.xOld, hook.getX()), hy = Mth.lerp(partialTick, hook.yOld, hook.getY());
        double hz = Mth.lerp(partialTick, hook.zOld, hook.getZ());
        RodLine.draw((float) offset.x, (float) offset.y, (float) offset.z, hx, hy, hz, light, creel$taut, poseStack.last(),
            buffers.getBuffer(RenderType.entityTranslucent(RodLine.DOT_TEXTURE)));
        float toOwner = (float) Math.atan2(offset.x, offset.z);
        VertexConsumer bobber = buffers.getBuffer(RenderType.entityCutout(((FishingHookRenderer) (Object) this).getTextureLocation(hook)));
        poseStack.pushPose();
        poseStack.scale(0.5F, 0.5F, 0.5F);
        poseStack.mulPose(Axis.YP.rotation(toOwner));
        RodBobber.draw(poseStack.last(), bobber, light);
        poseStack.popPose();
        creel$ours = false;
        creel$start = null;
    }
}
