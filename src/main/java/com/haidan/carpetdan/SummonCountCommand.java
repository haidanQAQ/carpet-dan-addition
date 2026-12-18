package com.haidan.carpetdan;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.CommandNode;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.CompoundTagArgument;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.commands.SummonCommand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;

/**
 * Adds an optional {@code <count>} argument to the vanilla {@code /summon} command.
 *
 * <p>Brigadier merges commands by node name, so instead of replacing vanilla's tree we attach
 * a {@code count} child to the already-registered {@code pos} and {@code nbt} nodes. Both the
 * original branches and their executors stay untouched.</p>
 */
public final class SummonCountCommand {
    private static final String COUNT_ARGUMENT = "count";

    private SummonCountCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        CommandNode<CommandSourceStack> summon = dispatcher.getRoot().getChild("summon");
        if (summon == null) {
            return;
        }
        CommandNode<CommandSourceStack> entity = summon.getChild("entity");
        if (entity == null) {
            return;
        }
        CommandNode<CommandSourceStack> pos = entity.getChild("pos");
        if (pos == null) {
            return;
        }

        // /summon <entity> <pos> <count>
        addCountChild(pos, SummonCountCommand::spawnWithPosition);

        // /summon <entity> <pos> <nbt> <count>
        CommandNode<CommandSourceStack> nbt = pos.getChild("nbt");
        if (nbt != null) {
            addCountChild(nbt, SummonCountCommand::spawnWithNbt);
        }
    }

    private static void addCountChild(CommandNode<CommandSourceStack> parent, Command<CommandSourceStack> command) {
        if (parent.getChild(COUNT_ARGUMENT) != null) {
            return;
        }
        parent.addChild(
                Commands.argument(COUNT_ARGUMENT, IntegerArgumentType.integer(1))
                        .executes(command)
                        .build()
        );
    }

    private static int spawnWithPosition(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return spawn(context, new CompoundTag(), true);
    }

    private static int spawnWithNbt(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return spawn(context, CompoundTagArgument.getCompoundTag(context, "nbt"), false);
    }

    private static int spawn(CommandContext<CommandSourceStack> context, CompoundTag nbt, boolean finalize)
            throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        if (!CarpetDanSettings.summonCountEnabled()) {
            source.sendFailure(Component.literal("summoncount is disabled. Run /carpet summoncount true first."));
            return 0;
        }
        Holder.Reference<EntityType<?>> type = ResourceArgument.getSummonableEntityType(context, "entity");
        Vec3 pos = Vec3Argument.getVec3(context, "pos");
        int count = IntegerArgumentType.getInteger(context, COUNT_ARGUMENT);

        // Remove UUIDs only from entity roots and nested Passengers entities. Owner/reference
        // fields and arbitrary nested data are left untouched.
        CompoundTag template = nbt.copy();
        stripEntityUuids(template);

        int success = 0;
        CommandSyntaxException failure = null;
        for (int i = 0; i < count; i++) {
            try {
                SummonCommand.createEntity(source, type, pos, template, finalize);
                success++;
            } catch (CommandSyntaxException e) {
                failure = e;
                break;
            }
        }

        if (failure != null) {
            String error = failure.getMessage();
            source.sendFailure(Component.literal(
                    "Summoned " + success + " of " + count + " requested entities; stopped after the first failure: "
                            + error));
            return success;
        }

        source.sendSuccess(
                () -> Component.literal("Summoned " + count + "x ").append(type.value().getDescription()),
                true
        );
        return count;
    }

    private static void stripEntityUuids(CompoundTag entityTag) {
        entityTag.remove("UUID");
        ListTag passengers = entityTag.getListOrEmpty("Passengers");
        for (int i = 0; i < passengers.size(); i++) {
            passengers.getCompound(i).ifPresent(SummonCountCommand::stripEntityUuids);
        }
    }
}
