// SPDX-License-Identifier: LGPL-3.0-only
// Adapted for Dan Addition (MC 26.3) from Carpet IGNY Addition, contributors:
// https://github.com/liuyuexiaoyu1/Carpet-Igny-Addition/tree/628ee65
package com.haidan.carpetdan.igny;

import com.haidan.carpetdan.CarpetDanSettings;
import com.haidan.carpetdan.igny.adapter.*;
import com.haidan.carpetdan.mixin.igny.BeaconBlockEntityAccessor;
import com.haidan.carpetdan.igny.api.BlockProtocolStateAdapter;
import com.haidan.carpetdan.igny.api.ItemStackProtocolDataAdapter;
import com.haidan.carpetdan.igny.api.MultiStageBlockProtocolStateAdapter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

import static com.haidan.carpetdan.igny.EasyPlaceExtraProtocolHelper.decodeProtocolValueFromHitDim;
import static com.haidan.carpetdan.igny.EasyPlaceExtraProtocolHelper.getRelativeHitZ;
import static com.haidan.carpetdan.igny.EasyPlaceExtraProtocolHelper.isProtocol;

public class BetterEasyPlaceProtocolHandler {
    public static final long EASY_PLACE_RAIL_BLOCK_NO_SHAPE_UPDATE = 1L;

    private static final Map<Class<? extends Block>, BlockProtocolStateAdapter> ADAPTERS = new HashMap<>();


    static {
        register(BannerBlock.class, new BannerBlockProtocolAdapter());
        register(BeaconBlock.class, new BeaconBlockProtocolAdapter());
        register(BellBlock.class, new BellBlockProtocolAdapter());
        register(CampfireBlock.class, new CampfireBlockProtocolAdapter());
        register(CandleBlock.class, new CandleBlockProtocolAdapter());
        register(CeilingHangingSignBlock.class, new CeilingHangingSignBlockProtocolAdapter());
        register(CommandBlock.class, new CommandBlockProtocolAdapter());
        register(ComparatorBlock.class, new ComparatorBlockProtocolAdapter());
        register(BaseCoralWallFanBlock.class, new CoralWallFanBlockProtocolAdapter());
        register(DaylightDetectorBlock.class, new DaylightDetectorBlockProtocolAdapter());
        register(FaceAttachedHorizontalDirectionalBlock.class, new FaceAttachedHorizontalDirectionalBlockProtocolAdapter());
        register(HugeMushroomBlock.class, new HugeMushroomBlockProtocolAdapter());
        register(JigsawBlock.class, new JigsawBlockProtocolAdapter());
        register(LanternBlock.class, new LanternBlockProtocolAdapter());
        register(LeverBlock.class, new LeverBlockProtocolAdapter());
        register(LightBlock.class, new LightBlockProtocolAdapter());
        register(MultifaceBlock.class, new MultifaceBlockProtocolAdapter());
        register(NoteBlock.class, new NoteBlockProtocolAdapter());
        register(PistonBaseBlock.class, new PistonBaseBlockProtocolAdapter());
        register(RailBlock.class, new RailBlockProtocolAdapter());
        register(RedstoneWireBlock.class, new RedStoneWireBlockProtocolAdapter());
        register(RedstoneLampBlock.class, new RedstoneLampBlockProtocolAdapter());
        register(RepeaterBlock.class, new RepeaterBlockProtocolAdapter());
        register(SeaPickleBlock.class, new SeaPickleBlockProtocolAdapter());
        register(SkullBlock.class, new SkullBlockProtocolAdapter());
        register(SnowLayerBlock.class, new SnowLayerBlockProtocolAdapter());
        register(StairBlock.class, new StairBlockProtocolAdapter());
        register(SignBlock.class, new StandingSignBlockProtocolAdapter());
        register(WallHangingSignBlock.class, new CeilingHangingSignBlockProtocolAdapter());
        register(StructureBlock.class, new StructureBlockProtocolAdapter());
        register(TurtleEggBlock.class, new TurtleEggBlockProtocolAdapter());
        register(VineBlock.class, new VineBlockProtocolAdapter());
        register(CopperBulbBlock.class, new CopperBulbBlockProtocolAdapter());
        register(CrafterBlock.class, new CrafterBlockProtocolAdapter());
        register(FlowerBedBlock.class, new FlowerBedBlockProtocolAdapter());
        register(HorizontalDirectionalBlock.class, new HorizontalDirectionalBlockProtocolAdapter());
        register(HopperBlock.class, new HopperBlockProtocolAdapter());
        register(WallBlock.class, new WallBlockProtocolAdapter());
        register(DetectorRailBlock.class, new DetectorRailBlockProtocolAdapter());
    }

    private BetterEasyPlaceProtocolHandler() {}

    public static boolean isRuleEnabled() {
        return CarpetDanSettings.betterEasyPlaceProtocol;
    }

    public static boolean isEasyPlaceState() {
        return PlacementScope.CURRENT.isBound() && PlacementScope.CURRENT.get().better;
    }

    public static BlockPos getPlaceTargetPos() {
        return PlacementScope.CURRENT.get().pos;
    }

    public static Block getPlaceTargetBlock() {
        return PlacementScope.CURRENT.get().block;
    }

    public static boolean hasPlaceFlag(long flag) {
        return isEasyPlaceState() && (PlacementScope.CURRENT.get().flags & flag) == flag;
    }

    public static void setPlaceFlag(long flag) {
        if (isEasyPlaceState()) PlacementScope.CURRENT.get().flags |= flag;
    }

    private static void register(Class<? extends Block> blockClass, BlockProtocolStateAdapter adapter) {
        ADAPTERS.put(blockClass, adapter);
    }

    public static @Nullable BlockProtocolStateAdapter getAdapter(Block block) {
        for (Class<?> cls = block.getClass(); cls != null && cls != Block.class; cls = cls.getSuperclass()) {
            BlockProtocolStateAdapter adapter = ADAPTERS.get(cls);
            if (adapter != null) {
                return adapter;
            }
        }
        return null;
    }

    public static @Nullable BlockState decodePlacementState(Block block, BlockPlaceContext context, @Nullable BlockState baseState) {
        if (!isRuleEnabled()) return null;
        if (baseState == null) return null;

        double relativeHitZ = getRelativeHitZ(context.getClickLocation(), context.getClickedPos());
        if (isProtocol(relativeHitZ)) {
            int additionValue = decodeProtocolValueFromHitDim(relativeHitZ);
            BlockProtocolStateAdapter adapter = getAdapter(block);
            if (adapter != null) {
                BlockState applied = adapter.igny$fromProtocolValue(additionValue, baseState, context);
                if (applied == null && adapter instanceof MultiStageBlockProtocolStateAdapter) return null;
                if (applied != null) baseState = applied;
            }
            if (baseState.getBlock() instanceof SculkShriekerBlock) {
                baseState = baseState.setValue(SculkShriekerBlock.CAN_SUMMON, false);
            }
        }
        return baseState;
    }

    public static @Nullable BlockState decodeAttachablePlacementState(Block standingBlock, Block wallBlock, BlockPlaceContext context) {
        if (!isRuleEnabled()) return null;

        BlockState baseState = null;
        if (context.getClickedFace().getAxis() != Direction.Axis.Y) {
            baseState = wallBlock.getStateForPlacement(context);
        }
        if (baseState == null) {
            baseState = standingBlock.getStateForPlacement(context);
        }
        if (baseState == null) {
            return null;
        }

        double relativeHitZ = getRelativeHitZ(context.getClickLocation(), context.getClickedPos());
        if (!isProtocol(relativeHitZ)) {
            return baseState;
        }
        int additionValue = decodeProtocolValueFromHitDim(relativeHitZ);
        BlockProtocolStateAdapter adapter = getAdapter(baseState.getBlock());
        if (adapter != null) {
            BlockState applied = adapter.igny$fromProtocolValue(additionValue, baseState, context);
            if (applied != null) {
                baseState = applied;
            }
            if (baseState.getBlock() instanceof SculkShriekerBlock) {
                baseState = baseState.setValue(SculkShriekerBlock.CAN_SUMMON, false);
            }
        }
        return baseState;
    }

    public static @Nullable ItemStack applyItemStackProtocolData(ItemStack stack, BlockPlaceContext context) {
        if (!isRuleEnabled()) return null;
        if (!(stack.getItem() instanceof BlockItem blockItem)) return null;
        BlockProtocolStateAdapter adapter = getAdapter(blockItem.getBlock());
        if (!(adapter instanceof ItemStackProtocolDataAdapter itemStackProtocolDataAdapter)) return null;

        double relativeHitZ = getRelativeHitZ(context.getClickLocation(), context.getClickedPos());
        if (!isProtocol(relativeHitZ)) return null;

        int protocolAdditionValue = decodeProtocolValueFromHitDim(relativeHitZ);
        return itemStackProtocolDataAdapter.igny$fromProtocolValueAddition(protocolAdditionValue, stack);
    }

    public static int encodeSignAttributesFromTag(net.minecraft.nbt.CompoundTag tag) {
        if (tag == null) {
            return 0;
        }
        int bits = 0;
        bits |= encodeSignTextFromTag(tag, "front_text", 0b10_0000, 6);
        bits |= encodeSignTextFromTag(tag, "back_text", 0b1000_0000_0000, 12);
        if (tag.getBoolean("is_waxed").orElse(false)) bits |= 0b100_0000_0000;
        return bits;
    }

    private static int encodeSignTextFromTag(net.minecraft.nbt.CompoundTag tag, String key, int glowingBit, int colorShift) {
        int bits = 0;
        net.minecraft.nbt.CompoundTag text = tag.getCompound(key).orElse(null);
        if (text != null && !text.isEmpty()) {
            if (text.getBoolean("has_glowing_text").orElse(false)) bits |= glowingBit;
            String colorName = text.getString("color").orElse("");
            for (net.minecraft.world.item.DyeColor c : net.minecraft.world.item.DyeColor.values()) {
                if (c.getName().equals(colorName)) {
                    bits |= (c.ordinal() & 0b1111) << colorShift;
                    break;
                }
            }
        }
        return bits;
    }

    public static int encodeBlockEntityProtocolAddition(BlockEntity blockEntity) {
        if (blockEntity instanceof net.minecraft.world.level.block.entity.CrafterBlockEntity crafterBlockEntity) {
            int bits = 0;
            for (int i = 0; i < 9; ++i) {
                if (crafterBlockEntity.isSlotDisabled(i)) {
                    bits |= (1 << i);
                }
            }
            return (bits & 0b0001_1111_1111) << 4;
        }
        if (blockEntity instanceof net.minecraft.world.level.block.entity.BeaconBlockEntity beaconBlockEntity) {
            BeaconBlockEntityAccessor accessor = (BeaconBlockEntityAccessor) beaconBlockEntity;
            return BeaconBlockProtocolAdapter.encodeEffects(accessor.igny$getPrimaryPower(), accessor.igny$getSecondaryPower());
        }
        if (blockEntity instanceof net.minecraft.world.level.block.entity.SignBlockEntity signBlockEntity) {
            int bits = 0;
            net.minecraft.world.level.block.entity.SignText frontText = signBlockEntity.getText(net.minecraft.world.level.block.entity.SignTextSlot.FRONT);
            if (frontText.hasGlowingText()) bits |= 0b10_0000;
            bits |= (frontText.getColor().ordinal() & 0b1111) << 6;
            net.minecraft.world.level.block.entity.SignText backText = signBlockEntity.getText(net.minecraft.world.level.block.entity.SignTextSlot.BACK);
            if (backText.hasGlowingText()) bits |= 0b1000_0000_0000;
            bits |= (backText.getColor().ordinal() & 0b1111) << 12;
            if (signBlockEntity.isWaxed()) bits |= 0b100_0000_0000;
            return bits;
        }
        return 0;
    }

    public static int encodeBlockEntityNbtProtocolAddition(@Nullable net.minecraft.nbt.CompoundTag tag) {
        if (tag == null) {
            return 0;
        }
        return tag.contains("front_text") ? encodeSignAttributesFromTag(tag) : 0;
    }
}
