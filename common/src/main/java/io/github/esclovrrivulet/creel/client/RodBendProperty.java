package io.github.esclovrrivulet.creel.client;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperties;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import io.github.esclovrrivulet.creel.CreelMod;

import java.lang.reflect.Field;

public record RodBendProperty() implements RangeSelectItemModelProperty {
    private static final Logger LOG = LoggerFactory.getLogger("creel");
    public static final Identifier ID = Identifier.fromNamespaceAndPath(CreelMod.MOD_ID, "rod_bend");
    public static final MapCodec<RodBendProperty> MAP_CODEC = MapCodec.unit(new RodBendProperty());

    @Override
    public float get(ItemStack stack, ClientLevel level, ItemOwner owner, int seed) {
        return RodFlex.step(stack, owner);
    }

    @Override
    public MapCodec<RodBendProperty> type() {
        return MAP_CODEC;
    }

    @SuppressWarnings("unchecked")
    public static void register() {
        try {
            Field f = RangeSelectItemModelProperties.class.getDeclaredField("ID_MAPPER");
            f.setAccessible(true);
            ((ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends RangeSelectItemModelProperty>>) f.get(null)).put(ID, MAP_CODEC);
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOG.error("creel: cannot register the rods' bend property; the rods' held models will not load", e);
        }
    }
}
