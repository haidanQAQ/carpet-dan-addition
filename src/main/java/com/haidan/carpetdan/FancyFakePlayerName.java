package com.haidan.carpetdan;

import carpet.patches.EntityPlayerMPFake;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.Team;
import net.minecraft.world.scores.TeamColor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * fancyFakePlayerName: keeps fake players in a scoreboard team whose prefix colours their name in
 * tab/chat, and appends the team name to their actual player name at spawn time.
 *
 * <p>Ownership is tracked by the actual {@link PlayerTeam} object and the exact set of fake-player
 * names this mod added, never by the team name alone. Existing external teams are left untouched;
 * after a restart an existing team cannot be proven to belong to this mod and is therefore treated
 * as external.</p>
 */
public final class FancyFakePlayerName {
    private static final Logger LOGGER = LoggerFactory.getLogger("carpet-dan-addition/FancyFakePlayerName");
    private static final TeamColor TEAM_COLOR = TeamColor.DARK_GREEN;

    private static PlayerTeam managedTeam = null;
    private static ExpectedTeamState expectedTeamState = null;
    private static Scoreboard lastScoreboard = null;
    private static final Set<String> managedMembers = new HashSet<>();
    private static String blockedTeamName = null;
    private static String warnedConflictTeamName = null;

    private record ExpectedTeamState(Component displayName, Component playerPrefix, Component playerSuffix,
                                     boolean allowFriendlyFire, boolean seeFriendlyInvisibles,
                                     Team.Visibility nameTagVisibility, Team.Visibility deathMessageVisibility,
                                     Optional<TeamColor> color, Team.CollisionRule collisionRule) {
        private static ExpectedTeamState of(PlayerTeam team) {
            return new ExpectedTeamState(team.getDisplayName(), team.getPlayerPrefix(), team.getPlayerSuffix(),
                    team.isAllowFriendlyFire(), team.canSeeFriendlyInvisibles(), team.getNameTagVisibility(),
                    team.getDeathMessageVisibility(), team.getColor(), team.getCollisionRule());
        }
    }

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

        Scoreboard scoreboard = server.getScoreboard();
        if (lastScoreboard != scoreboard) {
            // A different server/scoreboard is active (new world or single-player world switch).
            // Never touch teams from the old scoreboard, and do not carry old conflict flags over.
            forgetOwnership();
            blockedTeamName = null;
            warnedConflictTeamName = null;
            lastScoreboard = scoreboard;
        }

        String teamName = CarpetDanSettings.fancyFakePlayerTeamName();
        boolean enabled = CarpetDanSettings.fancyFakePlayerNameEnabled();

        if (!enabled) {
            releaseOwnedTeam(scoreboard);
            blockedTeamName = null;
            warnedConflictTeamName = null;
            return;
        }

        if (blockedTeamName != null && !blockedTeamName.equals(teamName)) {
            blockedTeamName = null;
            warnedConflictTeamName = null;
        }

        if (managedTeam != null) {
            String oldTeamName = managedTeam.getName();
            PlayerTeam current = scoreboard.getPlayerTeam(oldTeamName);
            if (current != managedTeam) {
                LOGGER.warn("fancyFakePlayerName: managed team '{}' was removed or replaced outside this mod; leaving any replacement untouched", oldTeamName);
                forgetOwnership();
                if (teamName.equals(oldTeamName)) {
                    blockTeam(server, teamName);
                    return;
                }
            } else if (!isOwnedTeamIntact(managedTeam)) {
                LOGGER.warn("fancyFakePlayerName: team '{}' was modified outside this mod; dropping ownership without modifying it", oldTeamName);
                forgetOwnership();
                if (teamName.equals(oldTeamName)) {
                    blockTeam(server, teamName);
                    return;
                }
            } else if (!teamName.equals(oldTeamName)) {
                // Rule renamed the team while it is still provably intact.
                scoreboard.removePlayerTeam(managedTeam);
                forgetOwnership();
            } else {
                addEligibleMembers(scoreboard, managedTeam, server);
                return;
            }
        }

        if (teamName.equals(blockedTeamName)) {
            return;
        }

        PlayerTeam existing = scoreboard.getPlayerTeam(teamName);
        if (existing != null) {
            // An unowned team exists (including a team left over from before a restart). Refuse to
            // adopt or modify it.
            blockTeam(server, teamName);
            return;
        }

        PlayerTeam created = scoreboard.addPlayerTeam(teamName);
        created.setPlayerPrefix(expectedPrefix(teamName));
        created.setColor(Optional.of(TEAM_COLOR));
        managedTeam = created;
        expectedTeamState = ExpectedTeamState.of(created);
        managedMembers.clear();
        addEligibleMembers(scoreboard, created, server);
    }

    private static void addEligibleMembers(Scoreboard scoreboard, PlayerTeam team, MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player instanceof EntityPlayerMPFake fake && !fake.isAShadow) {
                String name = player.getGameProfile().name();
                PlayerTeam existingTeam = scoreboard.getPlayersTeam(name);
                if (existingTeam == team) {
                    if (!managedMembers.contains(name)) {
                        LOGGER.warn("fancyFakePlayerName: team '{}' contains unexpected member '{}'; dropping ownership", team.getName(), name);
                        forgetOwnership();
                        return;
                    }
                    continue;
                }
                if (existingTeam != null) {
                    // Do not take a player out of another team (it may be external).
                    continue;
                }
                scoreboard.addPlayerToTeam(name, team);
                managedMembers.add(name);
            }
        }
    }

    private static Component expectedPrefix(String teamName) {
        return Component.literal("[" + teamName + "] ").withStyle(ChatFormatting.BOLD);
    }

    private static boolean isOwnedTeamIntact(PlayerTeam team) {
        ExpectedTeamState expected = expectedTeamState;
        if (expected == null) {
            return false;
        }
        if (!sameComponent(team.getDisplayName(), expected.displayName())
                || !sameComponent(team.getPlayerPrefix(), expected.playerPrefix())
                || !sameComponent(team.getPlayerSuffix(), expected.playerSuffix())
                || team.isAllowFriendlyFire() != expected.allowFriendlyFire()
                || team.canSeeFriendlyInvisibles() != expected.seeFriendlyInvisibles()
                || team.getNameTagVisibility() != expected.nameTagVisibility()
                || team.getDeathMessageVisibility() != expected.deathMessageVisibility()
                || !team.getColor().equals(expected.color())
                || team.getCollisionRule() != expected.collisionRule()) {
            return false;
        }
        if (team.getPlayers().size() != managedMembers.size()) {
            return false;
        }
        for (String name : team.getPlayers()) {
            if (!managedMembers.contains(name)) {
                return false;
            }
        }
        return true;
    }

    private static boolean sameComponent(Component actual, Component expected) {
        return actual != null && expected != null
                && actual.getString().equals(expected.getString())
                && actual.getStyle().equals(expected.getStyle());
    }

    private static void releaseOwnedTeam(Scoreboard scoreboard) {
        if (managedTeam == null) {
            return;
        }
        PlayerTeam current = scoreboard.getPlayerTeam(managedTeam.getName());
        if (current == managedTeam && isOwnedTeamIntact(managedTeam)) {
            scoreboard.removePlayerTeam(managedTeam);
        }
        forgetOwnership();
    }

    private static void blockTeam(MinecraftServer server, String teamName) {
        blockedTeamName = teamName;
        if (teamName.equals(warnedConflictTeamName)) {
            return;
        }
        warnedConflictTeamName = teamName;
        String message = "fancyFakePlayerName: team '" + teamName
                + "' already exists and is not managed by this mod; leaving it untouched.";
        LOGGER.warn(message);
        server.getPlayerList().broadcastSystemMessage(Component.literal(message), false);
    }

    /**
     * Applies the mandatory team suffix to a name used by {@code /player <name> spawn}. The
     * original name is returned unchanged while the rule is off.
     */
    public static String spawnName(String name) {
        if (name == null || !CarpetDanSettings.fancyFakePlayerNameEnabled()) {
            return name;
        }
        return name + "_" + CarpetDanSettings.fancyFakePlayerTeamName();
    }

    /**
     * Checks a spawn name once for both {@code cantSpawn} and the spawn path. The final name,
     * including the team suffix, is what gets validated and length-checked.
     */
    public static String spawnError(MinecraftServer server, String name) {
        if (name == null || name.isBlank()) {
            return "Player name must not be blank";
        }
        if (hasInvalidNameCharacter(name)) {
            return "Player name contains invalid whitespace or control characters";
        }
        String finalName = spawnName(name);
        if (hasInvalidNameCharacter(finalName)) {
            return "Player name contains invalid whitespace or control characters";
        }
        int maxLength = maxPlayerNameLength(server);
        if (finalName.length() > maxLength) {
            return "Player name is too long (maximum " + maxLength + " characters on this server): " + finalName;
        }
        if (CarpetDanSettings.fancyFakePlayerNameEnabled()) {
            String conflict = teamConflictError(server, CarpetDanSettings.fancyFakePlayerTeamName());
            if (conflict != null) {
                return conflict;
            }
        }
        return null;
    }

    /**
     * Mirrors Carpet's {@code PlayerCommand.maxNameLength}: dedicated servers use 16, integrated
     * servers use 40. The longer integrated-server limit must not be collapsed to 16.
     */
    public static int maxPlayerNameLength(MinecraftServer server) {
        return server.getPort() >= 0 ? 16 : 40;
    }

    /** Shared with the rule validator so an invalid suffix can never create an invalid final name. */
    public static boolean isValidNamePart(String text) {
        return text != null && !text.isEmpty() && !hasInvalidNameCharacter(text);
    }

    private static boolean hasInvalidNameCharacter(String text) {
        for (int i = 0; i < text.length(); ) {
            char c = text.charAt(i);
            if (Character.isHighSurrogate(c)) {
                if (i + 1 >= text.length() || !Character.isLowSurrogate(text.charAt(i + 1))) {
                    return true;
                }
                if (isInvalidCodePoint(Character.toCodePoint(c, text.charAt(i + 1)))) {
                    return true;
                }
                i += 2;
            } else if (Character.isLowSurrogate(c)) {
                return true;
            } else {
                if (isInvalidCodePoint(c)) {
                    return true;
                }
                i++;
            }
        }
        return false;
    }

    private static boolean isInvalidCodePoint(int codePoint) {
        return Character.isISOControl(codePoint)
                || Character.isWhitespace(codePoint)
                || Character.isSpaceChar(codePoint)
                || Character.isIdentifierIgnorable(codePoint);
    }

    private static String teamConflictError(MinecraftServer server, String teamName) {
        if (teamName.equals(blockedTeamName)) {
            return "fancyFakePlayerName: team '" + teamName
                    + "' is blocked because an existing team with that name is not managed by this mod";
        }
        Scoreboard scoreboard = server.getScoreboard();
        PlayerTeam existing = scoreboard.getPlayerTeam(teamName);
        if (existing == null) {
            return null;
        }
        if (existing == managedTeam && lastScoreboard == scoreboard && isOwnedTeamIntact(existing)) {
            return null;
        }
        return "fancyFakePlayerName: team '" + teamName
                + "' already exists and is not managed by this mod; refusing to spawn";
    }

    private static void forgetOwnership() {
        managedTeam = null;
        expectedTeamState = null;
        managedMembers.clear();
    }

    /** Releases static server-bound state after the server finishes closing; never edits any team. */
    public static void onServerStopped() {
        forgetOwnership();
        blockedTeamName = null;
        warnedConflictTeamName = null;
        lastScoreboard = null;
    }
}
