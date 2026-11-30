package io.github.esclovrrivulet.creel.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import io.github.esclovrrivulet.creel.compat.ClientCompat;

import java.lang.reflect.Method;

final class RodView {
    private RodView() {}

    private static final Logger LOG = LoggerFactory.getLogger("creel");
    private static final Matrix4f BOB = new Matrix4f();
    private static final PoseStack BOB_STACK = new PoseStack();
    private static final Object[] BOB_ARGS = new Object[2];
    private static Method bobHurt, bobView;
    private static boolean reflected;

    private static CameraRenderState camera(Minecraft mc) {
        return ClientCompat.gameRenderState(mc.gameRenderer).levelRenderState.cameraRenderState;
    }

    static boolean known(Minecraft mc) {
        return camera(mc) != null;
    }

    static float hudFov(Minecraft mc) {
        return camera(mc).hudFov;
    }

    static double fov(Minecraft mc) {
        return ClientCompat.mainCamera(mc.gameRenderer).getFov();
    }

    static Matrix4fc viewRotation(Minecraft mc) {
        CameraRenderState cam = camera(mc);
        return cam == null ? null : cam.viewRotationMatrix;
    }

    static Vec3 position(Minecraft mc) {
        CameraRenderState cam = camera(mc);
        return cam == null ? null : cam.pos;
    }

    static Matrix4f bob(Minecraft mc) {
        if (!reflected) {
            reflected = true;
            try {
                bobHurt = GameRenderer.class.getDeclaredMethod("bobHurt", CameraRenderState.class, PoseStack.class);
                bobView = GameRenderer.class.getDeclaredMethod("bobView", CameraRenderState.class, PoseStack.class);
                bobHurt.setAccessible(true);
                bobView.setAccessible(true);
            } catch (ReflectiveOperationException | RuntimeException e) {
                LOG.warn("creel: cannot reach the view bobbing, the line's first-person start ignores it: {}", e.toString());
                bobHurt = bobView = null;
            }
        }
        if (bobHurt == null) {
            return null;
        }
        try {
            PoseStack stack = BOB_STACK;
            while (!stack.isEmpty()) {
                stack.popPose();
            }
            stack.setIdentity();
            BOB_ARGS[0] = camera(mc);
            BOB_ARGS[1] = stack;
            bobHurt.invoke(mc.gameRenderer, BOB_ARGS);
            if (ClientCompat.gameRenderState(mc.gameRenderer).optionsRenderState.bobView) {
                bobView.invoke(mc.gameRenderer, BOB_ARGS);
            }
            return BOB.set(stack.last().pose());
        } catch (ReflectiveOperationException | RuntimeException e) {
            bobHurt = null;
            return null;
        }
    }
}
