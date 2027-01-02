package com.haidan.carpetdan;

import carpet.CarpetSettings;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;

public final class LegacyShulkerBoxes {
    private LegacyShulkerBoxes() {}

    // 不修改全局最大堆叠数，否则容器 setItem 会把已经合并的一组截成一个。
    public static boolean applies(ItemStack stack) {
        return CarpetDanSettings.legacyStackableShulkerBoxes && CarpetSettings.shulkerBoxStackSize > 1
                && stack.getItem() instanceof BlockItem block && block.getBlock() instanceof ShulkerBoxBlock
                && stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).size() == 0;
    }
}
