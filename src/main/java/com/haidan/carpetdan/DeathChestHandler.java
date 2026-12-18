package com.haidan.carpetdan;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.levelgen.Heightmap;

public final class DeathChestHandler {
    private static final int SLOTS_PER_CHEST = 27;

    private DeathChestHandler() {
    }

    public static void capture(ServerPlayer player, ServerLevel level) {
        if (!CarpetDanSettings.deathChestEnabled() || player.isCreative() || player.isSpectator()) {
            return;
        }
        if (level.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.KEEP_INVENTORY)) {
            return;
        }

        Inventory inventory = player.getInventory();
        List<Integer> slots = new ArrayList<>();
        List<ItemStack> items = new ArrayList<>();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty() || isProtectedFromDrop(stack)) {
                continue;
            }
            slots.add(slot);
            items.add(stack.copy());
        }
        if (items.isEmpty()) {
            return;
        }

        int chestCount = (items.size() + SLOTS_PER_CHEST - 1) / SLOTS_PER_CHEST;
        BlockPos spot = findSpot(level, player.blockPosition(), chestCount);
        if (spot != null) {
            List<BlockPos> placed = new ArrayList<>();
            if (placeChests(level, spot, chestCount, placed)) {
                for (int slot : slots) {
                    inventory.setItem(slot, ItemStack.EMPTY);
                }

                int written = writeItems(level, spot, chestCount, items);
                if (written < items.size()) {
                    // The chests stay authoritative for delivered items. Put not-yet-delivered
                    // items back and prefer a safe drop over re-entering vanilla drop, which is
                    // still used if no safe location exists.
                    for (int i = written; i < items.size(); i++) {
                        inventory.setItem(slots.get(i), items.get(i));
                    }
                    safeDrop(level, player.blockPosition(), inventory, slots, items, written);
                    removeEmptyChests(level, placed);
                }
                return;
            }
        }

        safeDrop(level, player.blockPosition(), inventory, slots, items);
    }

    private static boolean isProtectedFromDrop(ItemStack stack) {
        // This is the exact predicate vanilla uses to destroy vanishing items. It
        // deliberately ignores STORED_ENCHANTMENTS, so an enchanted book is kept.
        return EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP);
    }

    private static boolean placeChests(ServerLevel level, BlockPos spot, int chestCount, List<BlockPos> placed) {
        for (int i = 0; i < chestCount; i++) {
            BlockPos pos = spot.above(i);
            if (!level.isInWorldBounds(pos) || !level.setBlock(pos, Blocks.CHEST.defaultBlockState(), 3)) {
                removeEmptyChests(level, placed);
                return false;
            }
            placed.add(pos);
            if (!(level.getBlockEntity(pos) instanceof ChestBlockEntity)) {
                removeEmptyChests(level, placed);
                return false;
            }
        }
        return true;
    }

    private static int writeItems(ServerLevel level, BlockPos spot, int chestCount, List<ItemStack> items) {
        int index = 0;
        for (int chestIndex = 0; chestIndex < chestCount; chestIndex++) {
            BlockPos pos = spot.above(chestIndex);
            if (!(level.getBlockEntity(pos) instanceof ChestBlockEntity chestEntity)) {
                return index;
            }
            for (int slot = 0; slot < SLOTS_PER_CHEST && index < items.size(); slot++, index++) {
                ItemStack item = items.get(index);
                chestEntity.setItem(slot, item.copy());
                ItemStack stored = chestEntity.getItem(slot);
                if (!ItemStack.isSameItemSameComponents(stored, item) || stored.getCount() != item.getCount()) {
                    chestEntity.setItem(slot, ItemStack.EMPTY);
                    chestEntity.setChanged();
                    return index;
                }
                chestEntity.setChanged();
            }
        }
        return index;
    }

    private static void removeEmptyChests(ServerLevel level, List<BlockPos> positions) {
        for (BlockPos pos : positions) {
            BlockState state = level.getBlockState(pos);
            if (!state.is(Blocks.CHEST) || state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
                continue;
            }
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity instanceof ChestBlockEntity chestEntity) {
                if (!chestEntity.isEmpty()) {
                    continue;
                }
            } else if (blockEntity != null) {
                continue;
            }
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        }
    }

    private static BlockPos findSpot(ServerLevel level, BlockPos deathPos, int chestCount) {
        int minY = level.getMinY();
        int maxY = level.getMaxY();
        int topY = maxY - chestCount + 1;
        if (topY < minY) {
            return null;
        }

        int x = deathPos.getX();
        int y0 = deathPos.getY();
        int z = deathPos.getZ();

        if (y0 > maxY) {
            for (int y = topY; y >= minY; y--) {
                if (isFree(level, x, y, z, chestCount)) {
                    return new BlockPos(x, y, z);
                }
            }
            return null;
        }
        if (y0 < minY) {
            for (int y = minY; y <= topY; y++) {
                if (isFree(level, x, y, z, chestCount)) {
                    return new BlockPos(x, y, z);
                }
            }
            return null;
        }

        for (int y = y0 + 1; y <= topY; y++) {
            if (isFree(level, x, y, z, chestCount)) {
                return new BlockPos(x, y, z);
            }
        }
        for (int y = y0 - 1; y >= minY; y--) {
            if (isFree(level, x, y, z, chestCount)) {
                return new BlockPos(x, y, z);
            }
        }
        return null;
    }

    private static boolean isFree(ServerLevel level, int x, int y, int z, int chestCount) {
        for (int offset = 0; offset < chestCount; offset++) {
            BlockPos pos = new BlockPos(x, y + offset, z);
            if (!level.isInWorldBounds(pos)) {
                return false;
            }
            BlockState state = level.getBlockState(pos);
            if (!state.isAir() || !state.getFluidState().isEmpty() || level.getBlockEntity(pos) != null) {
                return false;
            }
            if (hasAdjacentContainer(level, pos)) {
                return false;
            }
        }
        return true;
    }

    private static boolean hasAdjacentContainer(ServerLevel level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            BlockPos neighbor = pos.relative(direction);
            if (!level.isInWorldBounds(neighbor)) {
                continue;
            }
            if (level.getBlockState(neighbor).getBlock() instanceof ChestBlock
                    || level.getBlockEntity(neighbor) != null) {
                return true;
            }
        }
        return false;
    }

    private static BlockPos findSafeDropPos(ServerLevel level, BlockPos deathPos) {
        // Try the death column first, then a bounded, already-loaded neighborhood. Never
        // force-load chunks just to find a drop location.
        BlockPos first = findSafeDropPosInColumn(level, deathPos.getX(), deathPos.getZ());
        if (first != null) {
            return first;
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0) {
                    continue;
                }
                BlockPos found = findSafeDropPosInColumn(level, deathPos.getX() + dx, deathPos.getZ() + dz);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static BlockPos findSafeDropPosInColumn(ServerLevel level, int x, int z) {
        BlockPos columnPos = new BlockPos(x, level.getMinY(), z);
        if (!level.isLoaded(columnPos)) {
            return null;
        }
        BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                new BlockPos(x, 0, z));
        if (!level.isInWorldBounds(pos)) {
            pos = columnPos;
        }
        for (int i = 0; i < 16 && level.isInWorldBounds(pos); i++, pos = pos.above()) {
            if (isSafeDropSpot(level, pos)) {
                return pos;
            }
        }
        return null;
    }

    private static boolean isSafeDropSpot(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        if (!state.isAir() || !state.getFluidState().isEmpty()) {
            return false;
        }
        BlockPos below = pos.below();
        if (!level.isInWorldBounds(below) || !level.isLoaded(below)) {
            return false;
        }
        BlockState support = level.getBlockState(below);
        if (!support.getFluidState().isEmpty() || !support.isFaceSturdy(level, below, Direction.UP)) {
            return false;
        }
        return !isObviousHazard(level, state) && !isObviousHazard(level, support);
    }

    private static boolean isObviousHazard(ServerLevel level, BlockState state) {
        if (state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE) || state.is(Blocks.LAVA)
                || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.CACTUS)
                || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.WITHER_ROSE)
                || state.is(Blocks.POWDER_SNOW)) {
            return true;
        }
        return !state.getFluidState().isEmpty();
    }

    private static void safeDrop(ServerLevel level, BlockPos deathPos, Inventory inventory,
            List<Integer> slots, List<ItemStack> items) {
        safeDrop(level, deathPos, inventory, slots, items, 0);
    }

    private static void safeDrop(ServerLevel level, BlockPos deathPos, Inventory inventory,
            List<Integer> slots, List<ItemStack> items, int fromIndex) {
        if (fromIndex >= items.size()) {
            return;
        }
        BlockPos dropPos = findSafeDropPos(level, deathPos);
        if (dropPos == null) {
            return;
        }
        for (int i = fromIndex; i < items.size(); i++) {
            ItemStack stack = items.get(i);
            ItemEntity entity = new ItemEntity(level, dropPos.getX() + 0.5, dropPos.getY() + 0.5,
                    dropPos.getZ() + 0.5, stack.copy());
            entity.setPickUpDelay(40);
            if (!level.addFreshEntity(entity)) {
                continue;
            }
            inventory.setItem(slots.get(i), ItemStack.EMPTY);
        }
    }
}
