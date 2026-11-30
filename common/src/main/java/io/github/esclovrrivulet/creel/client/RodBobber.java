package io.github.esclovrrivulet.creel.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;

public final class RodBobber {
    private static final float T = 1.0F / 8.0F;
    private static final float SHIFT = -0.5F - T / 2.0F;
    private static final int[][] PARTS = {
        {3, 1, 3, 3, 3},
        {4, 4, 1, 4, 1},
        {3, 7, 1, 1, 1},
        {2, 6, 1, 1, 1},
    };

    private RodBobber() {}

    public static void draw(PoseStack.Pose pose, VertexConsumer out, int light) {
        for (int[] p : PARTS) {
            float x0 = p[0] * T + SHIFT, x1 = x0 + p[2] * T;
            float y1 = 0.5F - p[1] * T, y0 = y1 - p[3] * T;
            float z1 = p[4] * T / 2.0F, z0 = -z1;
            float u0 = p[0] * T, u1 = u0 + p[2] * T, v0 = p[1] * T, v1 = v0 + p[3] * T;
            quad(pose, out, light, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, u0, v1, u1, v1, u1, v0, u0, v0, 0, 0, 1);
            quad(pose, out, light, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, u1, v1, u0, v1, u0, v0, u1, v0, 0, 0, -1);
            quad(pose, out, light, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, u1 - T, v1, u1, v1, u1, v0, u1 - T, v0, 1, 0, 0);
            quad(pose, out, light, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, u0, v1, u0 + T, v1, u0 + T, v0, u0, v0, -1, 0, 0);
            quad(pose, out, light, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, u0, v0 + T, u1, v0 + T, u1, v0, u0, v0, 0, 1, 0);
            quad(pose, out, light, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, u0, v1 - T, u1, v1 - T, u1, v1, u0, v1, 0, -1, 0);
        }
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer out, int light,
                             float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz,
                             float au, float av, float bu, float bv, float cu, float cv, float du, float dv, float nx, float ny, float nz) {
        vertex(pose, out, light, ax, ay, az, au, av, nx, ny, nz);
        vertex(pose, out, light, bx, by, bz, bu, bv, nx, ny, nz);
        vertex(pose, out, light, cx, cy, cz, cu, cv, nx, ny, nz);
        vertex(pose, out, light, dx, dy, dz, du, dv, nx, ny, nz);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer out, int light, float x, float y, float z, float u, float v,
                               float nx, float ny, float nz) {
        out.addVertex(pose, x, y, z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
    }
}
