package io.github.esclovrrivulet.creel.fish;

import java.util.List;

public record SwimRig(float beat, float bodyYaw, List<Limb> limbs) {
    public record Limb(String part, char axis, float amp, float freq, float phase, boolean effort) {}
}
