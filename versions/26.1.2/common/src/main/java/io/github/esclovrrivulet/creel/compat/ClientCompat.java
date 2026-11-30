package io.github.esclovrrivulet.creel.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.GameRenderState;
import org.joml.Quaternionfc;

public final class ClientCompat {
    private ClientCompat() {}

    public static void rotateDegrees(PoseStack pose, Axis axis, float degrees) {
        pose.mulPose(axis.rotationDegrees(degrees));
    }

    public static void rotate(PoseStack pose, Quaternionfc rotation) {
        pose.mulPose(rotation);
    }

    public static Camera mainCamera(GameRenderer renderer) {
        return renderer.getMainCamera();
    }

    public static GameRenderState gameRenderState(GameRenderer renderer) {
        return renderer.getGameRenderState();
    }
}
