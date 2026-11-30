package io.github.esclovrrivulet.creel.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import io.github.esclovrrivulet.creel.fishing.CastingRodItem;

public final class RodDebug {
    private RodDebug() {}

    private static final Logger LOG = LoggerFactory.getLogger("creel");
    private static final int STAGE_KEEP = 50;
    private static boolean on, stageOn;
    private static int ticks, stageTicks;
    private static String lastStage = "";

    public static final String LINE_COMMAND = "creelline", STAGE_COMMAND = "creelstage";

    public static Component toggleLine() {
        on = !on;
        return Component.literal("Reel n Creel line debug " + (on ? "on: once a second while a rod of ours is held" : "off"));
    }

    public static Component toggleStage() {
        stageOn = !stageOn;
        lastStage = "";
        return Component.literal("Reel n Creel stage read-out " + (stageOn ? "on: the rod's drawn stage in the action bar" : "off"));
    }

    public static void onEndClientTick(Minecraft mc) {
        if (stageOn) {
            stage(mc);
        }
        if (!on || ++ticks < 20) {
            return;
        }
        ticks = 0;
        Player player = mc.player;
        if (player == null || !(player.getMainHandItem().getItem() instanceof CastingRodItem || player.getOffhandItem().getItem() instanceof CastingRodItem)) {
            return;
        }
        String text = "creel line: " + (mc.options.getCameraType().isFirstPerson() ? "first person" : "third person") + "; " + RodPose.debugText() + "; " + RodLine.lastDrawn();
        LOG.info(text);
        player.sendSystemMessage(Component.literal(text));
    }

    private static void stage(Minecraft mc) {
        Player player = mc.player;
        if (player == null) {
            return;
        }
        String text = RodFlex.stageText(player);
        if (text.equals(lastStage) && ++stageTicks < STAGE_KEEP) {
            return;
        }
        stageTicks = 0;
        lastStage = text;
        player.sendOverlayMessage(Component.literal(text));
    }
}
