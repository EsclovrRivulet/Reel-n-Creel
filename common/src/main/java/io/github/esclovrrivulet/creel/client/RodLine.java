package io.github.esclovrrivulet.creel.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import io.github.esclovrrivulet.creel.CreelMod;
import net.minecraft.world.entity.projectile.FishingHook;
import io.github.esclovrrivulet.creel.fishing.BendStage;
import io.github.esclovrrivulet.creel.fishing.CastingRodItem;
import io.github.esclovrrivulet.creel.fishing.HookLevel;
import io.github.esclovrrivulet.creel.fishing.RodTable;

import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import io.github.esclovrrivulet.creel.compat.ClientCompat;

public final class RodLine {
    private RodLine() {}

    public static final double HAND_FOV = 70;

    public static final int ALPHA = 0xE6;
    public static final float CELL_PX = 3.0F;
    public static final int RUN_FLAT = 3, RUN_MID = 2, RUN_STEEP = 1;
    public static final float GAP_START = 0.18F;
    public static final float GAP_EXTEND = 0.25F;
    public static final int MAX_GAP = 2;
    public static final int SOLID_START = 3;
    public static final float DIM_MIN = 0.55F;
    public static final float GREY_BLUE_R = 0.78F, GREY_BLUE_G = 0.86F;
    public static final float DARK_DIM = 0.62F;
    public static final float DARK_COOL_R = 0.16F, DARK_COOL_G = 0.07F;
    public static final Identifier DOT_TEXTURE = Identifier.fromNamespaceAndPath(CreelMod.MOD_ID, "textures/misc/line_dot.png");
    private static final int FULL_BRIGHT = 0xF000F0;
    private static final int MAX_CELLS = 4000;
    private static final double NEAR = 0.05;

    public static HumanoidArm holdingArm(Player player) {
        return player.getMainHandItem().getItem() instanceof CastingRodItem ? player.getMainArm() : player.getMainArm().getOpposite();
    }

    public static RodTable.Rod rodHeld(Player player) {
        return player.getItemHeldByArm(holdingArm(player)).getItem() instanceof CastingRodItem rod ? rod.rod() : null;
    }

    public static HumanoidArm vanillaArm(Player player) {
        return player.getMainHandItem().getItem() instanceof FishingRodItem ? player.getMainArm() : player.getMainArm().getOpposite();
    }

    public static boolean vanillaRodHeld(Player player) {
        return player.getItemHeldByArm(vanillaArm(player)).is(Items.FISHING_ROD);
    }

    public static RodTable.Rod lineRod(Player player) {
        RodTable.Rod rod = rodHeld(player);
        if (rod != null) {
            return rod;
        }
        return vanillaRodHeld(player) ? StickRodTable.FISHING_ROD : null;
    }

    public static Vec3 start(Player player, float swing, float partialTick, Vec3 vanilla) {
        RodTable.Rod rod = lineRod(player);
        if (rod == null) {
            return vanilla;
        }
        Minecraft mc = Minecraft.getInstance();
        boolean firstPerson = mc.options.getCameraType().isFirstPerson() && player == mc.player;
        HumanoidArm arm = rod == StickRodTable.FISHING_ROD ? vanillaArm(player) : holdingArm(player);
        Vec3 drawn = RodPose.tip(player, rod, arm, firstPerson, partialTick);
        return drawn != null ? drawn : vanilla;
    }

    private static void at(float x, float y, float z, float t, float taut, Vector3f out) {
        out.set(x * t, y * t + (1.0F - taut) * y * (t * t - t) * 0.5F + 0.25F, z * t);
    }

    private static final Map<FishingHook, float[]> TAUT = new WeakHashMap<>();

    public static float taut(FishingHook hook, float partialTick) {
        float target = HookLevel.taut(HookLevel.level(hook));
        if (!RodFlex.GLIDE_BETWEEN_STAGES) {
            return target;
        }
        float now = hook.tickCount + partialTick;
        float[] g = TAUT.computeIfAbsent(hook, h -> new float[] {target, target, now});
        float drawn = BendStage.bend(g[0], g[1], now - g[2], RodFlex.GLIDE_TICKS);
        if (target != g[1]) {
            g[0] = drawn;
            g[1] = target;
            g[2] = now;
        }
        return drawn;
    }

    private static int[] cellX = new int[256], cellY = new int[256];
    private static double[] cellDepth = new double[256];
    private static int cellCount;
    private static final Quaternionf ROT = new Quaternionf(), INV = new Quaternionf();
    private static final Vector3f CURVE = new Vector3f(), PROJECTED = new Vector3f(), VIEW = new Vector3f(), LOCAL = new Vector3f();
    private static final Vector3f RIGHT = new Vector3f(), UP = new Vector3f(), FACING = new Vector3f();
    private static final double[] SCREEN_A = new double[3], SCREEN_B = new double[3];
    private static final float[] TINT = new float[3];
    private static final float[][] CORNERS = {{-1, -1, 0, 1}, {1, -1, 1, 1}, {1, 1, 1, 0}, {-1, 1, 0, 0}};

    private static final int NONE_YET = 0, NO_CELL = 1, DRAWN = 2;
    private static volatile int lastState = NONE_YET;
    private static int lastCells, lastRodX, lastRodY, lastBobX, lastBobY;
    private static float lastPointX, lastPointY, lastPointZ;

    public static void draw(float x, float y, float z, double hx, double hy, double hz, int light, float tautNow, PoseStack.Pose pose, VertexConsumer out) {
        float taut = Mth.clamp(tautNow, 0.0F, 1.0F);
        Minecraft mc = Minecraft.getInstance();
        Camera camera = ClientCompat.mainCamera(mc.gameRenderer);
        Vec3 cam = camera.position();
        Quaternionf rot = ROT.set(camera.rotation());
        Quaternionf inv = INV.set(rot).conjugate();
        int w = Math.max(1, mc.getWindow().getWidth()), h = Math.max(1, mc.getWindow().getHeight());
        double tanHalf = Math.tan(Math.toRadians(camera.getFov()) / 2), aspect = (double) w / h;

        Vector3f p = CURVE;
        double screenLen = 0;
        double[] s = SCREEN_A, prev = SCREEN_B;
        boolean prevOn = false;
        for (int i = 0; i <= 16; i++) {
            at(x, y, z, 1 - i / 16.0F, taut, p);
            boolean on = project(p, hx, hy, hz, cam, inv, tanHalf, aspect, w, h, s);
            if (on && prevOn && (onScreen(s, w, h) || onScreen(prev, w, h))) {
                screenLen += Math.min(w + h, Math.hypot(s[0] - prev[0], s[1] - prev[1]));
            }
            double[] swap = prev;
            prev = s;
            s = swap;
            prevOn = on;
        }
        int samples = (int) Math.max(16, Math.min(4000, screenLen / (CELL_PX * 0.5)));
        cellCount = 0;
        int gw = (int) Math.ceil(w / CELL_PX), gh = (int) Math.ceil(h / CELL_PX);
        int lastX = Integer.MIN_VALUE, lastY = Integer.MIN_VALUE;
        for (int i = 0; i <= samples && cellCount < MAX_CELLS; i++) {
            at(x, y, z, 1 - (float) i / samples, taut, p);
            if (!project(p, hx, hy, hz, cam, inv, tanHalf, aspect, w, h, s)) {
                continue;
            }
            if (Math.abs(s[0]) > 1e6 || Math.abs(s[1]) > 1e6) {
                lastX = Integer.MIN_VALUE;
                continue;
            }
            int cx = (int) Math.floor(s[0] / CELL_PX), cy = (int) Math.floor(s[1] / CELL_PX);
            if (lastX == Integer.MIN_VALUE) {
                add(cx, cy, s[2], gw, gh);
            } else if ((cx != lastX || cy != lastY) && (inGrid(cx, cy, gw, gh) || inGrid(lastX, lastY, gw, gh))
                && Math.max(Math.abs(cx - lastX), Math.abs(cy - lastY)) <= 2 * (gw + gh)) {
                int dx = Math.abs(cx - lastX), dy = -Math.abs(cy - lastY), sx = lastX < cx ? 1 : -1, sy = lastY < cy ? 1 : -1, err = dx + dy;
                int ax = lastX, ay = lastY;
                while (ax != cx || ay != cy) {
                    int e2 = 2 * err;
                    if (e2 >= dy) {
                        err += dy;
                        ax += sx;
                    }
                    if (e2 <= dx) {
                        err += dx;
                        ay += sy;
                    }
                    add(ax, ay, s[2], gw, gh);
                }
            }
            lastX = cx;
            lastY = cy;
        }

        float[] tint = lightTint(light);
        Vector3f right = RIGHT.set(1, 0, 0).rotate(rot), up = UP.set(0, 1, 0).rotate(rot), facing = FACING.set(0, 0, 1).rotate(rot);
        int n = cellCount;
        int run = 0, gap = 0;
        for (int k = 0; k < n; k++) {
            int a = Math.max(0, k - 1), b = Math.min(n - 1, k + 1);
            int dx = Math.abs(cellX[b] - cellX[a]), dy = Math.abs(cellY[b] - cellY[a]);
            int maxRun = dy > 2 * dx ? RUN_STEEP : dy * 2 > dx ? RUN_MID : RUN_FLAT;
            float r = unit(k, 0x5bd1e995);
            boolean leave = gap > 0 ? gap < MAX_GAP && r < GAP_EXTEND : k >= SOLID_START && (run >= maxRun || r < GAP_START);
            if (leave) {
                gap++;
                run = 0;
                continue;
            }
            gap = 0;
            run++;
            float bright = DIM_MIN + (1 - DIM_MIN) * unit(k, 0x27d4eb2d);
            float m = (1 - bright) / (1 - DIM_MIN);
            int colour = argb(bright * Mth.lerp(m, 1, GREY_BLUE_R) * tint[0], bright * Mth.lerp(m, 1, GREY_BLUE_G) * tint[1], bright * tint[2]);
            double depth = cellDepth[k];
            double sx = (cellX[k] + 0.5) * CELL_PX, sy = (cellY[k] + 0.5) * CELL_PX;
            double ndcX = sx / w * 2 - 1, ndcY = 1 - sy / h * 2;
            Vector3f view = VIEW.set((float) (ndcX * tanHalf * aspect * depth), (float) (ndcY * tanHalf * depth), (float) -depth);
            view.rotate(rot);
            Vector3f local = LOCAL.set((float) (cam.x + view.x - hx), (float) (cam.y + view.y - hy), (float) (cam.z + view.z - hz));
            float half = (float) (CELL_PX * tanHalf * depth / h);
            quad(out, pose, local, right, up, facing, half, colour);
        }
        if (n > 0) {
            lastCells = n;
            lastRodX = cellX[0];
            lastRodY = cellY[0];
            lastBobX = cellX[n - 1];
            lastBobY = cellY[n - 1];
            lastPointX = x;
            lastPointY = y;
            lastPointZ = z;
            lastState = DRAWN;
        } else {
            lastState = NO_CELL;
        }
    }

    public static String lastDrawn() {
        return switch (lastState) {
            case DRAWN -> String.format(Locale.ROOT, "line %d cells, rod end at (%.0f, %.0f) px, bobber end at (%.0f, %.0f) px, rod point from the bobber (%.2f, %.2f, %.2f)",
                lastCells, lastRodX * CELL_PX, lastRodY * CELL_PX, lastBobX * CELL_PX, lastBobY * CELL_PX, lastPointX, lastPointY, lastPointZ);
            case NO_CELL -> "line: no cell on screen";
            default -> "no line drawn yet";
        };
    }

    private static float unit(int k, int salt) {
        int x = k * 0x9E3779B1 + salt;
        x ^= x >>> 16;
        x *= 0x85EBCA6B;
        x ^= x >>> 13;
        x *= 0xC2B2AE35;
        x ^= x >>> 16;
        return (x >>> 8) / (float) (1 << 24);
    }

    private static float[] lightTint(int packed) {
        Minecraft mc = Minecraft.getInstance();
        int block = (packed >>> 4) & 15, sky = (packed >>> 20) & 15;
        int darken = mc.level != null ? mc.level.getSkyDarken() : 0;
        float dark = 1 - Math.max(block, Math.max(0, sky - darken)) / 15.0F;
        float dim = Mth.lerp(dark, 1, DARK_DIM);
        TINT[0] = dim * (1 - DARK_COOL_R * dark);
        TINT[1] = dim * (1 - DARK_COOL_G * dark);
        TINT[2] = dim;
        return TINT;
    }

    private static int argb(float r, float g, float b) {
        return ALPHA << 24 | channel(r) << 16 | channel(g) << 8 | channel(b);
    }

    private static int channel(float v) {
        return Mth.clamp(Math.round(v * 255), 0, 255);
    }

    private static void add(int cx, int cy, double depth, int gw, int gh) {
        if (!inGrid(cx, cy, gw, gh)) {
            return;
        }
        int n = cellCount;
        if (n >= 2 && Math.abs(cellX[n - 2] - cx) <= 1 && Math.abs(cellY[n - 2] - cy) <= 1) {
            n--;
            cellCount = n;
        }
        if (n > 0 && cellX[n - 1] == cx && cellY[n - 1] == cy) {
            return;
        }
        if (n == cellX.length) {
            cellX = Arrays.copyOf(cellX, n * 2);
            cellY = Arrays.copyOf(cellY, n * 2);
            cellDepth = Arrays.copyOf(cellDepth, n * 2);
        }
        cellX[n] = cx;
        cellY[n] = cy;
        cellDepth[n] = depth;
        cellCount = n + 1;
    }

    private static boolean inGrid(int cx, int cy, int gw, int gh) {
        return cx >= -1 && cy >= -1 && cx <= gw && cy <= gh;
    }

    private static boolean onScreen(double[] s, int w, int h) {
        return s[0] >= -CELL_PX && s[1] >= -CELL_PX && s[0] <= w + CELL_PX && s[1] <= h + CELL_PX;
    }

    private static boolean project(Vector3f p, double hx, double hy, double hz, Vec3 cam, Quaternionf inv, double tanHalf, double aspect,
                                   int w, int h, double[] out) {
        Vector3f v = PROJECTED.set((float) (hx + p.x - cam.x), (float) (hy + p.y - cam.y), (float) (hz + p.z - cam.z)).rotate(inv);
        double depth = -v.z;
        if (depth < NEAR) {
            return false;
        }
        double ndcX = v.x / depth / (tanHalf * aspect), ndcY = v.y / depth / tanHalf;
        out[0] = (ndcX + 1) / 2 * w;
        out[1] = (1 - ndcY) / 2 * h;
        out[2] = depth;
        return true;
    }

    private static void quad(VertexConsumer out, PoseStack.Pose pose, Vector3f c, Vector3f right, Vector3f up, Vector3f facing, float h, int colour) {
        for (float[] k : CORNERS) {
            float px = c.x + (right.x * k[0] + up.x * k[1]) * h, py = c.y + (right.y * k[0] + up.y * k[1]) * h, pz = c.z + (right.z * k[0] + up.z * k[1]) * h;
            out.addVertex(pose, px, py, pz).setColor(colour).setUv(k[2], k[3]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT)
                .setNormal(pose, facing.x, facing.y, facing.z);
        }
    }
}
