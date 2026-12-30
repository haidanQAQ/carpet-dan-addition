package com.haidan.carpetdan;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundUpdateRecipesPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SelectableRecipe;
import net.minecraft.world.item.crafting.SelectableRecipe.SingleInputEntry;
import net.minecraft.world.item.crafting.SelectableRecipe.SingleInputSet;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.item.crafting.display.SlotDisplay;

/** 只扩展原版切石机的可选列表，不改动数据包或其他配方类型。 */
public final class EnhancedStonecutter {
    private final List<SingleInputEntry<StonecutterRecipe>> entries;
    private final SingleInputSet<StonecutterRecipe> base;
    private final FeatureFlagSet features;

    private EnhancedStonecutter(SingleInputSet<StonecutterRecipe> base, FeatureFlagSet features) {
        this.base = base;
        this.features = features;
        entries = new ArrayList<>(base.entries());

        // 每组只取 waxed 的四个阶段，不能跨组，尤其不能逆转铜块切制的 1:4 配方。
        for (var family : List.of(
                Items.COPPER_BLOCK, Items.CHISELED_COPPER, Items.CUT_COPPER,
                Items.CUT_COPPER_STAIRS, Items.CUT_COPPER_SLAB, Items.COPPER_BARS,
                Items.COPPER_CHAIN, Items.LIGHTNING_ROD, Items.COPPER_DOOR,
                Items.COPPER_TRAPDOOR, Items.COPPER_LANTERN, Items.COPPER_GRATE,
                Items.COPPER_BULB, Items.COPPER_CHEST, Items.COPPER_GOLEM_STATUE)) {
            var stages = family.waxed();
            stages.forEach(from -> stages.forEach(to -> {
                if (from != to) add(from, to);
            }));
        }

        // 仅允许原版一对一去皮；同树种的原木与六面树皮木也不能互换。
        pair(Items.OAK_LOG, Items.STRIPPED_OAK_LOG);
        pair(Items.SPRUCE_LOG, Items.STRIPPED_SPRUCE_LOG);
        pair(Items.BIRCH_LOG, Items.STRIPPED_BIRCH_LOG);
        pair(Items.JUNGLE_LOG, Items.STRIPPED_JUNGLE_LOG);
        pair(Items.ACACIA_LOG, Items.STRIPPED_ACACIA_LOG);
        pair(Items.CHERRY_LOG, Items.STRIPPED_CHERRY_LOG);
        pair(Items.DARK_OAK_LOG, Items.STRIPPED_DARK_OAK_LOG);
        pair(Items.PALE_OAK_LOG, Items.STRIPPED_PALE_OAK_LOG);
        pair(Items.MANGROVE_LOG, Items.STRIPPED_MANGROVE_LOG);
        pair(Items.POPLAR_LOG, Items.STRIPPED_POPLAR_LOG);
        pair(Items.CRIMSON_STEM, Items.STRIPPED_CRIMSON_STEM);
        pair(Items.WARPED_STEM, Items.STRIPPED_WARPED_STEM);
        pair(Items.OAK_WOOD, Items.STRIPPED_OAK_WOOD);
        pair(Items.SPRUCE_WOOD, Items.STRIPPED_SPRUCE_WOOD);
        pair(Items.BIRCH_WOOD, Items.STRIPPED_BIRCH_WOOD);
        pair(Items.JUNGLE_WOOD, Items.STRIPPED_JUNGLE_WOOD);
        pair(Items.ACACIA_WOOD, Items.STRIPPED_ACACIA_WOOD);
        pair(Items.CHERRY_WOOD, Items.STRIPPED_CHERRY_WOOD);
        pair(Items.DARK_OAK_WOOD, Items.STRIPPED_DARK_OAK_WOOD);
        pair(Items.PALE_OAK_WOOD, Items.STRIPPED_PALE_OAK_WOOD);
        pair(Items.MANGROVE_WOOD, Items.STRIPPED_MANGROVE_WOOD);
        pair(Items.POPLAR_WOOD, Items.STRIPPED_POPLAR_WOOD);
        pair(Items.CRIMSON_HYPHAE, Items.STRIPPED_CRIMSON_HYPHAE);
        pair(Items.WARPED_HYPHAE, Items.STRIPPED_WARPED_HYPHAE);
        pair(Items.BAMBOO_BLOCK, Items.STRIPPED_BAMBOO_BLOCK);
    }

    public static SingleInputSet<StonecutterRecipe> extend(SingleInputSet<StonecutterRecipe> base, FeatureFlagSet features) {
        return new SingleInputSet<>(List.copyOf(new EnhancedStonecutter(base, features).entries));
    }

    private void pair(Item normal, Item stripped) {
        add(normal, stripped);
        add(stripped, normal);
    }

    private void add(Item from, Item to) {
        if (!from.isEnabled(features) || !to.isEnabled(features)) return;
        // 数据包的同输入、同输出配方优先，即使其数量或组件不同。
        for (var existing : base.entries()) {
            var display = existing.recipe().optionDisplay();
            if (((display instanceof SlotDisplay.ItemStackSlotDisplay stack && stack.stack().item().value() == to)
                    || (display instanceof SlotDisplay.ItemSlotDisplay item && item.item().value() == to))
                    && existing.input().acceptsItem(from.builtInRegistryHolder())) return;
        }
        String path = "stonecutting/" + BuiltInRegistries.ITEM.getKey(from).getPath()
                + "_to_" + BuiltInRegistries.ITEM.getKey(to).getPath();
        var key = ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(CarpetDanAddition.MOD_ID, path));
        StonecutterRecipe recipe = new StonecutterRecipe(new Recipe.CommonInfo(false), Ingredient.of(from), new ItemStackTemplate(to)) {
            @Override
            public ItemStack assemble(SingleRecipeInput input) {
                // 保留改名、容器内容等组件；扣料和批量取出仍由原版菜单负责。
                return input.item().is(from) ? input.item().transmuteCopy(to, 1) : ItemStack.EMPTY;
            }

            @Override
            public boolean isSpecial() {
                return true; // 动态菜单配方不写入玩家配方书
            }
        };
        var holder = new RecipeHolder<>(key, recipe);
        entries.add(new SingleInputEntry<>(recipe.input(), new SelectableRecipe<>(recipe.resultDisplay(), Optional.of(holder))));
    }

    public static void closeMenus(PlayerList players) {
        for (var player : players.getPlayers()) {
            if (player.containerMenu instanceof StonecutterMenu) player.closeContainer();
        }
    }

    public static void sync(PlayerList players) {
        closeMenus(players);
        var manager = players.getServer().getRecipeManager();
        players.broadcastAll(new ClientboundUpdateRecipesPacket(manager.getSynchronizedItemProperties(),
                manager.getSynchronizedStonecutterRecipes()));
    }
}
