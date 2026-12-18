package com.haidan.carpetdan;

import net.minecraft.world.entity.MobCategory;

/**
 * Independent natural-spawn gate for {@code noBatSpawning} and {@code noAquaticSpawning}.
 *
 * <p>Never touches Carpet's {@code SpawnReporter.spawn_tries}; the Carpet multiplier and manual
 * {@code /spawn rates} changes remain intact. The mixin only short-circuits the vanilla natural
 * spawn callback for the selected categories, so spawn eggs, spawners and commands are unaffected.</p>
 */
public final class SpawnRateControl {
    private SpawnRateControl() {
    }

    public static boolean blocksNaturalSpawning(MobCategory category) {
        if (category == MobCategory.AMBIENT) {
            return CarpetDanSettings.noBatSpawningEnabled();
        }
        return isAquatic(category) && CarpetDanSettings.noAquaticSpawningEnabled();
    }

    private static boolean isAquatic(MobCategory category) {
        return category == MobCategory.WATER_CREATURE
                || category == MobCategory.WATER_AMBIENT
                || category == MobCategory.UNDERGROUND_WATER_CREATURE
                || category == MobCategory.AXOLOTLS;
    }
}
