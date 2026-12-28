package com.haidan.carpetdan;

import carpet.patches.EntityPlayerMPFake;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.ParsedArgument;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CancellationException;
import java.util.function.BiConsumer;

/** 一块牌的一次供电周期。只在服务器主线程读写，既不保存到磁盘也不添加区块票。 */
public final class BotSign {
    private static final Map<SignBlockEntity, BotSign> ACTIVE = new IdentityHashMap<>();
    private static BotSign starting;
    private final ServerLevel level;
    private final SignBlockEntity sign;
    private final String command;
    private boolean attempted;
    private boolean bound;
    private boolean completed;
    private String name;
    private long restoreId;
    private EntityPlayerMPFake owned;

    private BotSign(ServerLevel level, SignBlockEntity sign, String command) {
        this.level = level;
        this.sign = sign;
        this.command = command;
    }

    public static String read(SignText text) {
        StringBuilder result = new StringBuilder();
        boolean join = false;
        for (Component message : text.getMessages(false)) {
            String line = message.getString().strip();
            if (line.isEmpty()) continue;
            if (!result.isEmpty() && !join) result.append(' ');
            join = line.endsWith("\\");
            result.append(line, 0, line.length() - (join ? 1 : 0));
        }
        String value = result.toString();
        if (join || value.length() > 512 || value.chars().anyMatch(Character::isISOControl)) return null;
        if (!value.startsWith("/player ") && !value.startsWith("/botmemo ")) return null;
        return value.substring(1);
    }

    public static boolean active(SignBlockEntity sign) {
        return ACTIVE.containsKey(sign);
    }

    public static void power(ServerLevel level, SignBlockEntity sign, String command) {
        ACTIVE.put(sign, new BotSign(level, sign, command));
    }

    public static void changed(SignBlockEntity sign, String command) {
        BotSign old = ACTIVE.get(sign);
        if (old != null && !old.command.equals(command)) {
            ACTIVE.remove(sign);
            old.release();
        }
    }

    private boolean powered() {
        return CarpetDanSettings.botSign && !sign.isRemoved() && level.hasChunkAt(sign.getBlockPos())
                && level.getBlockEntity(sign.getBlockPos()) == sign && level.hasNeighborSignal(sign.getBlockPos());
    }

    public static void tick(MinecraftServer server) {
        if (ACTIVE.isEmpty()) return;
        // 单独在服务器 tick 处理加入和退出，避免在方块实体遍历中创建玩家。
        var it = ACTIVE.values().iterator();
        while (it.hasNext()) {
            BotSign request = it.next();
            if (request.level.getServer() != server) continue;
            if (!request.powered()) {
                it.remove();
                request.release();
            } else if (request.owned != null && server.getPlayerList().getPlayer(request.owned.getUUID()) != request.owned) {
                request.cancelRestore();
                request.owned = null;
            } else if (!request.attempted) {
                request.attempted = true;
                request.start(server);
            }
        }
    }

    public static void clear(MinecraftServer server) {
        ACTIVE.values().removeIf(request -> request.level.getServer() == server);
    }

    private void start(MinecraftServer server) {
        var source = new CommandSourceStack(CommandSource.NULL, Vec3.atCenterOf(sign.getBlockPos()), Vec2.ZERO,
                level, LevelBasedPermissionSet.GAMEMASTER, Component.literal("BotSign"), server).withSuppressedOutput();
        try {
            // 复用当前命令树的权限、参数与执行器。禁止跳转、其他子命令及未消费的后缀。
            var parsed = server.getCommands().getDispatcher().parse(command, source);
            if (parsed.getReader().canRead() || parsed.getContext().getChild() != null) return;
            var builder = parsed.getContext();
            if (builder.getCommand() == null) return;
            var nodes = builder.getNodes().stream().map(n -> n.getNode().getName()).toList();
            boolean memo = nodes.equals(List.of("botmemo", "name", "run"));
            if (!memo) {
                if (nodes.size() < 3 || !nodes.subList(0, 3).equals(List.of("player", "player", "spawn"))) return;
                for (int i = 3; i < nodes.size(); i++) {
                    switch (nodes.get(i)) {
                        case "at", "position", "facing", "direction", "in", "dimension", "gamemode" -> {}
                        default -> { return; }
                    }
                }
                // 只给牌上的 spawn 补默认参数，带坐标也无需占用额外行。保留显式模式及备忘中的模式。
                if (!builder.getArguments().containsKey("gamemode")) {
                    builder.withArgument("gamemode", new ParsedArgument<>(command.length(), command.length(), GameType.SURVIVAL));
                }
            }
            var ctx = builder.build(command);
            String raw = StringArgumentType.getString(ctx, memo ? "name" : "player");
            name = memo ? raw : FancyFakePlayerName.spawnName(raw);
            if (name.isBlank() || server.getPlayerList().getPlayerByName(name) != null
                    || EntityPlayerMPFake.isSpawningPlayer(name) || BotMemoCommand.pendingId(name) != 0) return;
            for (BotSign other : ACTIVE.values()) {
                if (other != this && other.bound && !other.completed && other.name.equalsIgnoreCase(name)) return;
            }
            BotSign previous = starting;
            starting = this;
            try {
                ctx.getCommand().run(ctx);
                if (memo && bound) {
                    restoreId = BotMemoCommand.pendingId(name);
                    bindRestore();
                }
            } finally {
                starting = previous;
            }
        } catch (CommandSyntaxException | IllegalArgumentException ignored) {
            // 输入不完整时等下一次编辑或重新供电，不逐刻重试。
        } catch (RuntimeException failure) {
            CarpetDanAddition.LOGGER.warn("botSign: spawn failed at {}", sign.getBlockPos(), failure);
        }
    }

    // Carpet 在服务器线程回调时才真正创建玩家。只在该回调内认领新对象，绝不轮询认领同名玩家。
    public static BiConsumer<GameProfile, Throwable> bind(BiConsumer<GameProfile, Throwable> action) {
        BotSign request = starting;
        if (request == null || request.bound) return action;
        request.bound = true;
        return (profile, error) -> {
            var players = request.level.getServer().getPlayerList();
            if (error != null || ACTIVE.get(request.sign) != request || !request.powered()
                    || (request.restoreId != 0 && (!CarpetDanSettings.botMemoEnabled()
                    || BotMemoCommand.pendingId(request.name) != request.restoreId))
                    || players.getPlayerByName(request.name) != null
                    || (profile != null && (players.getPlayer(profile.id()) != null
                    || (!profile.name().isEmpty() && !profile.name().equalsIgnoreCase(request.name))))) {
                // 走 Carpet 本身的失败分支，释放 spawning 标记，避免断电后迟到的上线。
                action.accept(profile, error != null ? error : new CancellationException());
                request.completed = true;
                request.cancelRestore();
                return;
            }
            try {
                action.accept(profile, null);
            } finally {
                request.completed = true;
                if (players.getPlayerByName(request.name) instanceof EntityPlayerMPFake fake) request.owned = fake;
                request.bindRestore();
            }
        };
    }

    private void bindRestore() {
        if (restoreId == 0) return;
        if (completed && owned == null) cancelRestore();
        else BotMemoCommand.bindSignRestore(level.getServer(), name, restoreId, owned);
    }

    private void cancelRestore() {
        if (restoreId != 0) BotMemoCommand.cancelSignRestore(level.getServer(), name, restoreId);
    }

    private void release() {
        cancelRestore();
        if (owned != null && level.getServer().getPlayerList().getPlayer(owned.getUUID()) == owned) {
            // 与 /player <name> kill 相同的断线路径，不触发死亡或掉落。
            owned.kill(owned.level());
        }
    }
}
