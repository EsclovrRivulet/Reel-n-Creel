package io.github.esclovrrivulet.creel.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import io.github.esclovrrivulet.creel.mixin.GameRendererInvoker;

final class RodView {
    private RodView() {}

    private static final Logger LOG = LoggerFactory.getLogger("creel");
    private static final Matrix4f BOB = new Matrix4f(), VIEW = new Matrix4f();
    private static final Quaternionf TURN = new Quaternionf();
    private static final PoseStack BOB_STACK = new PoseStack();
    private static boolean invoker = true;

    private static float partialTick(Minecraft mc) {
        return mc.getTimer().getGameTimeDeltaPartialTick(true);
    }

    private static Camera camera(Minecraft mc) {
        return mc.gameRenderer.getMainCamera();
    }

    static boolean known(Minecraft mc) {
        return camera(mc).isInitialized();
    }

    static float hudFov(Minecraft mc) {
        if (invoker) {
            try {
                return (float) ((GameRendererInvoker) mc.gameRenderer).creel$getFov(camera(mc), partialTick(mc), false);
            } catch (LinkageError | RuntimeException e) {
                failed(e);
            }
        }
        return 0.0F;
    }

    static double fov(Minecraft mc) {
        if (invoker) {
            try {
                return ((GameRendererInvoker) mc.gameRenderer).creel$getFov(camera(mc), partialTick(mc), true);
            } catch (LinkageError | RuntimeException e) {
                failed(e);
            }
        }
        return mc.options.fov().get();
    }

    static Matrix4fc viewRotation(Minecraft mc) {
        Camera camera = camera(mc);
        return camera.isInitialized() ? VIEW.rotation(camera.rotation().conjugate(TURN)) : null;
    }

    static Vec3 position(Minecraft mc) {
        Camera camera = camera(mc);
        return camera.isInitialized() ? camera.getPosition() : null;
    }

    static Matrix4f bob(Minecraft mc) {
        if (!invoker) {
            return null;
        }
        try {
            PoseStack stack = BOB_STACK;
            while (!stack.clear()) {
                stack.popPose();
            }
            stack.setIdentity();
            float pt = partialTick(mc);
            GameRendererInvoker game = (GameRendererInvoker) mc.gameRenderer;
            game.creel$bobHurt(stack, pt);
            if (mc.options.bobView().get()) {
                game.creel$bobView(stack, pt);
            }
            return BOB.set(stack.last().pose());
        } catch (LinkageError | RuntimeException e) {
            failed(e);
            return null;
        }
    }

    private static void failed(Throwable e) {
        invoker = false;
        LOG.warn("creel: cannot reach the game's field of view and view bobbing, the line's first-person start uses the defaults: {}", e.toString());
    }
}
