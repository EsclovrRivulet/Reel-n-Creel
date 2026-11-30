package io.github.esclovrrivulet.creel.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import io.github.esclovrrivulet.creel.fishing.CastingRodItem;
import io.github.esclovrrivulet.creel.fishing.RodTable;

public final class RodAnim {
    private RodAnim() {}

    public static final float CHARGE_TICKS = 20;
    public static final float CHARGE_DEGREES = 28;
    public static final float DROP_PX = 1.5F;
    public static final float WHIP_DEGREES = 22;
    public static final float WHIP_OUT_TICKS = 1.5F;
    public static final float SETTLE_TICKS = 6;
    public static final float CAST_SWING_TICKS = 10;
    public static final float RAISE_DEGREES = 6;
    public static final float RAISE_PX = 0.5F;
    public static final float RAISE_TICKS = 6;
    public static final float ARM_DRAW_DEGREES = 110;

    public static float restTilt(RodTable.Rod rod) {
        return switch (rod.id()) {
            case "trout_rod", "salmon_rod", "mariner_rod" -> -15.0F;
            case "surf_rod" -> -16.5F;
            case "big_game_rod" -> -6.0F;
            default -> 0.0F;
        };
    }

    private static final class State {
        boolean charging;
        double releasedAt = -1;
        float releasedCharge;
        float raise;
        double raisedAt = -1;
        boolean inUse;
        int useTicks;
        boolean windUse;
    }

    private static State state(Player player) {
        RodHolder h = (RodHolder) player;
        State s = (State) h.creel$animState();
        if (s == null) {
            s = new State();
            h.creel$setAnimState(s);
        }
        return s;
    }

    private static InteractionHand hand(Player player, ItemDisplayContext context) {
        HumanoidArm arm = context.leftHand() ? HumanoidArm.LEFT : HumanoidArm.RIGHT;
        return arm == player.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
    }

    private static boolean using(Player player, InteractionHand hand) {
        return player.isUsingItem() && player.getUsedItemHand() == hand && player.getUseItem().getItem() instanceof CastingRodItem;
    }

    public static boolean charging(Player player) {
        State s = state(player);
        boolean use = player.isUsingItem() && player.getUseItem().getItem() instanceof CastingRodItem;
        int ticks = player.getTicksUsingItem();
        if (use && (!s.inUse || ticks < s.useTicks)) {
            s.windUse = player.fishing != null;
        }
        s.inUse = use;
        s.useTicks = ticks;
        return use && player.fishing == null && !s.windUse;
    }

    public static float ease(float c) {
        c = Mth.clamp(c, 0, 1);
        return 1 - (1 - c) * (1 - c);
    }

    public static float armEase(float c) {
        c = Mth.clamp(c, 0, 1);
        return c * c * (3 - 2 * c);
    }

    private static double now(Minecraft mc) {
        return mc.level.getGameTime() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
    }

    public static boolean justCast() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return false;
        }
        State s = (State) ((RodHolder) mc.player).creel$animState();
        if (s == null || s.releasedAt < 0) {
            return false;
        }
        double since = now(mc) - s.releasedAt;
        return since >= 0 && since < CAST_SWING_TICKS;
    }

    public static void apply(int playerId, RodTable.Rod rod, ItemDisplayContext context, PoseStack.Pose pose) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || context == null || rod == null) {
            return;
        }
        Entity e = mc.level.getEntity(playerId);
        if (!(e instanceof Player player)) {
            return;
        }
        float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        double now = now(mc);
        InteractionHand hand = hand(player, context);
        State s = state(player);
        boolean use = using(player, hand);
        boolean lineOut = player.fishing != null;
        boolean charge = charging(player) && use;

        double dt = s.raisedAt < 0 ? 0 : Mth.clamp(now - s.raisedAt, 0, RAISE_TICKS);
        s.raisedAt = now;
        boolean fishOn = lineOut && player.fishing.getHookedIn() instanceof AbstractFish;
        float target = use && lineOut && !fishOn ? 1 : 0;
        float step = (float) (dt / RAISE_TICKS);
        s.raise = s.raise < target ? Math.min(target, s.raise + step) : Math.max(target, s.raise - step);
        float raised = armEase(s.raise);

        float degrees = RAISE_DEGREES * raised, rise = RAISE_PX * raised;
        boolean tilt = false;
        if (charge) {
            float c = Mth.clamp((player.getTicksUsingItem() + pt) / CHARGE_TICKS, 0, 1);
            s.charging = true;
            s.releasedCharge = c;
            float eased = ease(c);
            degrees = CHARGE_DEGREES * eased;
            rise = -DROP_PX * eased;
            tilt = true;
        } else {
            if (s.charging) {
                s.charging = false;
                s.releasedAt = now;
            }
            double since = s.releasedAt < 0 ? Double.MAX_VALUE : now - s.releasedAt;
            if (since < 0) {
                since = Double.MAX_VALUE;
            }
            if (since < SETTLE_TICKS) {
                float fromEase = ease(s.releasedCharge);
                float past = -WHIP_DEGREES * Math.max(0.35F, s.releasedCharge);
                if (since < WHIP_OUT_TICKS) {
                    float t = (float) (since / WHIP_OUT_TICKS);
                    degrees += Mth.lerp(t, CHARGE_DEGREES * fromEase, past);
                    rise += -DROP_PX * fromEase * (1 - t);
                } else {
                    float t = (float) ((since - WHIP_OUT_TICKS) / (SETTLE_TICKS - WHIP_OUT_TICKS));
                    degrees += past * (1 - t * t * (3 - 2 * t));
                }
                tilt = true;
            }
        }
        if (!context.firstPerson()) {
            if (tilt) {
                return;
            }
        } else {
            degrees += restTilt(rod);
        }
        if (degrees == 0 && rise == 0) {
            return;
        }
        float gx = rod.gripX() / 16.0F, gy = rod.gripY() / 16.0F, gz = rod.gripZ() / 16.0F;
        pose.pose().translate(gx, gy + rise / 16.0F, gz).rotateZ(degrees * Mth.DEG_TO_RAD).translate(-gx, -gy, -gz);
        pose.normal().rotateZ(degrees * Mth.DEG_TO_RAD);
    }
}
