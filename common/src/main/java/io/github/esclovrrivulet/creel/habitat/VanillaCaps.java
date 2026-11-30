package io.github.esclovrrivulet.creel.habitat;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.NaturalSpawner;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import io.github.esclovrrivulet.creel.CreelMod;

import java.io.Reader;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class VanillaCaps {
    private static final Logger LOG = LoggerFactory.getLogger("creel");
    private static final int CHUNKS_PER_PLAYER = 289;

    private static volatile Map<EntityType<?>, Integer> caps = Map.of();
    private static volatile Map<EntityType<?>, EntityType<?>> also = Map.of();

    record Data(Map<EntityType<?>, Integer> caps, Map<EntityType<?>, EntityType<?>> also) {}
    private static final Map<ServerLevel, Reference2IntOpenHashMap<EntityType<?>>> COUNTS = new IdentityHashMap<>();
    static int testChunks = -1;

    private VanillaCaps() {}

    public static Map<EntityType<?>, Integer> caps() {
        return caps;
    }

    public static int count(ServerLevel level, EntityType<?> type) {
        Reference2IntOpenHashMap<EntityType<?>> m = COUNTS.get(level);
        return m == null ? 0 : m.getInt(type);
    }

    public static int scaledCap(ServerLevel level, EntityType<?> type) {
        Integer cap = caps.get(type);
        if (cap == null) {
            return -1;
        }
        int chunks;
        if (testChunks >= 0) {
            chunks = testChunks;
        } else {
            NaturalSpawner.SpawnState state = level.getChunkSource().getLastSpawnState();
            chunks = state == null ? 0 : state.getSpawnableChunkCount();
        }
        return cap * chunks / CHUNKS_PER_PLAYER;
    }

    public static boolean allows(EntityType<?> type, ServerLevel level) {
        if (!caps.containsKey(type)) {
            return true;
        }
        return count(level, type) < scaledCap(level, type);
    }

    private static void add(Entity e, ServerLevel level, int d) {
        if (caps.isEmpty()) {
            return;
        }
        EntityType<?> t = caps.containsKey(e.getType()) ? e.getType() : also.get(e.getType());
        if (t != null) {
            Reference2IntOpenHashMap<EntityType<?>> m = COUNTS.computeIfAbsent(level, k -> new Reference2IntOpenHashMap<>());
            m.put(t, Math.max(0, m.getInt(t) + d));
        }
    }

    public static void onEntityLoad(Entity e, ServerLevel level) {
        add(e, level, 1);
    }

    public static void onEntityUnload(Entity e, ServerLevel level) {
        add(e, level, -1);
    }

    public static void clearCounts() {
        COUNTS.clear();
    }

    public static void recount(MinecraftServer server) {
        COUNTS.clear();
        if (caps.isEmpty()) {
            return;
        }
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity e : level.getAllEntities()) {
                add(e, level, 1);
            }
        }
    }

    private static Optional<EntityType<?>> type(String key) {
        Identifier id = Identifier.tryParse(key);
        return id == null ? Optional.empty() : BuiltInRegistries.ENTITY_TYPE.getOptional(id).map(t -> (EntityType<?>) t);
    }

    static Data parse(JsonObject json) {
        Map<EntityType<?>, Integer> out = new LinkedHashMap<>();
        Map<EntityType<?>, EntityType<?>> alsoOut = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> e : json.entrySet()) {
            if (e.getKey().startsWith("_")) {
                continue;
            }
            Optional<EntityType<?>> type = type(e.getKey());
            JsonObject o = e.getValue().isJsonObject() ? e.getValue().getAsJsonObject() : null;
            int cap = o == null ? e.getValue().getAsInt() : o.get("cap").getAsInt();
            if (type.isEmpty() || cap < 0) {
                LOG.warn("creel: vanilla_caps.json: skipped {} = {} (no such entity type, or a cap below 0)", e.getKey(), e.getValue());
                continue;
            }
            out.put(type.get(), cap);
            if (o != null && o.has("also")) {
                for (JsonElement m : o.getAsJsonArray("also")) {
                    Optional<EntityType<?>> member = type(m.getAsString());
                    if (member.isEmpty()) {
                        LOG.warn("creel: vanilla_caps.json: {} also counts {}, which is no entity type; skipped", e.getKey(), m);
                    } else {
                        alsoOut.put(member.get(), type.get());
                    }
                }
            }
        }
        return new Data(out, alsoOut);
    }

    public static final Identifier RELOAD_ID = Identifier.fromNamespaceAndPath(CreelMod.MOD_ID, "vanilla_caps");
    private static final Identifier FILE = Identifier.fromNamespaceAndPath(CreelMod.MOD_ID, "vanilla_caps.json");
    public static final PreparableReloadListener RELOADER = new SimplePreparableReloadListener<Data>() {
        @Override
        protected Data prepare(ResourceManager manager, ProfilerFiller profiler) {
            Optional<Resource> res = manager.getResource(FILE);
            if (res.isEmpty()) {
                return new Data(Map.of(), Map.of());
            }
            try (Reader r = res.get().openAsReader()) {
                return parse(JsonParser.parseReader(r).getAsJsonObject());
            } catch (Exception ex) {
                LOG.error("creel: bad data/creel/vanilla_caps.json, no vanilla caps: {}", ex.getMessage());
                return new Data(Map.of(), Map.of());
            }
        }

        @Override
        protected void apply(Data parsed, ResourceManager manager, ProfilerFiller profiler) {
            Map<EntityType<?>, Integer> data = parsed.caps();
            caps = Map.copyOf(data);
            also = Map.copyOf(parsed.also());
            LOG.info("creel: vanilla caps {}", data.isEmpty() ? "off" : data.entrySet().stream()
                .map(e -> EntityType.getKey(e.getKey()) + " " + e.getValue()).toList());
        }
    };
}
