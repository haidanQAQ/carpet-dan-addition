package com.haidan.carpetdan;

import carpet.patches.EntityPlayerMPFake;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;

import java.util.ArrayDeque;
import java.util.function.BooleanSupplier;

/**
 * Shared, safety-oriented item swapping logic for {@code botToolSwap}.
 *
 * <p>Pickup swaps work only from a real, verified source slot after vanilla
 * {@link Inventory#add(ItemStack)} has actually moved the item. Durability swaps are
 * triggered only from the real damage application point. The outer server callers
 * ({@code ServerPlayerGameMode}, {@code LivingEntity}, {@code Player}) keep a short-lived
 * scope while vanilla runs the complete item use / attack / release path, including
 * component side effects and final hand cleanup; the swap is committed only after that
 * path returns, so a replacement is never overwritten by an outer write-back of the old
 * stack.</p>
 */
public final class BotToolSwapHelper {
    private static final ThreadLocal<ArrayDeque<UseScope>> ACTIVE_USE_SCOPES = new ThreadLocal<>();

    private BotToolSwapHelper() {
    }

    // ---------------------------------------------------------------------
    // Pickup swap
    // ---------------------------------------------------------------------

    /**
     * Replacement for the {@code Inventory.add} call inside
     * {@code ItemEntity.playerTouch}. All off/not-fake/not-tool checks happen before
     * any stack copy or temporary bookkeeping.
     */
    public static boolean handlePickup(Inventory inventory, ItemStack itemStack,
                                       BooleanSupplier vanillaAdd) {
        if (!CarpetDanSettings.botToolSwapEnabled()) {
            return vanillaAdd.getAsBoolean();
        }
        Player player = inventory.player;
        if (!(player.level() instanceof ServerLevel)) {
            return vanillaAdd.getAsBoolean();
        }
        if (!(player instanceof EntityPlayerMPFake)) {
            return vanillaAdd.getAsBoolean();
        }
        if (!isTool(itemStack)) {
            return vanillaAdd.getAsBoolean();
        }
        ItemStack current = inventory.getSelectedItem();
        if (current.isEmpty() || !isTool(current)
                || !sameToolType(current, itemStack) || !isBetter(current, itemStack)) {
            return vanillaAdd.getAsBoolean();
        }

        // The eligibility checks are complete. Capture references/counts only now.
        int selectedSlot = inventory.getSelectedSlot();
        ItemStack[] beforeStacks = new ItemStack[Inventory.INVENTORY_SIZE];
        int[] beforeCounts = new int[Inventory.INVENTORY_SIZE];
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            beforeStacks[slot] = inventory.getItem(slot);
            beforeCounts[slot] = beforeStacks[slot].getCount();
        }
        ItemStack mainBefore = current;
        ItemStack expected = itemStack.copy();
        int expectedCount = expected.getCount();

        boolean added = vanillaAdd.getAsBoolean();
        if (!added) {
            return false;
        }

        int transferred = expectedCount - itemStack.getCount();
        if (transferred <= 0) {
            return true;
        }
        if (inventory.getSelectedSlot() != selectedSlot || inventory.getSelectedItem() != mainBefore) {
            return true;
        }

        int totalMoved = 0;
        int sourceSlot = -1;
        ItemStack sourceStack = ItemStack.EMPTY;
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            ItemStack before = beforeStacks[slot];
            int beforeCount = beforeCounts[slot];
            ItemStack after = inventory.getItem(slot);
            int afterCount = after.getCount();
            boolean sameObject = after == before;
            if (sameObject && afterCount == beforeCount) {
                continue;
            }

            int delta;
            if (sameObject) {
                // Existing stack was topped up; it must still be the same components as the pickup.
                if (before.isEmpty() || afterCount <= beforeCount
                        || !ItemStack.isSameItemSameComponents(after, expected)) {
                    return true;
                }
                delta = afterCount - beforeCount;
            } else {
                // A new slot was filled and must previously have been empty.
                if (!before.isEmpty() || after.isEmpty()
                        || !ItemStack.isSameItemSameComponents(after, expected)) {
                    return true;
                }
                delta = afterCount;
                if (delta <= 0) {
                    return true;
                }
            }

            if (slot == selectedSlot) {
                // The pickup itself landed in the selected slot; there is no separate source.
                return true;
            }
            totalMoved += delta;
            if (sourceSlot < 0 && isTool(after) && after != mainBefore
                    && sameToolType(mainBefore, after) && isBetter(mainBefore, after)
                    && !after.has(DataComponents.EQUIPPABLE)) {
                sourceSlot = slot;
                sourceStack = after;
            }
        }

        if (totalMoved != transferred || sourceSlot < 0) {
            return true;
        }
        // Final identity checks immediately before the slot-to-slot swap.
        if (inventory.getSelectedSlot() != selectedSlot
                || inventory.getSelectedItem() != mainBefore
                || inventory.getItem(sourceSlot) != sourceStack
                || sourceStack.isEmpty()) {
            return true;
        }
        ItemStack oldMain = inventory.getSelectedItem();
        inventory.setItem(sourceSlot, oldMain.isEmpty() ? ItemStack.EMPTY : oldMain);
        inventory.setSelectedItem(sourceStack);
        return true;
    }

    // ---------------------------------------------------------------------
    // Durability swap: use scopes and real damage trigger
    // ---------------------------------------------------------------------

    public static UseScope beginUseIfEligible(Level level, Player player, InteractionHand hand, ItemStack stack) {
        if (hand != InteractionHand.MAIN_HAND) {
            return null;
        }
        return beginScopeIfEligible(level, player, stack);
    }

    public static UseScope beginFinishUseIfEligible(Level level, LivingEntity living, ItemStack stack) {
        return beginScopeIfEligible(level, living, stack);
    }

    public static UseScope beginReleaseUsingIfEligible(Level level, LivingEntity living, ItemStack stack) {
        return beginScopeIfEligible(level, living, stack);
    }

    public static UseScope beginAttackIfEligible(Player player, ItemStack stack) {
        return player == null ? null : beginScopeIfEligible(player.level(), player, stack);
    }

    private static UseScope beginScopeIfEligible(Level level, LivingEntity living, ItemStack stack) {
        if (!CarpetDanSettings.botToolSwapEnabled()) {
            return null;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return null;
        }
        if (!(living instanceof EntityPlayerMPFake bot)) {
            return null;
        }
        if (bot.level() != serverLevel || !isTool(stack)) {
            return null;
        }
        Inventory inventory = bot.getInventory();
        if (inventory.getSelectedItem() != stack
                || bot.isRemoved() || !bot.isAlive() || bot.isDeadOrDying()
                || bot.connection == null || !bot.connection.isAcceptingMessages()) {
            return null;
        }
        UseScope scope = new UseScope(serverLevel, bot, inventory, stack, stack.getItem(),
                inventory.getSelectedSlot(), stack.getMaxDamage());
        pushScope(scope);
        return scope;
    }

    public static void endUse(UseScope scope) {
        ArrayDeque<UseScope> scopes = ACTIVE_USE_SCOPES.get();
        if (scopes == null) {
            return;
        }
        scopes.removeFirstOccurrence(scope);
        if (scopes.isEmpty()) {
            ACTIVE_USE_SCOPES.remove();
        }
    }

    /**
     * Marks the matching active use scope when a real durability loss happened. Returns
     * true when an active scope (valid or not) matched, in which case the immediate
     * swap must not run; the outer use handler decides the final result.
     */
    public static boolean markUseDamaged(ServerLevel level, EntityPlayerMPFake bot, Inventory inventory, ItemStack stack) {
        ArrayDeque<UseScope> scopes = ACTIVE_USE_SCOPES.get();
        if (scopes == null) {
            return false;
        }
        boolean matched = false;
        for (UseScope scope : scopes) {
            if (scope.matchesIdentity(level, bot, inventory, stack)) {
                // Nested scopes for the same stack all wait for the outermost completion.
                scope.damaged = true;
                matched = true;
            }
        }
        return matched;
    }

    private static boolean hasEnclosingScope(UseScope current) {
        ArrayDeque<UseScope> scopes = ACTIVE_USE_SCOPES.get();
        if (scopes == null) {
            return false;
        }
        for (UseScope scope : scopes) {
            if (scope != current && scope.boundToSameStack(current)) {
                return true;
            }
        }
        return false;
    }

    /** Called before {@code ItemStack.applyDamage} writes the new damage value. */
    public static void tryImmediateDurabilitySwap(ServerLevel level, EntityPlayerMPFake bot, Inventory inventory,
                                                  ItemStack self, int newDamage) {
        if (bot.isRemoved() || !bot.isAlive() || bot.isDeadOrDying()) {
            return;
        }
        int maxDamage = self.getMaxDamage();
        if (maxDamage <= 0) {
            return;
        }
        int clampedNew = Math.max(0, Math.min(newDamage, maxDamage));
        int oldDamage = self.getDamageValue();
        if (clampedNew <= oldDamage) {
            return;
        }
        boolean broken = clampedNew >= maxDamage;
        int remaining = maxDamage - clampedNew;
        int threshold = Math.max(1, maxDamage / 10);
        if (!broken && remaining > threshold) {
            return;
        }
        int selectedSlot = inventory.getSelectedSlot();
        int bestSlot = findBestDurabilityCandidate(inventory, selectedSlot, self.getItem(), self,
                broken, remaining, maxDamage);
        if (bestSlot < 0) {
            return;
        }
        swapForDurability(inventory, selectedSlot, self, bestSlot, broken, false);
    }

    public static InteractionResult completeUseResult(UseScope scope, InteractionResult result) {
        if (scope == null || !scope.damaged) {
            return result;
        }
        if (hasEnclosingScope(scope)) {
            // A nested outer use/attack handler must finish its own vanilla write-back first.
            return result;
        }
        if (result instanceof InteractionResult.Success success) {
            ItemStack held = success.heldItemTransformedTo();
            if (held != null && held != scope.tool) {
                // Vanilla converted the item (for example carrot-on-a-stick to fishing rod).
                return result;
            }
        }
        if (!scope.stillValid() || !trySwapForScope(scope, false)) {
            return result;
        }
        ItemStack newHeld = scope.inventory.getSelectedItem();
        if (result instanceof InteractionResult.Success success) {
            return new InteractionResult.Success(success.swingSource(),
                    new InteractionResult.ItemContext(success.wasItemInteraction(), newHeld));
        }
        return result;
    }

    public static ItemStack completeFinishUse(UseScope scope, ItemStack result) {
        if (scope == null || !scope.damaged) {
            return result;
        }
        if (result != scope.tool) {
            // finishUsingItem returned a distinct stack: respect the vanilla conversion.
            return result;
        }
        if (hasEnclosingScope(scope)) {
            return result;
        }
        if (!scope.stillValid() || !trySwapForScope(scope, false)) {
            return result;
        }
        return scope.inventory.getSelectedItem();
    }

    public static void completeReleaseUsing(UseScope scope) {
        if (scope == null || !scope.damaged || hasEnclosingScope(scope)) {
            return;
        }
        if (!scope.stillValid()) {
            return;
        }
        trySwapForScope(scope, false);
    }

    public static void completeAttackScope(UseScope scope) {
        if (scope == null || !scope.damaged || hasEnclosingScope(scope)) {
            return;
        }
        if (!scope.stillValidAfterAttackCleanup()) {
            return;
        }
        trySwapForScope(scope, true);
    }

    private static boolean trySwapForScope(UseScope scope, boolean allowAttackEmptyCleanup) {
        ItemStack stack = scope.tool;
        boolean broken = stack.isEmpty();
        int maxDamage = broken ? scope.maxDamage : stack.getMaxDamage();
        if (maxDamage <= 0) {
            return false;
        }
        int remaining = 0;
        if (!broken) {
            remaining = Math.max(0, maxDamage - stack.getDamageValue());
            int threshold = Math.max(1, maxDamage / 10);
            if (remaining > threshold) {
                return false;
            }
        }
        int bestSlot = findBestDurabilityCandidate(scope.inventory, scope.selectedSlot, scope.toolItem,
                stack, broken, remaining, maxDamage);
        if (bestSlot < 0) {
            return false;
        }
        return swapForDurability(scope.inventory, scope.selectedSlot, stack, bestSlot, broken,
                allowAttackEmptyCleanup);
    }

    private static int findBestDurabilityCandidate(Inventory inventory, int selectedSlot, Item tool,
                                                   ItemStack oldStack, boolean oldBroken,
                                                   int oldRemaining, int oldMaxDamage) {
        int bestSlot = -1;
        int bestRemaining = -1;
        // D-13: normal inventory + hotbar only (0..35); never offhand or equipment slots.
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            if (slot == selectedSlot) {
                continue;
            }
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty() || stack == oldStack || !isTool(stack)
                    || stack.has(DataComponents.EQUIPPABLE) || !stack.is(tool)) {
                continue;
            }
            int stackRemaining = Math.max(0, stack.getMaxDamage() - stack.getDamageValue());
            if (stackRemaining > bestRemaining) {
                bestRemaining = stackRemaining;
                bestSlot = slot;
            }
        }
        if (bestSlot < 0) {
            return -1;
        }
        if (!oldBroken) {
            int margin = Math.max(1, oldMaxDamage / 10);
            if (bestRemaining <= oldRemaining + margin) {
                return -1;
            }
        }
        return bestSlot;
    }

    private static boolean swapForDurability(Inventory inventory, int selectedSlot, ItemStack oldMain,
                                             int sourceSlot, boolean oldBroken, boolean allowAttackEmptyCleanup) {
        if (inventory.getSelectedSlot() != selectedSlot || sourceSlot < 0
                || sourceSlot >= Inventory.INVENTORY_SIZE || sourceSlot == selectedSlot) {
            return false;
        }
        ItemStack currentMain = inventory.getSelectedItem();
        if (oldBroken) {
            // A broken stack can have been replaced with ItemStack.EMPTY by Player's attack cleanup
            // after the old ItemStack reference was consumed; no other hand state is acceptable.
            if (currentMain != oldMain && !(allowAttackEmptyCleanup && currentMain.isEmpty())) {
                return false;
            }
        } else if (currentMain != oldMain) {
            return false;
        }
        ItemStack candidate = inventory.getItem(sourceSlot);
        if (candidate.isEmpty() || candidate == oldMain || !isTool(candidate)
                || candidate.has(DataComponents.EQUIPPABLE)) {
            return false;
        }
        inventory.setItem(sourceSlot, oldBroken ? ItemStack.EMPTY : oldMain);
        inventory.setSelectedItem(candidate);
        return true;
    }

    private static void pushScope(UseScope scope) {
        ArrayDeque<UseScope> scopes = ACTIVE_USE_SCOPES.get();
        if (scopes == null) {
            scopes = new ArrayDeque<>();
            ACTIVE_USE_SCOPES.set(scopes);
        }
        scopes.push(scope);
    }

    public static final class UseScope {
        private final ServerLevel level;
        private final EntityPlayerMPFake bot;
        private final Inventory inventory;
        private final ItemStack tool;
        private final Item toolItem;
        private final int selectedSlot;
        private final int maxDamage;
        private boolean damaged;

        private UseScope(ServerLevel level, EntityPlayerMPFake bot, Inventory inventory, ItemStack tool,
                         Item toolItem, int selectedSlot, int maxDamage) {
            this.level = level;
            this.bot = bot;
            this.inventory = inventory;
            this.tool = tool;
            this.toolItem = toolItem;
            this.selectedSlot = selectedSlot;
            this.maxDamage = maxDamage;
        }

        private boolean matchesIdentity(ServerLevel level, EntityPlayerMPFake bot, Inventory inventory, ItemStack stack) {
            return this.level == level && this.bot == bot && this.inventory == inventory
                    && this.tool == stack && this.selectedSlot == this.inventory.getSelectedSlot()
                    && this.inventory.getSelectedItem() == stack;
        }

        private boolean stillValid() {
            return this.stillValidEnvironment()
                    && this.inventory.getSelectedItem() == this.tool;
        }

        private boolean stillValidAfterAttackCleanup() {
            if (!this.stillValidEnvironment()
                    || this.inventory.getSelectedSlot() != this.selectedSlot) {
                return false;
            }
            ItemStack selected = this.inventory.getSelectedItem();
            return selected == this.tool || (this.tool.isEmpty() && selected.isEmpty());
        }

        private boolean stillValidEnvironment() {
            return this.level == this.bot.level()
                    && this.inventory == this.bot.getInventory()
                    && this.inventory.getSelectedSlot() == this.selectedSlot
                    && !this.bot.isRemoved()
                    && this.bot.isAlive()
                    && !this.bot.isDeadOrDying()
                    && this.bot.connection != null
                    && this.bot.connection.isAcceptingMessages();
        }

        private boolean boundToSameStack(UseScope other) {
            return this.bot == other.bot && this.inventory == other.inventory && this.tool == other.tool;
        }
    }

    // ---------------------------------------------------------------------
    // Original scoring helpers, retained unchanged
    // ---------------------------------------------------------------------

    public static boolean isTool(ItemStack stack) {
        return !stack.isEmpty() && stack.isDamageableItem()
                && !stack.has(DataComponents.EQUIPPABLE);
    }

    public static boolean sameToolType(ItemStack a, ItemStack b) {
        if (ItemStack.isSameItem(a, b)) {
            return true;
        }
        return (a.is(ItemTags.PICKAXES) && b.is(ItemTags.PICKAXES))
                || (a.is(ItemTags.AXES) && b.is(ItemTags.AXES))
                || (a.is(ItemTags.SHOVELS) && b.is(ItemTags.SHOVELS))
                || (a.is(ItemTags.HOES) && b.is(ItemTags.HOES))
                || (a.is(ItemTags.SWORDS) && b.is(ItemTags.SWORDS))
                || (a.getItem() instanceof ShearsItem && b.getItem() instanceof ShearsItem);
    }

    public static boolean isBetter(ItemStack current, ItemStack candidate) {
        boolean currentMending = hasMending(current);
        boolean candidateMending = hasMending(candidate);
        if (currentMending != candidateMending) {
            return candidateMending;
        }
        int currentScore = score(current);
        int candidateScore = score(candidate);
        if (candidateScore != currentScore) {
            return candidateScore > currentScore;
        }
        // Same enchantment total (often both plain): fall back to the material tier.
        return candidate.getMaxDamage() > current.getMaxDamage();
    }

    private static boolean hasMending(ItemStack stack) {
        ItemEnchantments enchantments = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        for (Holder<Enchantment> enchantment : enchantments.keySet()) {
            if (enchantment.is(Enchantments.MENDING)) {
                return enchantments.getLevel(enchantment) > 0;
            }
        }
        return false;
    }

    private static int score(ItemStack stack) {
        ItemEnchantments enchantments = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        int total = 0;
        for (var entry : enchantments.entrySet()) {
            int level = entry.getIntValue();
            if (entry.getKey().is(EnchantmentTags.CURSE)) {
                total -= 10 * level;
            } else {
                total += level;
            }
        }
        return total;
    }
}
