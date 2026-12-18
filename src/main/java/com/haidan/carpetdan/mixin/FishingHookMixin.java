package com.haidan.carpetdan.mixin;

import com.haidan.carpetdan.CarpetDanSettings;
import com.haidan.carpetdan.FishingLootContext;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * IMBA mode: retrieve() always uses the treasure loot table. In true mode, the active
 * open-water context is scoped to the actual fishing loot roll so outside predicate checks
 * are never affected.
 */
@Mixin(FishingHook.class)
public abstract class FishingHookMixin {
    @WrapOperation(
            method = "retrieve",
            at = @At(
                    value = "FIELD",
                    target = "Lnet/minecraft/world/level/storage/loot/BuiltInLootTables;FISHING:Lnet/minecraft/resources/ResourceKey;"
            )
    )
    private static ResourceKey<LootTable> dan$useTreasureTable(Operation<ResourceKey<LootTable>> original) {
        return CarpetDanSettings.onlyTreasure()
                ? BuiltInLootTables.FISHING_TREASURE
                : original.call();
    }

    @WrapOperation(
            method = "retrieve",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/storage/loot/LootTable;getRandomItems"
            )
    )
    private ObjectArrayList<ItemStack> dan$scopeFishingLoot(LootTable table, LootParams params,
                                                           Operation<ObjectArrayList<ItemStack>> original) {
        if (!CarpetDanSettings.ignoreOpenWater() || CarpetDanSettings.onlyTreasure()) {
            return original.call(table, params);
        }
        try (FishingLootContext.Scope ignored = FishingLootContext.open()) {
            return original.call(table, params);
        }
    }
}
