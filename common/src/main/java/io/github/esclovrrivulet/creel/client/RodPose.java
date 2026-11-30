package io.github.esclovrrivulet.creel.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import io.github.esclovrrivulet.creel.fishing.RodTable;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

public final class RodPose {
    private RodPose() {}

    public static final long FRESH_NANOS = 250_000_000L;

    private static final class Captured {
        final boolean firstPerson;
        RodTable.Rod rod;
        final Vector3f view = new Vector3f();
        final Matrix4f hand = new Matrix4f();
        double fromX, fromY, fromZ;
        long nanos;

        Captured(boolean firstPerson) {
            this.firstPerson = firstPerson;
        }
    }

    private static final Map<ItemDisplayContext, Captured> LOCAL = new EnumMap<>(ItemDisplayContext.class);

    private static final Vector3f TIP = new Vector3f(), TIP_VIEW = new Vector3f();
    private static final Matrix4f THIRD = new Matrix4f(), BOB_INV = new Matrix4f(), VIEW_INV = new Matrix4f();

    private static final Matrix4f HAND_BASE_INV = new Matrix4f(), ENTITY_BASE_INV = new Matrix4f();
    private static boolean handBaseSet, entityBaseSet;
    private static double entityX, entityY, entityZ;

    private static volatile int lastStep;

    private static double handFov(Minecraft mc) {
        float hud = RodView.hudFov(mc);
        return hud > 0 ? hud : RodLine.HAND_FOV;
    }

    public static void handBase(Matrix4f base) {
        handBaseSet = base != null && invertInto(base, HAND_BASE_INV);
    }

    public static void entityBase(int entityId, Matrix4f base, double x, double y, double z) {
        Player player = Minecraft.getInstance().player;
        if (player == null || entityId != player.getId()) {
            return;
        }
        entityBaseSet = invertInto(base, ENTITY_BASE_INV);
        entityX = x;
        entityY = y;
        entityZ = z;
    }

    public static void entityBaseEnd(int entityId) {
        Player player = Minecraft.getInstance().player;
        if (player != null && entityId == player.getId()) {
            entityBaseSet = false;
        }
    }

    private static boolean invertInto(Matrix4f m, Matrix4f out) {
        float det = m.determinant();
        if (!Float.isFinite(det) || Math.abs(det) < 1e-12F) {
            return false;
        }
        m.invert(out);
        return true;
    }

    public static void capture(int playerId, RodTable.Rod rod, ItemDisplayContext context, Matrix4f pose, int step) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || playerId != player.getId() || context == null) {
            return;
        }
        lastStep = step;
        Vector3f tip = TIP.set(rod.flexTip(step, 0) / 16.0F, rod.flexTip(step, 1) / 16.0F, rod.flexTip(step, 2) / 16.0F);
        if (context.firstPerson()) {
            if (!handBaseSet) {
                return;
            }
            Captured c = slot(context, true);
            c.hand.set(HAND_BASE_INV).mul(pose);
            c.hand.transformPosition(c.view.set(tip));
            c.rod = rod;
            c.nanos = System.nanoTime();
        } else {
            if (!entityBaseSet) {
                return;
            }
            Vector3f p = THIRD.set(ENTITY_BASE_INV).mul(pose).transformPosition(tip);
            Captured c = slot(context, false);
            c.fromX = p.x() - entityX;
            c.fromY = p.y() - entityY;
            c.fromZ = p.z() - entityZ;
            c.rod = rod;
            c.nanos = System.nanoTime();
        }
    }

    private static Captured slot(ItemDisplayContext context, boolean firstPerson) {
        Captured c = LOCAL.get(context);
        if (c == null) {
            c = new Captured(firstPerson);
            LOCAL.put(context, c);
        }
        return c;
    }

    public static String debugText() {
        Minecraft mc = Minecraft.getInstance();
        boolean cam = RodView.known(mc);
        StringBuilder sb = new StringBuilder();
        if (mc.player != null) {
            sb.append(RodFlex.debugText(mc.player)).append(", last drawn step ").append(lastStep).append("; ");
        }
        long now = System.nanoTime();
        for (ItemDisplayContext ctx : new ItemDisplayContext[] {ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, ItemDisplayContext.FIRST_PERSON_LEFT_HAND,
                ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, ItemDisplayContext.THIRD_PERSON_LEFT_HAND}) {
            Captured c = LOCAL.get(ctx);
            sb.append(sb.isEmpty() ? "" : "; ").append(ctx.getSerializedName()).append(": ");
            if (c == null) {
                sb.append("never captured");
                continue;
            }
            long ms = (now - c.nanos) / 1_000_000L;
            sb.append(c.rod.id()).append(" captured ").append(ms).append(" ms ago").append(ms * 1_000_000L > FRESH_NANOS ? " (stale, not used)" : " (used)");
            if (!c.firstPerson) {
                sb.append(String.format(Locale.ROOT, ", tip from the player's feet x %.2f y %.2f z %.2f", c.fromX, c.fromY, c.fromZ));
            }
            if (c.firstPerson && cam && c.view.z() < 0) {
                double t = Math.tan(Math.toRadians(handFov(mc)) / 2);
                double aspect = mc.getWindow().getHeight() > 0 ? (double) mc.getWindow().getWidth() / mc.getWindow().getHeight() : 1;
                Vector3f v = new Vector3f(c.view);
                Matrix4f bob = RodView.bob(mc);
                if (bob != null) {
                    bob.transformPosition(v);
                }
                sb.append(String.format(Locale.ROOT, ", tip on screen x %.3f y %.3f", v.x() / -v.z() / t / aspect, v.y() / -v.z() / t));
            }
            if (c.firstPerson && cam) {
                double t = Math.tan(Math.toRadians(handFov(mc)) / 2);
                Vector3f v = c.hand.transformPosition(new Vector3f(c.rod.tipX() / 16.0F, c.rod.tipY() / 16.0F, c.rod.tipZ() / 16.0F));
                sb.append(String.format(Locale.ROOT, ", unbobbed tip at 16:9 x %.3f y %.3f", v.x() / -v.z() / t / (16.0 / 9.0), v.y() / -v.z() / t));
                float gx = c.rod.gripX() / 16.0F, gy = c.rod.gripY() / 16.0F, gz = c.rod.gripZ() / 16.0F;
                for (float deg = 0; deg >= -45; deg -= 0.1F) {
                    Matrix4f m = new Matrix4f(c.hand).translate(gx, gy, gz).rotateZ(deg * (float) Math.PI / 180).translate(-gx, -gy, -gz);
                    Vector3f w = m.transformPosition(new Vector3f(c.rod.tipX() / 16.0F, c.rod.tipY() / 16.0F, c.rod.tipZ() / 16.0F));
                    if (w.y() / -w.z() / t <= 0.92) {
                        sb.append(String.format(Locale.ROOT, ", more tilt for y 0.92: %.1f deg", deg));
                        break;
                    }
                }
            }
        }
        return sb.toString();
    }

    public static Vec3 tip(Player player, RodTable.Rod rod, HumanoidArm arm, boolean firstPerson, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (player != mc.player) {
            return null;
        }
        boolean right = arm == HumanoidArm.RIGHT;
        ItemDisplayContext context = firstPerson ? (right ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND)
            : (right ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND : ItemDisplayContext.THIRD_PERSON_LEFT_HAND);
        Captured c = LOCAL.get(context);
        if (c == null || c.rod != rod || System.nanoTime() - c.nanos > FRESH_NANOS) {
            return null;
        }
        if (!firstPerson) {
            return player.getPosition(partialTick).add(c.fromX, c.fromY, c.fromZ);
        }
        Matrix4fc viewRotation = RodView.viewRotation(mc);
        Vec3 camPos = RodView.position(mc);
        if (viewRotation == null || camPos == null) {
            return null;
        }
        double k = Math.tan(Math.toRadians(RodView.fov(mc)) / 2) / Math.tan(Math.toRadians(handFov(mc)) / 2);
        Vector3f v = TIP_VIEW.set(c.view);
        Matrix4f bob = RodView.bob(mc);
        if (bob != null) {
            bob.transformPosition(v);
        }
        v.set((float) (v.x() * k), (float) (v.y() * k), v.z());
        if (bob != null) {
            bob.invert(BOB_INV).transformPosition(v);
        }
        VIEW_INV.set(viewRotation).invert().transformPosition(v);
        return camPos.add(v.x(), v.y(), v.z());
    }
}
