package com.haidan.carpetdan;

import carpet.patches.EntityPlayerMPFake;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.TeamColor;

import java.util.Optional;

/**
 * fancyFakePlayerName: keeps fake players in a scoreboard team whose prefix colours their name in
 * tab/chat, and appends the team name to their actual player name at spawn time.
 *
 * <p>Behaviour ported from Carpet AMS Addition (fancyFakePlayerName); this is a fresh
 * implementation for Minecraft 26.3. The suffix itself is applied in
 * {@link com.haidan.carpetdan.mixin.PlayerCommandMixin}.</p>
 */
public final class FancyFakePlayerName {
    private static String managedTeam = null;

    private FancyFakePlayerName() {
    }

    /**
     * Called from {@link CarpetDanAdditionExtension#onTick}. Runs once per second, which is often
     * enough for a name formatting rule and keeps the rule change effective without a restart.
     */
    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) {
            return;
        }

        String teamName = CarpetDanSettings.fancyFakePlayerTeamName();
        boolean enabled = CarpetDanSettings.fancyFakePlayerNameEnabled();
        Scoreboard scoreboard = server.getScoreboard();

        if (!enabled) {
            if (managedTeam != null) {
                PlayerTeam stale = scoreboard.getPlayerTeam(managedTeam);
                if (stale != null) {
                    scoreboard.removePlayerTeam(stale);
                }
                managedTeam = null;
            }
            return;
        }

        if (!teamName.equals(managedTeam)) {
            if (managedTeam != null) {
                PlayerTeam stale = scoreboard.getPlayerTeam(managedTeam);
                if (stale != null) {
                    scoreboard.removePlayerTeam(stale);
                }
            }
            managedTeam = teamName;
        }

        PlayerTeam team = scoreboard.getPlayerTeam(teamName);
        if (team == null) {
            team = scoreboard.addPlayerTeam(teamName);
            team.setPlayerPrefix(Component.literal("[" + teamName + "] ").withStyle(ChatFormatting.BOLD));
            team.setColor(Optional.of(TeamColor.DARK_GREEN));
        }

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player instanceof EntityPlayerMPFake fake && !fake.isAShadow) {
                String name = player.getGameProfile().name();
                if (scoreboard.getPlayersTeam(name) != team) {
                    scoreboard.addPlayerToTeam(name, team);
                }
            }
        }
    }
}
