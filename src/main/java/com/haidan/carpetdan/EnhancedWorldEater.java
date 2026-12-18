package com.haidan.carpetdan;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

import java.util.Optional;
import java.util.Set;

/**
 * Data shared by the {@code enhancedWorldEater} rule and its explosion-calculator mixin.
 *
 * <p>Only blocks that vanilla makes explosion-proof are touched: everything with a blast
 * resistance below {@link #THRESHOLD} is already destroyed by a normal TNT blast and is left
 * alone, so the rule never makes an easy block harder to blow up. The rule is applied only to
 * explosions whose direct source is a {@code PrimedTnt}; creeper, bed, respawn-anchor and other
 * explosions keep vanilla behaviour.</p>
 */
public final class EnhancedWorldEater {
    /**
     * Vanilla's "is this block explosion-proof" line. Stone is 6, obsidian and ancient debris are
     * 1200, and everything at or above 17 needs more than a normal explosion to break.
     */
    public static final float THRESHOLD = 17.0F;

    /**
     * Blocks whose destruction would break the world, the way back or server administration,
     * kept explosion-proof whatever the rule says.
     */
    private static final Set<Block> EXEMPT = Set.of(
            Blocks.BEDROCK,
            Blocks.ANVIL,
            Blocks.CHIPPED_ANVIL,
            Blocks.DAMAGED_ANVIL,
            Blocks.END_PORTAL_FRAME,
            Blocks.END_PORTAL,
            Blocks.END_GATEWAY,
            Blocks.COMMAND_BLOCK,
            Blocks.CHAIN_COMMAND_BLOCK,
            Blocks.REPEATING_COMMAND_BLOCK,
            Blocks.BARRIER,
            Blocks.STRUCTURE_BLOCK,
            Blocks.JIGSAW,
            Blocks.LIGHT,
            Blocks.TEST_BLOCK,
            Blocks.TEST_INSTANCE_BLOCK
    );

    private EnhancedWorldEater() {
    }

    public static boolean isExempt(Block block) {
        return EXEMPT.contains(block);
    }

    /**
     * Applies the rule to the vanilla block/fluid resistance calculation while preserving the
     * fluid's own resistance and all higher-level custom damage calculators.
     */
    public static Optional<Float> adjustExplosionResistance(BlockState state, FluidState fluid,
            Optional<Float> vanilla) {
        if (!CarpetDanSettings.enhancedWorldEaterEnabled() || vanilla.isEmpty()) {
            return vanilla;
        }
        float total = vanilla.get();
        if (total < THRESHOLD) {
            return vanilla;
        }
        Block block = state.getBlock();
        float blockResistance = block.getExplosionResistance();
        if (blockResistance < THRESHOLD || EXEMPT.contains(block)) {
            return vanilla;
        }
        float adjusted = Math.max(CarpetDanSettings.enhancedWorldEaterResistance(), fluid.getExplosionResistance());
        return Optional.of(adjusted);
    }
}
