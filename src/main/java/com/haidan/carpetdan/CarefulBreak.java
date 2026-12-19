package com.haidan.carpetdan;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.piston.PistonHeadBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.gamerules.GameRules;

import java.util.List;

/** Only the mined block and its own paired half may contribute drops to this player. */
public record CarefulBreak(ServerPlayer player, BlockPos target, BlockPos other, Block pairedBlock) {
    public static final ScopedValue<CarefulBreak> CURRENT = ScopedValue.newInstance();

    public static CarefulBreak start(ServerPlayer player, BlockPos pos) {
        BlockState state = player.level().getBlockState(pos);
        Block block = state.getBlock();
        BlockPos other = null;
        if (block instanceof AbstractBedBlock) {
            other = pos.relative(AbstractBedBlock.getConnectedDirection(state));
        } else if (block instanceof DoublePlantBlock || block instanceof DoorBlock) {
            other = state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos.above();
        } else if (block instanceof PistonHeadBlock) {
            other = pos.relative(state.getValue(PistonHeadBlock.FACING).getOpposite());
        }
        return new CarefulBreak(player, pos.immutable(), other, block);
    }

    public void collect(List<ItemStack> drops, BlockState state, Level level, BlockPos pos, Entity breaker) {
        if (level != player.level() || !player.isAlive() || player.hasInfiniteMaterials()
                || !player.level().getGameRules().get(GameRules.BLOCK_DROPS)) {
            return;
        }
        if (breaker == null) {
            // Neighbor updates break the companion without passing the player to the loot table.
            if (!pos.equals(other) || !(pairedBlock instanceof PistonHeadBlock
                    ? state.is(Blocks.PISTON) || state.is(Blocks.STICKY_PISTON) : state.is(pairedBlock))) {
                return;
            }
        } else if (breaker != player || !pos.equals(target)) {
            return;
        }

        boolean pickedUp = false;
        for (ItemStack stack : drops) {
            if (stack.isEmpty()) continue;
            Item item = stack.getItem();
            int before = stack.getCount();
            // add() mutates the stack even for partial inserts. Vanilla drops exactly the remainder.
            player.getInventory().add(stack);
            int inserted = before - stack.getCount();
            if (inserted > 0) {
                player.awardStat(Stats.ITEM_PICKED_UP.get(item), inserted);
                pickedUp = true;
            }
        }
        if (pickedUp) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.2F, 1.8F);
        }
    }
}
