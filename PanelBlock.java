package com.intercom;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

public class PanelBlock extends DoorMountedBlock implements EntityBlock {
    public static final EnumProperty<Display> DISPLAY = EnumProperty.create("display", Display.class);

    public PanelBlock(BlockBehaviour.Properties properties) {
        super(
            properties,
            Block.box(3.0, 2.0, 14.0, 13.0, 15.0, 16.0),
            Block.box(3.0, 2.0, 0.0, 13.0, 15.0, 2.0),
            Block.box(0.0, 2.0, 3.0, 2.0, 15.0, 13.0),
            Block.box(14.0, 2.0, 3.0, 16.0, 15.0, 13.0)
        );
        this.registerDefaultState(this.defaultBlockState().setValue(DISPLAY, Display.IDLE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(DISPLAY);
    }

    @Override
    protected String placementError(Level level, BlockPos pos, BlockState state) {
        String base = super.placementError(level, pos, state);
        if (base != null) {
            return base;
        }
        BlockPos door = DoorLink.findDoor(level, pos);
        if (door != null && DoorLink.findPanel(level, door) != null) {
            return "message.intercom.has_panel";
        }
        return null;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new IntercomBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != ModContent.PANEL_ENTITY) {
            return null;
        }
        return (lvl, p, s, be) -> ((IntercomBlockEntity) be).serverTick(s);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (placer != null && level.getBlockEntity(pos) instanceof IntercomBlockEntity be) {
            be.setOwner(placer.getUUID());
        }
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.has(ModContent.KEY)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof IntercomBlockEntity be) {
            be.tryKey(stack);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof IntercomBlockEntity be) {
            player.openMenu(be);
        }
        return InteractionResult.SUCCESS;
    }
}
