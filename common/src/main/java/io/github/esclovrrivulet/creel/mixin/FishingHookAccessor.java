package io.github.esclovrrivulet.creel.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(FishingHook.class)
public interface FishingHookAccessor {
    @Invoker("setHookedEntity")
    void creel$setHookedEntity(Entity entity);

    @Accessor("luck")
    int creel$luck();

    @Accessor("lureSpeed")
    int creel$lureSpeed();

    @Accessor("nibble")
    void creel$setNibble(int ticks);
}
