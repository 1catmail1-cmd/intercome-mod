package com.intercom;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class ExitButtonBlock extends DoorMountedBlock {
    public ExitButtonBlock(Properties props) {
        super(props, Block.box(5, 6, 14, 11, 12, 16), Block.box(5, 6, 0, 11, 12, 2),
                Block.box(0, 6, 5, 2, 12, 11), Block.box(14, 6, 5, 16, 12, 11));
    }

    @Override
    protected String placementError(Level level, BlockPos pos, BlockState state) {
        String error = super.placementError(level, pos, state);
        if (error != null) return error;
        BlockPos door = DoorLink.findDoor(level, pos);
        BlockPos panel = DoorLink.findPanel(level, door);
        if (panel == null) return null;
        BlockState doorState = level.getBlockState(door);
        boolean sameSide = DoorLink.side(doorState, door, state, pos)
                == DoorLink.side(doorState, door, level.getBlockState(panel), panel);
        return sameSide ? "message.intercom.inside_only" : null;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            BlockPos door = DoorLink.findDoor(level, pos);
            if (door != null) {
                DoorLink.setDoor(level, door, true);
                level.playSound(null, pos, SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.BLOCKS, 0.8f, 1.4f);
                level.scheduleTick(pos, this, 100);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockPos door = DoorLink.findDoor(level, pos);
        if (door != null) DoorLink.setDoor(level, door, false);
    }
}
