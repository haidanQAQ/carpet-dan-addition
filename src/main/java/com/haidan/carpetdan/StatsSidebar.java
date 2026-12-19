package com.haidan.carpetdan;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.numbers.BlankFormat;
import net.minecraft.network.chat.numbers.FixedFormat;
import net.minecraft.network.protocol.game.ClientboundResetScorePacket;
import net.minecraft.network.protocol.game.ClientboundSetDisplayObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetScorePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.TeamColor;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

import java.text.NumberFormat;
import java.util.List;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import static net.minecraft.ChatFormatting.*;

/** A private client-side objective. No objectives, teams or entries are added to the world. */
final class StatsSidebar {
    private record Row(Component label, Component value) {}
    private static final Row RULE = new Row(Component.literal("━━━━━━━━━━━━━━━━━━━━━").withStyle(DARK_GRAY), Component.empty());
    private final NumberFormat numbers = NumberFormat.getIntegerInstance(Locale.US);
    private Objective objective;
    private DisplaySlot slot;
    private Objective underlying;
    private List<Row> previous = List.of();
    private boolean chinese;

    private static DisplaySlot slot(ServerPlayer player) {
        var team = player.getTeam();
        return team == null ? DisplaySlot.SIDEBAR : team.getColor().map(TeamColor::displaySlot).orElse(DisplaySlot.SIDEBAR);
    }

    private void restore(ServerPlayer player) {
        player.connection.send(new ClientboundSetDisplayObjectivePacket(slot,
                player.level().getScoreboard().getDisplayObjective(slot)));
    }

    void close(ServerPlayer player) {
        if (objective == null) return;
        restore(player);
        player.connection.send(new ClientboundSetObjectivePacket(objective, ClientboundSetObjectivePacket.METHOD_REMOVE));
        objective = underlying = null;
        slot = null;
        previous = List.of();
    }

    void update(ServerPlayer player, StatsPanel panel, boolean dirty) {
        DisplaySlot current = slot(player);
        Objective real = player.level().getScoreboard().getDisplayObjective(current);
        boolean bind = current != slot || real != underlying;
        if (current != slot && slot != null) restore(player);
        slot = current;
        underlying = real;
        if (objective == null || player.tickCount % 20 == 0) {
            boolean zh = player.clientInformation().language().startsWith("zh");
            dirty |= zh != chinese;
            chinese = zh;
        }
        if (dirty || objective == null) {
            String title = panel.title.isEmpty() ? (chinese ? "计分榜" : "Scoreboard") : panel.title;
            Component heading = Component.literal(title).withStyle(GOLD, BOLD);
            if (objective == null) {
                String id;
                do {
                    id = "dan_" + UUID.randomUUID().toString().substring(0, 12);
                } while (player.level().getScoreboard().getObjective(id) != null);
                objective = new Objective(new Scoreboard(), id, ObjectiveCriteria.DUMMY, heading,
                        ObjectiveCriteria.RenderType.INTEGER, false, BlankFormat.INSTANCE);
                player.connection.send(new ClientboundSetObjectivePacket(objective, ClientboundSetObjectivePacket.METHOD_ADD));
                bind = true;
            } else if (!objective.getDisplayName().equals(heading)) {
                objective.setDisplayName(heading);
                player.connection.send(new ClientboundSetObjectivePacket(objective, ClientboundSetObjectivePacket.METHOD_CHANGE));
            }
            List<Row> rows = render(player, panel);
            for (int i = 0; i < rows.size(); i++) {
                Row row = rows.get(i);
                if (i < previous.size() && previous.get(i).equals(row)) continue;
                player.connection.send(new ClientboundSetScorePacket("dan:" + i, objective.getName(), 15 - i,
                        Optional.of(row.label()), Optional.of(new FixedFormat(row.value()))));
            }
            for (int i = rows.size(); i < previous.size(); i++) {
                player.connection.send(new ClientboundResetScorePacket("dan:" + i, objective.getName()));
            }
            previous = rows;
        }
        if (bind) player.connection.send(new ClientboundSetDisplayObjectivePacket(slot, objective));
    }

    private Row entry(String zh, String en, String value, ChatFormatting color) {
        return new Row(Component.literal(chinese ? zh : en).withStyle(WHITE), Component.literal(value).withStyle(color));
    }

    private String duration(long ticks) {
        long minutes = ticks / 1200;
        return numbers.format(minutes / 60) + "h " + minutes % 60 + "m";
    }

    private List<Row> render(ServerPlayer player, StatsPanel p) {
        if (p.page == StatsPanel.Page.MINED) return ranking(p.mined, "挖掘排行", "Blocks mined");
        if (p.page == StatsPanel.Page.PLACED) return ranking(p.placed, "放置排行", "Blocks placed");
        if (p.page == StatsPanel.Page.KILLED) return ranking(p.killed, "生物击杀排行", "Mobs killed");
        var stats = player.getStats();
        return List.of(RULE,
                entry("⛏ 累计挖掘", "⛏ Mined", numbers.format(p.mined.total), AQUA),
                entry("▣ 累计放置", "▣ Placed", numbers.format(p.placed.total), AQUA),
                entry("◆ 手破基岩", "◆ Bedrock", numbers.format(stats.getValue(Stats.BLOCK_MINED, Blocks.BEDROCK)), LIGHT_PURPLE),
                entry("⚔ 生物击杀", "⚔ Mob kills", numbers.format(stats.getValue(Stats.CUSTOM, Stats.MOB_KILLS)), AQUA),
                entry("☠ 死亡次数", "☠ Deaths", numbers.format(stats.getValue(Stats.CUSTOM, Stats.DEATHS)), RED),
                entry("⌚ 游戏时长", "⌚ Play time", duration(stats.getValue(Stats.CUSTOM, Stats.PLAY_TIME)), AQUA),
                RULE,
                entry("⛏ 今日挖掘", "⛏ Mined today", numbers.format(p.todayMined), GREEN),
                entry("▣ 今日放置", "▣ Placed today", numbers.format(p.todayPlaced), GREEN),
                entry("◆ 今日基岩", "◆ Bedrock today", numbers.format(p.todayBedrock), GREEN),
                entry("⌚ 今日在线", "⌚ Time today", duration(p.todayTime), GREEN), RULE);
    }

    private List<Row> ranking(StatsPanel.Ranking ranking, String zh, String en) {
        List<Row> rows = new ArrayList<>();
        rows.add(new Row(Component.literal(chinese ? zh : en).withStyle(YELLOW), Component.empty()));
        rows.add(RULE);
        int rank = 0;
        for (String key : ranking.order) {
            if (rank == 10) break;
            rows.add(new Row(Component.literal(++rank + ". ").withStyle(GRAY)
                    .append(Component.translatable(key).withStyle(WHITE)),
                    Component.literal(numbers.format(ranking.counts.get(key))).withStyle(AQUA)));
        }
        if (rank == 0) rows.add(entry("暂无记录", "No entries yet", "", GRAY));
        rows.add(RULE);
        rows.add(entry("合计", "Total", numbers.format(ranking.total), GREEN));
        return rows;
    }
}
