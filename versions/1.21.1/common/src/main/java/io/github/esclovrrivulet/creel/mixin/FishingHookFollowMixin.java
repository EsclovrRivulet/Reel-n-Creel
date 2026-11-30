package io.github.esclovrrivulet.creel.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import io.github.esclovrrivulet.creel.fishing.CastingRodItem;

@Mixin(FishingHook.class)
public abstract class FishingHookFollowMixin {
    @Unique
    private static final int CREEL$GLIDE = 3;
    @Unique
    private double creel$toX, creel$toY, creel$toZ;
    @Unique
    private int creel$steps;

    @Shadow
    public abstract Player getPlayerOwner();

    @Inject(method = "lerpTo", at = @At("HEAD"), require = 0, expect = 0)
    private void creel$serverPosition(double x, double y, double z, float yRot, float xRot, int steps, CallbackInfo ci) {
        Player player = this.getPlayerOwner();
        if (player != null && (player.getMainHandItem().getItem() instanceof CastingRodItem
            || player.getOffhandItem().getItem() instanceof CastingRodItem)) {
            this.creel$toX = x;
            this.creel$toY = y;
            this.creel$toZ = z;
            this.creel$steps = CREEL$GLIDE;
        }
    }

    @Inject(method = "tick", at = @At("TAIL"), require = 0, expect = 0)
    private void creel$glide(CallbackInfo ci) {
        if (this.creel$steps <= 0) {
            return;
        }
        Entity self = (Entity) (Object) this;
        if (self.getDeltaMovement().lengthSqr() > 0.0625) {
            return;
        }
        double f = 1.0 / this.creel$steps--;
        self.setPos(self.getX() + (this.creel$toX - self.getX()) * f, self.getY() + (this.creel$toY - self.getY()) * f,
            self.getZ() + (this.creel$toZ - self.getZ()) * f);
    }
}
