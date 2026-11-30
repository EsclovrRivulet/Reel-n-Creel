package io.github.esclovrrivulet.creel.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(GameRenderer.class)
public interface GameRendererInvoker {
    @Invoker("getFov")
    double creel$getFov(Camera camera, float partialTick, boolean useFovSetting);

    @Invoker("bobHurt")
    void creel$bobHurt(PoseStack poseStack, float partialTick);

    @Invoker("bobView")
    void creel$bobView(PoseStack poseStack, float partialTick);
}
