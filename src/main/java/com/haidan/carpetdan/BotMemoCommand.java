package com.haidan.carpetdan;

import carpet.fakes.ServerPlayerInterface;
import carpet.helpers.EntityPlayerActionPack;
import carpet.patches.EntityPlayerMPFake;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * {@code /botmemo <name> save|run|remove}: remembers a fake player's position, rotation and running
 * actions, and puts it back exactly there later. Memos are stored per server save, and deferred
 * restores are tied to the current server session and fake-player instance.
 */
public final class BotMemoCommand {
    private static final int RESTORE_TIMEOUT_TICKS = 60;
    private static final Map<String, BotMemo> MEMOS = new HashMap<>();
    private static final Map<String, PendingRestore> PENDING_RESTORES = new HashMap<>();
    private static MinecraftServer activeServer;
    private static Path saveFile;
    private static long requestSequence;
    private static boolean persistenceBlocked;

    /**
     * A restore that has to wait: Carpet's fake-player creation writes the action pack of a fresh
     * player *after* {@code PlayerList.placeNewPlayer} returns (it copies an empty pack over ours),
     * so joining-tick restore is lost. We wait a couple of server ticks instead.
     */
    private static final class PendingRestore {
        private final BotMemo memo;
        private final long requestId;
        private final long createdTick;
        private int ticksLeft = 2;
        private EntityPlayerMPFake firstFake;
        private boolean sawOnline;
        private boolean signRequest;

        private PendingRestore(BotMemo memo, long requestId, long createdTick) {
            this.memo = memo;
            this.requestId = requestId;
            this.createdTick = createdTick;
        }
    }

    private static final SuggestionProvider<CommandSourceStack> NAME_SUGGESTIONS = SuggestionText.quotingNameProvider((context, builder) -> {
        Set<String> names = new LinkedHashSet<>(MEMOS.keySet());
        for (ServerPlayer player : context.getSource().getServer().getPlayerList().getPlayers()) {
            if (player instanceof EntityPlayerMPFake) {
                names.add(player.getGameProfile().name());
            }
        }
        SuggestionText.suggestMatching(names, builder);
        return builder.buildFuture();
    });

    private BotMemoCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("botmemo")
                .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)
                        && CarpetDanSettings.botMemoEnabled())
                .then(Commands.literal("migrate").executes(BotMemoCommand::migrateLegacy))
                .then(Commands.argument("name", StringArgumentType.string())
                        .suggests(NAME_SUGGESTIONS)
                        .then(Commands.literal("save")
                                .executes(context -> save(context, StringArgumentType.getString(context, "name"))))
                        .then(Commands.literal("remove")
                                .executes(context -> remove(context, StringArgumentType.getString(context, "name"))))
                        .then(Commands.literal("run")
                                .executes(context -> run(context, StringArgumentType.getString(context, "name"))))));
    }

    private static boolean ensureActive(MinecraftServer server) {
        if (activeServer == null) {
            loadPersisted(server);
        }
        return activeServer == server && saveFile != null;
    }

    private static int save(CommandContext<CommandSourceStack> context, String name) {
        MinecraftServer server = context.getSource().getServer();
        if (!ensureActive(server)) {
            context.getSource().sendFailure(Component.literal("botmemo is not initialized for this server"));
            return 0;
        }
        ServerPlayer player = server.getPlayerList().getPlayerByName(name);
        if (player == null) {
            context.getSource().sendFailure(Component.literal("No player named " + name + " is online; save needs the bot online"));
            return 0;
        }
        if (!(player instanceof EntityPlayerMPFake)) {
            context.getSource().sendFailure(Component.literal(name + " is not a Carpet fake player"));
            return 0;
        }

        BotMemo.ActionData snapshot = BotMemo.ActionData.capture(((ServerPlayerInterface) player).getActionPack());

        BotMemo memo = new BotMemo(
                player.level().dimension(),
                player.getX(), player.getY(), player.getZ(),
                player.getYRot(), player.getXRot(),
                player.gameMode.getGameModeForPlayer(),
                snapshot
        );
        if (!memo.isValid()) {
            context.getSource().sendFailure(Component.literal("Could not save memo: bot state contains invalid action data"));
            return 0;
        }
        BotMemo previous = MEMOS.put(name, memo);
        if (!savePersisted()) {
            if (previous == null) {
                MEMOS.remove(name);
            } else {
                MEMOS.put(name, previous);
            }
            context.getSource().sendFailure(Component.literal("Could not save memo for " + name + "; check the server log"));
            return 0;
        }

        PENDING_RESTORES.remove(name);
        context.getSource().sendSuccess(() -> Component.literal(String.format(
                (previous == null ? "Saved" : "Updated") + " %s at %.2f, %.2f, %.2f in %s (yaw %.1f, pitch %.1f)",
                name, memo.x(), memo.y(), memo.z(), memo.dimension().identifier(), memo.yaw(), memo.pitch())), false);
        return 1;
    }

    private static int remove(CommandContext<CommandSourceStack> context, String name) {
        CommandSourceStack source = context.getSource();
        if (!ensureActive(source.getServer()) || persistenceBlocked) {
            source.sendFailure(Component.literal("Cannot remove memo: current world's memo store is unavailable"));
            return 0;
        }
        BotMemo previous = MEMOS.remove(name);
        if (previous == null) {
            source.sendFailure(Component.literal("No memo for " + name));
            return 0;
        }
        if (!savePersisted()) {
            MEMOS.put(name, previous);
            source.sendFailure(Component.literal("Could not remove memo for " + name + "; check the server log"));
            return 0;
        }
        PENDING_RESTORES.remove(name);
        source.sendSuccess(() -> Component.literal("Removed memo for " + name), false);
        return 1;
    }

    private static int run(CommandContext<CommandSourceStack> context, String name) {
        MinecraftServer server = context.getSource().getServer();
        if (!ensureActive(server)) {
            context.getSource().sendFailure(Component.literal("botmemo is not initialized for this server"));
            return 0;
        }
        BotMemo memo = MEMOS.get(name);
        if (memo == null) {
            context.getSource().sendFailure(Component.literal("No memo for " + name + "; run /botmemo " + name + " save first"));
            return 0;
        }
        if (!memo.isValid()) {
            context.getSource().sendFailure(Component.literal("Memo for " + name + " is invalid and was not applied"));
            return 0;
        }
        ServerLevel level = server.getLevel(memo.dimension());
        if (level == null) {
            context.getSource().sendFailure(Component.literal("Saved dimension is not loaded: " + memo.dimension().identifier()));
            return 0;
        }

        ServerPlayer online = server.getPlayerList().getPlayerByName(name);
        if (online instanceof EntityPlayerMPFake fake) {
            if (!apply(fake, memo, true)) {
                context.getSource().sendFailure(Component.literal("Could not restore " + name + "; check the server log"));
                return 0;
            }
            context.getSource().sendSuccess(() -> Component.literal(String.format(
                    "Restored %s to %.2f, %.2f, %.2f in %s",
                    name, memo.x(), memo.y(), memo.z(), memo.dimension().identifier())), false);
            return 1;
        }
        if (online != null) {
            context.getSource().sendFailure(Component.literal(name + " is online but is not a Carpet fake player"));
            return 0;
        }
        if (!CarpetDanSettings.botMemoEnabled()) {
            context.getSource().sendFailure(Component.literal("botmemo is disabled"));
            return 0;
        }

        // Store the memo first: fake player creation is asynchronous and a fast (cached) profile
        // lookup can put the player in the world before createFake() returns. The restore itself
        // runs on a later tick, after Carpet finished overwriting the action pack.
        PENDING_RESTORES.remove(name);
        PendingRestore pending = new PendingRestore(memo, ++requestSequence, server.getTickCount());
        PENDING_RESTORES.put(name, pending);
        boolean spawned = EntityPlayerMPFake.createFake(
                name, server,
                new Vec3(memo.x(), memo.y(), memo.z()),
                memo.yaw(), memo.pitch(),
                memo.dimension(), memo.gameType(),
                memo.gameType().isCreative());
        if (!spawned) {
            PENDING_RESTORES.remove(name, pending);
            context.getSource().sendFailure(Component.literal("Could not spawn fake player " + name));
            return 0;
        }
        context.getSource().sendSuccess(() -> Component.literal(String.format(
                "Spawning %s at %.2f, %.2f, %.2f in %s and restoring its actions",
                name, memo.x(), memo.y(), memo.z(), memo.dimension().identifier())), false);
        return 1;
    }

    static long pendingId(String name) {
        PendingRestore pending = PENDING_RESTORES.get(name);
        return pending == null ? 0 : pending.requestId;
    }

    // 告示牌的恢复只接受其创建回调交回的对象。等待期间即使有其他同名玩家上线也不接管。
    static void bindSignRestore(MinecraftServer server, String name, long id, EntityPlayerMPFake fake) {
        PendingRestore pending = PENDING_RESTORES.get(name);
        if (activeServer != server || pending == null || pending.requestId != id) return;
        pending.signRequest = true;
        pending.firstFake = fake;
        pending.sawOnline = fake != null;
    }

    static void cancelSignRestore(MinecraftServer server, String name, long id) {
        if (activeServer == server && id != 0 && pendingId(name) == id) PENDING_RESTORES.remove(name);
    }

    private static int migrateLegacy(CommandContext<CommandSourceStack> context) {
        MinecraftServer server = context.getSource().getServer();
        if (!ensureActive(server)) {
            context.getSource().sendFailure(Component.literal("botmemo is not initialized for this server"));
            return 0;
        }
        if (persistenceBlocked) {
            context.getSource().sendFailure(Component.literal("Current botmemo file is unreadable; migration refused"));
            return 0;
        }
        Path legacy = BotMemoStore.legacyFile();
        BotMemoStore.LoadResult result = BotMemoStore.load(legacy);
        if (result.status() == BotMemoStore.LoadStatus.MISSING) {
            context.getSource().sendFailure(Component.literal("No legacy memo file was found"));
            return 0;
        }
        if (result.status() != BotMemoStore.LoadStatus.LOADED) {
            context.getSource().sendFailure(Component.literal("Legacy memo file could not be read; it was left untouched"));
            return 0;
        }
        if (result.memos().isEmpty()) {
            context.getSource().sendSuccess(() -> Component.literal("Legacy memo file contains no valid memos"), false);
            return 1;
        }
        List<String> conflicts = result.memos().keySet().stream().filter(MEMOS::containsKey).toList();
        if (!conflicts.isEmpty()) {
            context.getSource().sendFailure(Component.literal(
                    "Refusing migration because these memos already exist: " + String.join(", ", conflicts)));
            return 0;
        }
        Map<String, BotMemo> merged = new HashMap<>(MEMOS);
        merged.putAll(result.memos());
        if (!BotMemoStore.save(saveFile, merged)) {
            context.getSource().sendFailure(Component.literal("Could not write migrated memos; legacy file was left untouched"));
            return 0;
        }
        MEMOS.clear();
        MEMOS.putAll(merged);
        context.getSource().sendSuccess(() -> Component.literal(
                "Migrated " + result.memos().size() + " legacy memo(s); legacy file was left untouched"), false);
        return 1;
    }

    /** Called every server tick: finishes deferred restores for freshly spawned fake players. */
    public static void tickPendingRestores(MinecraftServer server) {
        if (activeServer != server || PENDING_RESTORES.isEmpty()) {
            return;
        }
        if (!CarpetDanSettings.botMemoEnabled()) {
            PENDING_RESTORES.clear();
            return;
        }
        long now = server.getTickCount();
        Iterator<Map.Entry<String, PendingRestore>> iterator = PENDING_RESTORES.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, PendingRestore> entry = iterator.next();
            String name = entry.getKey();
            PendingRestore pending = entry.getValue();
            if (now - pending.createdTick > RESTORE_TIMEOUT_TICKS) {
                CarpetDanAddition.LOGGER.warn("botmemo: timed out waiting for fake player '{}' to join", name);
                iterator.remove();
                continue;
            }
            if (pending.signRequest && !pending.sawOnline) continue;
            ServerPlayer online = server.getPlayerList().getPlayerByName(name);
            if (online == null) {
                if (pending.sawOnline) {
                    CarpetDanAddition.LOGGER.warn("botmemo: fake player '{}' left before restore; cancelling request {}", name, pending.requestId);
                    iterator.remove();
                }
                continue;
            }
            if (!(online instanceof EntityPlayerMPFake fake)) {
                CarpetDanAddition.LOGGER.warn("botmemo: '{}' is now a real player; cancelling restore request {}", name, pending.requestId);
                iterator.remove();
                continue;
            }
            if (!pending.sawOnline) {
                pending.sawOnline = true;
                pending.firstFake = fake;
            } else if (pending.firstFake != fake) {
                CarpetDanAddition.LOGGER.warn("botmemo: fake player '{}' was replaced before restore; cancelling request {}", name, pending.requestId);
                iterator.remove();
                continue;
            }
            if (fake.isRemoved() || !fake.isAlive()) {
                CarpetDanAddition.LOGGER.warn("botmemo: fake player '{}' died or was removed before restore; cancelling request {}", name, pending.requestId);
                iterator.remove();
                continue;
            }
            if (pending.ticksLeft > 0) {
                pending.ticksLeft--;
                continue;
            }
            if (!apply(fake, pending.memo, true)) {
                CarpetDanAddition.LOGGER.warn("botmemo: could not restore invalid memo '{}'", name);
            }
            iterator.remove();
        }
    }

    private static boolean apply(EntityPlayerMPFake player, BotMemo memo, boolean teleport) {
        if (!memo.isValid()) {
            return false;
        }
        if (teleport) {
            MinecraftServer server = player.level().getServer();
            if (server == null) {
                return false;
            }
            ServerLevel level = server.getLevel(memo.dimension());
            if (level == null) {
                return false;
            }
            player.teleportTo(level, memo.x(), memo.y(), memo.z(), Set.<Relative>of(), memo.yaw(), memo.pitch(), false);
            player.setYRot(memo.yaw());
            player.setXRot(memo.pitch());
            player.setYHeadRot(memo.yaw());
            player.setDeltaMovement(Vec3.ZERO);
        }
        EntityPlayerActionPack actions = ((ServerPlayerInterface) player).getActionPack();
        return memo.actions().apply(actions);
    }

    /** Loads memos from this save's own file. A fresh server never inherits another save's map. */
    public static void loadPersisted(MinecraftServer server) {
        activeServer = server;
        saveFile = server.getWorldPath(LevelResource.DATA)
                .resolve("carpet-dan-addition")
                .resolve("botmemo.json");
        MEMOS.clear();
        PENDING_RESTORES.clear();
        requestSequence = 0;
        BotMemoStore.LoadResult result = BotMemoStore.load(saveFile);
        MEMOS.putAll(result.memos());
        persistenceBlocked = result.status() == BotMemoStore.LoadStatus.FAILED;
        if (persistenceBlocked) {
            CarpetDanAddition.LOGGER.error("botmemo: failed to read {}; memo saving is disabled so the file is not overwritten", saveFile);
        } else {
            CarpetDanAddition.LOGGER.info("botmemo: loaded {} memo(s) from {}", result.memos().size(), saveFile);
        }
    }

    public static void onServerClosed(MinecraftServer server) {
        if (activeServer != server) {
            return;
        }
        PENDING_RESTORES.clear();
        savePersisted();
    }

    public static void onServerDoneClosing(MinecraftServer server) {
        if (activeServer != server) {
            return;
        }
        PENDING_RESTORES.clear();
        MEMOS.clear();
        saveFile = null;
        activeServer = null;
    }

    /** Writes the current memos to disk; returns false if the file must not be overwritten. */
    public static boolean savePersisted() {
        if (activeServer == null || saveFile == null) {
            CarpetDanAddition.LOGGER.warn("botmemo: save refused because no server session is active");
            return false;
        }
        if (persistenceBlocked) {
            CarpetDanAddition.LOGGER.warn("botmemo: save refused because the existing memo file could not be read");
            return false;
        }
        return BotMemoStore.save(saveFile, MEMOS);
    }
}
