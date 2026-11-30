package io.github.esclovrrivulet.creel.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.FishingHookRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import io.github.esclovrrivulet.creel.fishing.BendStage;
import io.github.esclovrrivulet.creel.fishing.CastingRodItem;
import io.github.esclovrrivulet.creel.fishing.HookLevel;
import io.github.esclovrrivulet.creel.fishing.RodTable;

import java.util.Locale;

public final class RodFlex {
    private RodFlex() {}

    public static final float WHIP_BEND = 2.3F;
    public static final float RECOVER_TICKS = 9;
    public static final float EASE_CAST_TICKS = 0.4F;
    public static final boolean GLIDE_BETWEEN_STAGES = false;
    public static final float GLIDE_TICKS = 7;

    private static int level(Player player) {
        return HookLevel.level(player.fishing);
    }

    private static final class State {
        float bend;
        int step;
        double at = -1;
        boolean charging;
        double releasedAt = -1;
        float releasedCharge;
        float glideFrom, glideTo;
        double glideAt = -1;
    }

    private static State state(Player player) {
        RodHolder h = (RodHolder) player;
        State s = (State) h.creel$flexState();
        if (s == null) {
            s = new State();
            h.creel$setFlexState(s);
        }
        return s;
    }

    private static State peek(Player player) {
        return (State) ((RodHolder) player).creel$flexState();
    }

    private static boolean lineRodOrInUse(Player player, ItemStack stack) {
        return stack == player.getItemHeldByArm(RodLine.holdingArm(player)) || stack == player.getUseItem();
    }

    public static float step(ItemStack stack, ItemOwner owner) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || owner == null || !(owner.asLivingEntity() instanceof Player player) || !(stack.getItem() instanceof CastingRodItem)) {
            return 0;
        }
        if (!lineRodOrInUse(player, stack)) {
            return 0;
        }
        return update(mc, player);
    }

    public static int drawn(Player player, ItemStack stack) {
        State s = peek(player);
        if (s == null || !lineRodOrInUse(player, stack)) {
            return 0;
        }
        boolean cast = player.fishing != null && player.getItemHeldByArm(FishingHookRenderer.getHoldingArm(player)) == stack;
        return Math.min(s.step, cast ? RodTable.FLEX_MAX : RodTable.FLEX_LINE_IN_MAX);
    }

    private static int update(Minecraft mc, Player player) {
        State s = state(player);
        float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        double now = mc.level.getGameTime() + pt;
        boolean charging = RodAnim.charging(player);

        float target = 0;
        boolean cast = false;
        if (charging) {
            float c = Mth.clamp((player.getTicksUsingItem() + pt) / RodAnim.CHARGE_TICKS, 0, 1);
            s.charging = true;
            s.releasedCharge = c;
            target = 0;
            cast = true;
        } else {
            if (s.charging) {
                s.charging = false;
                s.releasedAt = now;
            }
            double since = s.releasedAt < 0 ? Double.MAX_VALUE : now - s.releasedAt;
            if (since < 0) {
                since = Double.MAX_VALUE;
            }
            if (since < RECOVER_TICKS) {
                float back = -WHIP_BEND * Math.max(0.35F, s.releasedCharge);
                if (since < RodAnim.WHIP_OUT_TICKS) {
                    target = Mth.lerp((float) (since / RodAnim.WHIP_OUT_TICKS), 0, back);
                } else {
                    float t = (float) ((since - RodAnim.WHIP_OUT_TICKS) / (RECOVER_TICKS - RodAnim.WHIP_OUT_TICKS));
                    target = back * (1 - t * t * (3 - 2 * t));
                }
                cast = true;
            } else {
                target = fishTarget(player);
            }
        }

        double dt = s.at < 0 ? 0 : Mth.clamp(now - s.at, 0, 20);
        s.at = now;
        if (cast) {
            float k = 1 - (float) Math.exp(-dt / EASE_CAST_TICKS);
            s.bend += (target - s.bend) * k;
            s.glideAt = -1;
        } else {
            if (s.glideAt < 0 || target != s.glideTo) {
                s.glideFrom = s.bend;
                s.glideTo = target;
                s.glideAt = now;
            }
            s.bend = BendStage.bend(s.glideFrom, s.glideTo, now - s.glideAt, GLIDE_BETWEEN_STAGES ? GLIDE_TICKS : 0);
        }
        s.step = BendStage.step(s.step, s.bend);
        return s.step;
    }

    private static float fishTarget(Player player) {
        if (player.fishing == null || !(player.fishing.getHookedIn() instanceof AbstractFish)) {
            return 0;
        }
        return BendStage.target(level(player), reeling(player));
    }

    public static boolean reeling(Player player) {
        return player.isUsingItem() && player.getUseItem().getItem() instanceof CastingRodItem;
    }

    public static String stageText(Player player) {
        State s = peek(player);
        ItemStack stack = player.getItemHeldByArm(RodLine.holdingArm(player));
        if (s == null || !(stack.getItem() instanceof CastingRodItem)) {
            return "no rod of ours drawn";
        }
        if (player.fishing == null || !(player.fishing.getHookedIn() instanceof AbstractFish)) {
            return "stage " + drawn(player, stack) + ": no fish on the line";
        }
        int level = Math.max(HookLevel.CALM, level(player));
        boolean reeling = reeling(player);
        String why = switch (level) {
            case HookLevel.TENSION -> "tension";
            case HookLevel.DANGER -> "danger";
            default -> "calm";
        };
        int drawn = drawn(player, stack);
        boolean gliding = Math.abs(s.bend - s.glideTo) > 0.02F;
        boolean cast = player.getItemHeldByArm(FishingHookRenderer.getHoldingArm(player)) == stack;
        int want = BendStage.target(level, reeling);
        return "stage " + drawn + " of " + RodTable.FLEX_MAX + ": " + why + ", " + (reeling ? "reeling" : "not reeling")
            + (gliding ? ", gliding to " + Math.round(s.glideTo) : "") + (cast ? "" : ", LINE-IN MODEL")
            + (!gliding && drawn != want ? ", NOT THE STAGE " + want : "");
    }

    public static String debugText(Player player) {
        State s = peek(player);
        return s == null ? "flex: none yet" : String.format(Locale.ROOT, "flex: bend %.2f, step %d, level %d, reeling %s",
            s.bend, s.step, level(player), reeling(player));
    }
}
