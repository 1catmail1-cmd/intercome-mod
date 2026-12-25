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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

public class PanelBlock extends DoorMountedBlock implements EntityBlock {
    public static final EnumProperty<Display> DISPLAY = EnumProperty.create("display", Display.class);

    public PanelBlock(Properties props) {
        super(props, Block.box(3, 1, 14, 13, 15, 16), Block.box(3, 1, 0, 13, 15, 2),
                Block.box(0, 1, 3, 2, 15, 13), Block.box(14, 1, 3, 16, 15, 13));
        registerDefaultState(defaultBlockState().setValue(DISPLAY, Display.IDLE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(DISPLAY);
    }

    @Override
    protected String placementError(Level level, BlockPos pos, BlockState state) {
        String error = super.placementError(level, pos, state);
        if (error != null) return error;
        return DoorLink.findPanel(level, DoorLink.findDoor(level, pos)) != null ? "message.intercom.has_panel" : null;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new IntercomBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return (l, p, s, be) -> {
            if (be instanceof IntercomBlockEntity panel) panel.serverTick(s);
        };
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (placer != null && level.getBlockEntity(pos) instanceof IntercomBlockEntity panel) {
            panel.setOwner(placer.getUUID());
        }
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.has(ModContent.KEY)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof IntercomBlockEntity panel) {
            panel.tryKey(stack);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof IntercomBlockEntity panel) {
            player.openMenu(panel);
        }
        return InteractionResult.SUCCESS;
    }
}
