package io.github.esclovrrivulet.creel.fabric.compat;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import io.github.esclovrrivulet.creel.fishing.CastingRodItem;

@Pseudo
@Mixin(targets = "punchy.config.PunchyConfig", remap = false)
public abstract class PunchyBlacklistMixin {
    @ModifyReturnValue(method = "isItemBlacklisted(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("RETURN"), require = 0, expect = 0)
    private static boolean creel$keepOffOurRods(boolean listed, ItemStack stack) {
        return listed || (stack != null && (stack.getItem() instanceof CastingRodItem || stack.is(Items.FISHING_ROD)));
    }
}
