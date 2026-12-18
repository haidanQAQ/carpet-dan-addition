package com.haidan.carpetdan;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.PrimedTnt;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Remembers how many TNT-equivalents a {@code /mergeTNT} primed TNT carries.
 *
 * <p>Kept outside of the entity (a weak map instead of a mixin field) so the addon does not need
 * to touch Carpet's or REMS' own merge counters. Counts are scoped to the currently running
 * server and released after the server finishes closing.</p>
 */
public final class MergedTntTracker {
    private static final Map<MinecraftServer, Map<PrimedTnt, Integer>> COUNTS = new WeakHashMap<>();

    private MergedTntTracker() {
    }

    private static Map<PrimedTnt, Integer> mapFor(PrimedTnt tnt, boolean create) {
        if (!(tnt.level() instanceof ServerLevel level)) {
            return null;
        }
        MinecraftServer server = level.getServer();
        if (server == null) {
            return null;
        }
        Map<PrimedTnt, Integer> map = COUNTS.get(server);
        if (map == null && create) {
            map = new WeakHashMap<>();
            COUNTS.put(server, map);
        }
        return map;
    }

    public static void set(PrimedTnt tnt, int count) {
        Map<PrimedTnt, Integer> map = mapFor(tnt, true);
        if (map != null) {
            map.put(tnt, count);
        }
    }

    public static int get(PrimedTnt tnt) {
        Map<PrimedTnt, Integer> map = mapFor(tnt, false);
        if (map == null) {
            return 1;
        }
        Integer count = map.get(tnt);
        return count == null ? 1 : count;
    }

    public static void remove(PrimedTnt tnt) {
        Map<PrimedTnt, Integer> map = mapFor(tnt, false);
        if (map != null) {
            map.remove(tnt);
        }
    }

    public static void clear(MinecraftServer server) {
        if (server != null) {
            COUNTS.remove(server);
        }
    }

    public static void clear() {
        COUNTS.clear();
    }
}
