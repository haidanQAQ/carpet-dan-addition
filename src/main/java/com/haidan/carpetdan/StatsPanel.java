package com.haidan.carpetdan;

import com.mojang.serialization.Codec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stat;
import net.minecraft.stats.Stats;
import net.minecraft.stats.StatsCounter;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeSet;

/** One instance per real player, never shared between saves. */
public final class StatsPanel {
    public interface Access {
        StatsPanel carpetdan$stats();
    }

    public static StatsPanel of(ServerPlayer player) {
        return ((Access) player).carpetdan$stats();
    }

    enum Page { OVERVIEW, MINED, PLACED, KILLED }

    // Keep the ordering incrementally so a large mining history never needs sorting per frame.
    static final class Ranking {
        final Map<String, Long> counts = new HashMap<>();
        final TreeSet<String> order = new TreeSet<>(Comparator.<String>comparingLong(counts::get)
                .reversed().thenComparing(Comparator.naturalOrder()));
        long total;

        void add(String key, long delta) {
            if (delta == 0) return;
            long old = counts.getOrDefault(key, 0L);
            long value = Math.max(0, old + delta);
            if (old > 0) order.remove(key);
            total += value - old;
            if (value > 0) {
                counts.put(key, value);
                order.add(key);
            } else {
                counts.remove(key);
            }
        }

        void clear() {
            order.clear();
            counts.clear();
            total = 0;
        }
    }

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final Codec<Map<String, Long>> ADJUSTMENTS = Codec.unboundedMap(Codec.STRING, Codec.LONG);
    private static final Page[] PAGES = Page.values();

    final Ranking mined = new Ranking();
    final Ranking placed = new Ranking();
    final Ranking killed = new Ranking();
    private final Map<String, Long> placementCorrections = new HashMap<>();
    private final StatsSidebar sidebar = new StatsSidebar();
    String title = "";
    Page page = Page.OVERVIEW;
    private boolean visible;
    private int interval, remaining;
    private boolean initialized, dirty = true;
    // Session state only. A client may have lost the objective even when visible is still true.
    private boolean rebuildSidebar;
    private long day, nextMidnight;
    long todayMined, todayBedrock, todayPlaced, todayTime;

    void show(Page next) {
        visible = true;
        page = next;
        interval = remaining = 0;
        dirty = true;
    }

    void open() {
        show(Page.OVERVIEW);
        rebuildSidebar = true;
    }

    void hide() { visible = false; }
    void toggle() { if (visible) hide(); else show(Page.OVERVIEW); }
    void rename(String name) { title = name; dirty = true; }
    void refresh() { initialized = false; dirty = rebuildSidebar = true; }

    void roll(int ticks) {
        if (ticks > 0) show(Page.OVERVIEW);
        interval = remaining = ticks;
    }

    private void prepare(ServerPlayer player) {
        if (System.currentTimeMillis() >= nextMidnight) {
            LocalDate date = LocalDate.now(ZONE);
            nextMidnight = date.plusDays(1).atStartOfDay(ZONE).toInstant().toEpochMilli();
            if (day != date.toEpochDay()) {
                day = date.toEpochDay();
                todayMined = todayBedrock = todayPlaced = todayTime = 0;
                dirty = true;
            }
        }
        if (initialized) return;
        StatsCounter stats = player.getStats();
        mined.clear();
        placed.clear();
        killed.clear();
        for (var stat : Stats.BLOCK_MINED) {
            mined.add(stat.getValue().getDescriptionId(), stats.getValue(stat));
        }
        for (var stat : Stats.ENTITY_KILLED) {
            if (stat.getValue() != EntityTypes.PLAYER) {
                killed.add(stat.getValue().getDescriptionId(), stats.getValue(stat));
            }
        }
        for (var stat : Stats.ITEM_USED) {
            if (stat.getValue() instanceof BlockItem item) {
                placed.add(item.getBlock().getDescriptionId(), stats.getValue(stat));
            }
        }
        placementCorrections.forEach(placed::add);
        initialized = dirty = true;
    }

    // Vanilla records item uses, not placements. While enabled replace those increments with
    // successful PLACED_BLOCK events. Persist only the difference from the vanilla history.
    private void correct(String key, long delta) {
        if (placementCorrections.merge(key, delta, Long::sum) == 0) placementCorrections.remove(key);
    }

    public void placed(ServerPlayer player, Block block) {
        prepare(player);
        String key = block.getDescriptionId();
        correct(key, 1);
        placed.add(key, 1);
        todayPlaced++;
        dirty = true;
    }

    /** Called before the vanilla write, including for resets. */
    public void changing(ServerPlayer player, Stat<?> stat, long previous, long current) {
        long delta = current - previous;
        if (delta == 0) return;
        Object key = stat.getValue();
        if (stat.getType() == Stats.CUSTOM && Stats.PLAY_TIME.equals(key)) {
            prepare(player);
            long old = todayTime;
            todayTime = Math.max(0, todayTime + delta);
            if (previous / 1200 != current / 1200 || old / 1200 != todayTime / 1200) dirty = true;
        } else if (stat.getType() == Stats.BLOCK_MINED && key instanceof Block block) {
            prepare(player);
            mined.add(block.getDescriptionId(), delta);
            todayMined = Math.max(0, todayMined + delta);
            if (block == Blocks.BEDROCK) todayBedrock = Math.max(0, todayBedrock + delta);
            dirty = true;
        } else if (stat.getType() == Stats.ENTITY_KILLED && key instanceof EntityType<?> type
                && type != EntityTypes.PLAYER) {
            prepare(player);
            killed.add(type.getDescriptionId(), delta);
            dirty = true;
        } else if (stat.getType() == Stats.ITEM_USED && key instanceof BlockItem item) {
            prepare(player);
            correct(item.getBlock().getDescriptionId(), -delta);
        } else if (stat.getType() == Stats.CUSTOM && (Stats.MOB_KILLS.equals(key) || Stats.DEATHS.equals(key))) {
            dirty = true;
        }
    }

    public void update(ServerPlayer player, boolean tick) {
        if (!CarpetDanSettings.commandStats || !visible) {
            sidebar.close(player);
            if (!CarpetDanSettings.commandStats) initialized = false;
            return;
        }
        prepare(player);
        if (tick && interval > 0 && --remaining <= 0) {
            page = PAGES[(page.ordinal() + 1) % PAGES.length];
            remaining = interval;
            dirty = true;
        }
        // Defer the initial objective until the vanilla load acknowledgement (or its timeout).
        // If loading recurs on respawn, discard any cached rows before binding again.
        if (!player.connection.hasClientLoaded()) {
            rebuildSidebar = true;
            return;
        }
        if (rebuildSidebar) {
            sidebar.close(player);
            rebuildSidebar = false;
        }
        sidebar.update(player, this, dirty);
        dirty = false;
    }

    public void save(ValueOutput out) {
        out.putString("title", title);
        out.putString("page", page.name());
        out.putBoolean("visible", visible);
        out.putInt("interval", interval);
        out.putInt("remaining", remaining);
        out.putLong("day", day);
        out.putLong("mined", todayMined);
        out.putLong("bedrock", todayBedrock);
        out.putLong("placed", todayPlaced);
        out.putLong("time", todayTime);
        if (!placementCorrections.isEmpty()) out.store("adjustments", ADJUSTMENTS, placementCorrections);
    }

    public static StatsPanel load(ValueInput in) {
        StatsPanel panel = new StatsPanel();
        panel.title = in.getStringOr("title", "");
        for (Page candidate : PAGES) {
            if (candidate.name().equals(in.getStringOr("page", ""))) panel.page = candidate;
        }
        panel.visible = in.getBooleanOr("visible", false);
        panel.interval = Math.max(0, in.getIntOr("interval", 0));
        panel.remaining = Math.clamp(in.getIntOr("remaining", panel.interval), 0, panel.interval);
        panel.day = in.getLongOr("day", 0);
        panel.todayMined = in.getLongOr("mined", 0);
        panel.todayBedrock = in.getLongOr("bedrock", 0);
        panel.todayPlaced = in.getLongOr("placed", 0);
        panel.todayTime = in.getLongOr("time", 0);
        in.read("adjustments", ADJUSTMENTS).ifPresent(panel.placementCorrections::putAll);
        return panel;
    }
}
