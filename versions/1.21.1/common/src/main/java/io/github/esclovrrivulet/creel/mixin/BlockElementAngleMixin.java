package io.github.esclovrrivulet.creel.mixin;

import com.google.gson.JsonObject;
import net.minecraft.util.GsonHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.client.renderer.block.model.BlockElement$Deserializer")
public abstract class BlockElementAngleMixin {
    @Inject(method = "getAngle(Lcom/google/gson/JsonObject;)F", at = @At("HEAD"), cancellable = true, require = 0, expect = 0)
    private void creel$anyAngle(JsonObject rotation, CallbackInfoReturnable<Float> cir) {
        float angle = GsonHelper.getAsFloat(rotation, "angle");
        if (Float.isFinite(angle)) {
            cir.setReturnValue(angle);
        }
    }
}
