package io.github.esclovrrivulet.creel.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ClampedItemPropertyFunction;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix4f;
import io.github.esclovrrivulet.creel.CreelMod;
import io.github.esclovrrivulet.creel.compat.ClientBridge;
import io.github.esclovrrivulet.creel.fishing.CastingRodItem;
import io.github.esclovrrivulet.creel.fishing.RodTable;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public final class HeldRodModels {
    private HeldRodModels() {}

    public static final ResourceLocation CAST = ResourceLocation.fromNamespaceAndPath(CreelMod.MOD_ID, "cast");
    public static final ResourceLocation BEND = ResourceLocation.fromNamespaceAndPath(CreelMod.MOD_ID, "rod_bend");
    public static final int BEND_OFFSET = 8, BEND_SPAN = 32;
    private static final List<Item> STICKS = List.of(Items.FISHING_ROD, Items.CARROT_ON_A_STICK, Items.WARPED_FUNGUS_ON_A_STICK);

    @FunctionalInterface
    public interface PropertySink {
        void register(Item item, ResourceLocation id, ClampedItemPropertyFunction function);
    }

    private static Function<ResourceLocation, BakedModel> lookup;
    private static Map<Item, ResourceLocation> roots;
    private static LivingEntity holder;

    private static RodTable.Rod rod;
    private static ItemDisplayContext context;
    private static int playerId, step;

    private static List<Item> items() {
        List<Item> out = new ArrayList<>(CreelMod.RODS.values());
        out.addAll(STICKS);
        return out;
    }

    private static ResourceLocation root(Item item) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        return ResourceLocation.fromNamespaceAndPath(CreelMod.MOD_ID, "item/held/" + id.getNamespace() + "/" + id.getPath());
    }

    public static List<ResourceLocation> rootModels() {
        return items().stream().map(HeldRodModels::root).toList();
    }

    public static void lookup(Function<ResourceLocation, BakedModel> find) {
        lookup = find;
    }

    public static void registerProperties(PropertySink sink) {
        ClampedItemPropertyFunction cast = (stack, level, entity, seed) -> cast(stack, entity);
        ClampedItemPropertyFunction bend = (stack, level, entity, seed) -> (RodFlex.step(stack, entity) + BEND_OFFSET) / (float) BEND_SPAN;
        for (Item item : CreelMod.RODS.values()) {
            sink.register(item, CAST, cast);
            sink.register(item, BEND, bend);
        }
        sink.register(Items.FISHING_ROD, CAST, cast);
    }

    private static float cast(ItemStack stack, LivingEntity entity) {
        return entity instanceof Player player && player.fishing != null
            && ClientBridge.heldByArm(player, ClientBridge.fishingArm(player)) == stack ? 1.0F : 0.0F;
    }

    public static void holder(LivingEntity entity) {
        holder = entity;
    }

    public static BakedModel held(BakedModel model, ItemStack stack, ItemDisplayContext ctx) {
        rod = null;
        if (lookup == null || stack.isEmpty() || ctx == ItemDisplayContext.GUI || ctx == ItemDisplayContext.GROUND || ctx == ItemDisplayContext.FIXED) {
            return model;
        }
        if (roots == null) {
            Map<Item, ResourceLocation> m = new IdentityHashMap<>();
            for (Item item : items()) {
                m.put(item, root(item));
            }
            roots = m;
        }
        ResourceLocation id = roots.get(stack.getItem());
        if (id == null) {
            return model;
        }
        Minecraft mc = Minecraft.getInstance();
        BakedModel root = lookup.apply(id);
        if (root == null || root == mc.getModelManager().getMissingModel()) {
            return model;
        }
        LivingEntity entity = holder;
        BakedModel chosen = root.getOverrides().resolve(root, stack, mc.level, entity, 0);
        mark(stack, ctx, entity);
        return chosen != null ? chosen : root;
    }

    private static void mark(ItemStack stack, ItemDisplayContext ctx, LivingEntity entity) {
        boolean hand = ctx == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND || ctx == ItemDisplayContext.FIRST_PERSON_LEFT_HAND
            || ctx == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND || ctx == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
        if (!hand || !(entity instanceof Player player)) {
            return;
        }
        if (stack.getItem() instanceof CastingRodItem item) {
            rod = item.rod();
            step = RodFlex.drawn(player, stack);
        } else if (stack.is(Items.FISHING_ROD)) {
            rod = StickRodTable.FISHING_ROD;
            step = 0;
        } else {
            return;
        }
        context = ctx;
        playerId = player.getId();
    }

    public static void animate(PoseStack.Pose pose) {
        if (rod != null && rod != StickRodTable.FISHING_ROD) {
            RodAnim.apply(playerId, rod, context, pose);
        }
    }

    public static void capture(Matrix4f pose) {
        if (rod != null) {
            RodPose.capture(playerId, rod, context, pose, step);
            rod = null;
        }
    }
}
