package com.haidan.carpetdan;

import carpet.utils.CommandHelper;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

/** Server-side /cam toggle, inspired by EssentialAddons. Only a session started here can be resumed. */
public final class CameraModeCommand {
    private CameraModeCommand() {}

    public interface Session {
        ReturnPoint carpetdan$getCameraReturn();
        void carpetdan$setCameraReturn(ReturnPoint point);
    }

    public record ReturnPoint(ResourceKey<Level> dimension, Vec3 pos, float yaw, float pitch, GameType mode) {
        public static final Codec<ReturnPoint> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Level.RESOURCE_KEY_CODEC.fieldOf("dimension").forGetter(ReturnPoint::dimension),
                Vec3.CODEC.fieldOf("pos").forGetter(ReturnPoint::pos),
                Codec.FLOAT.fieldOf("yaw").forGetter(ReturnPoint::yaw),
                Codec.FLOAT.fieldOf("pitch").forGetter(ReturnPoint::pitch),
                GameType.CODEC.fieldOf("mode").forGetter(ReturnPoint::mode)
        ).apply(instance, ReturnPoint::new));

        public boolean valid() {
            return mode != GameType.SPECTATOR && Float.isFinite(yaw) && Float.isFinite(pitch)
                    && Double.isFinite(pos.x) && Double.isFinite(pos.y) && Double.isFinite(pos.z)
                    && Level.isInSpawnableBounds(BlockPos.containing(pos));
        }
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        if (dispatcher.getRoot().getChild("cam") != null) {
            CarpetDanAddition.LOGGER.warn("Another mod already registered /cam, skipping commandCameraMode");
            return;
        }
        dispatcher.register(Commands.literal("cam").executes(ctx -> toggle(ctx.getSource())));
    }

    private static int toggle(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Session session = (Session) player;
        if (!player.isAlive() || player.isRemoved()) return 0;

        // Never strand a player if the rule or their permission changed during the session.
        if (player.isSpectator() && session.carpetdan$getCameraReturn() != null) {
            ReturnPoint point = session.carpetdan$getCameraReturn();
            ServerLevel level = source.getServer().getLevel(point.dimension());
            Vec3 pos = point.pos();
            // Return while still spectating. A failed transfer must leave the return point intact.
            if (level == null || !player.teleportTo(level, pos.x, pos.y, pos.z, Set.of(),
                    point.yaw(), point.pitch(), true) || !player.setGameMode(point.mode())) {
                source.sendFailure(Component.literal("Camera return failed. Retry /cam or contact an operator."));
                return 0;
            }
            player.resetFallDistance();
        } else {
            if (!CommandHelper.canUseCommand(source, CarpetDanSettings.commandCameraMode)) {
                source.sendFailure(Component.literal("Camera mode is disabled or you lack permission."));
                return 0;
            }
            if (player.isSpectator()) {
                source.sendFailure(Component.literal("This spectator session was not started with /cam."));
                return 0;
            }
            ReturnPoint point = new ReturnPoint(player.level().dimension(), player.position(),
                    player.getYRot(), player.getXRot(), player.gameMode());
            if (!point.valid() || !player.setGameMode(GameType.SPECTATOR)) return 0;
            session.carpetdan$setCameraReturn(point);
        }
        player.sendOverlayMessage(Component.translatable("gameMode.changed", player.gameMode().getLongDisplayName()));
        return 1;
    }
}
