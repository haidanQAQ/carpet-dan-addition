package com.haidan.carpetdan;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.Set;

/**
 * Data shared by the {@code enhancedWorldEater} rule and its mixin.
 *
 * <p>Only blocks that vanilla makes explosion-proof are touched: everything with a blast
 * resistance below {@link #THRESHOLD} is already destroyed by a normal TNT blast and is left
 * alone, so the rule never makes an easy block harder to blow up.</p>
 */
public final class EnhancedWorldEater {
    /**
     * Vanilla's "is this block explosion-proof" line. Stone is 6, obsidian and ancient debris are
     * 1200, and everything at or above 17 needs more than a normal explosion to break.
     */
    public static final float THRESHOLD = 17.0F;

    /**
     * Blocks whose destruction would break the world or the way back, kept explosion-proof
     * whatever the rule says.
     */
    private static final Set<Block> EXEMPT = Set.of(
            Blocks.BEDROCK,
            Blocks.ANVIL,
            Blocks.CHIPPED_ANVIL,
            Blocks.DAMAGED_ANVIL,
            Blocks.END_PORTAL_FRAME,
            Blocks.END_PORTAL,
            Blocks.END_GATEWAY
    );

    private EnhancedWorldEater() {
    }

    public static boolean isExempt(Block block) {
        return EXEMPT.contains(block);
    }

    /**
     * Returns the resistance {@code block} should report instead of its vanilla one, or
     * {@code vanilla} when the rule does not apply to it.
     */
    public static float adjust(Block block, float vanilla) {
        if (!CarpetDanSettings.enhancedWorldEaterEnabled() || vanilla < THRESHOLD || EXEMPT.contains(block)) {
            return vanilla;
        }
        return CarpetDanSettings.enhancedWorldEaterResistance();
    }
}
