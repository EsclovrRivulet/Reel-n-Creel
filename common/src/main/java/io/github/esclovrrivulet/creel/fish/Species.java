package io.github.esclovrrivulet.creel.fish;

public record Species(String id, String egg, float scale, float width, float height, float eyeHeight, float shadow, SwimRig rig, int parts,
                      boolean schools, float health, Tier tier, String group, String spawn) {
    public boolean breeds() {
        return !this.spawn.isEmpty() && this.tier != Tier.GIANT;
    }

    public String texture() {
        return "textures/entity/fish/" + this.id + ".png";
    }
}
