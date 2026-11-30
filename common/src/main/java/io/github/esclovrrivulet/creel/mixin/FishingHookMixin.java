package io.github.esclovrrivulet.creel.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import io.github.esclovrrivulet.creel.fishing.HookLevel;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import io.github.esclovrrivulet.creel.fishing.CastingHook;

@Mixin(FishingHook.class)
public abstract class FishingHookMixin implements HookLevel {
    @Shadow
    @Final
    private static EntityDataAccessor<Integer> DATA_HOOKED_ENTITY;

    @Unique
    private static final EntityDataAccessor<Byte> CREEL$LEVEL = SynchedEntityData.defineId(FishingHook.class, EntityDataSerializers.BYTE);

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void creel$defineLevel(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(CREEL$LEVEL, (byte) 0);
    }

    @Override
    public int creel$fishLevel() {
        return ((Entity) (Object) this).getEntityData().get(CREEL$LEVEL);
    }

    @Override
    public void creel$setFishLevel(int value) {
        ((Entity) (Object) this).getEntityData().set(CREEL$LEVEL, (byte) value);
    }

    @Shadow
    private Entity hookedIn;

    @Inject(method = "catchingFish", at = @At("HEAD"), cancellable = true)
    private void creel$ownBite(BlockPos pos, CallbackInfo ci) {
        if ((Object) this instanceof CastingHook hook) {
            hook.waitForBite(pos);
            ci.cancel();
        }
    }

    @Inject(method = "shouldStopFishing", at = @At("HEAD"), cancellable = true)
    private void creel$ownRod(Player player, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof CastingHook hook) {
            cir.setReturnValue(hook.stopFishing(player));
        }
    }

    @Inject(method = "onSyncedDataUpdated", at = @At("TAIL"))
    private void creel$rideTheFish(EntityDataAccessor<?> key, CallbackInfo ci) {
        if (DATA_HOOKED_ENTITY.equals(key)) {
            CastingHook.State.afterHookedChanged((FishingHook) (Object) this, this.hookedIn != null);
        }
    }
}
