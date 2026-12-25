package com.intercom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;

public final class DoorLink {
    private static final int[][] NEAR = {
        {0, -1}, {1, 0}, {0, 1}, {-1, 0},
        {1, -1}, {1, 1}, {-1, 1}, {-1, -1}
    };

    private DoorLink() {
    }

    public static BlockPos findDoor(Level level, BlockPos pos) {
        for (int dy = 0; dy >= -1; dy--) {
            for (int[] d : NEAR) {
                BlockPos p = pos.offset(d[0], dy, d[1]);
                BlockState s = level.getBlockState(p);
                if (s.getBlock() instanceof DoorBlock) {
                    return lower(s, p);
                }
            }
        }
        return null;
    }

    public static BlockPos findPanel(Level level, BlockPos doorPos) {
        for (int dy = 0; dy <= 2; dy++) {
            for (int[] d : NEAR) {
                BlockPos p = doorPos.offset(d[0], dy, d[1]);
                if (level.getBlockState(p).getBlock() instanceof PanelBlock
                    && doorPos.equals(findDoor(level, p))) {
                    return p;
                }
            }
        }
        return null;
    }

    public static Direction side(BlockState doorState, BlockPos doorPos, BlockState partState, BlockPos partPos) {
        Direction doorFacing = doorState.getValue(DoorBlock.FACING);
        Direction partFacing = partState.getValue(DoorMountedBlock.FACING);
        if (partFacing.getAxis() == doorFacing.getAxis()) {
            return partFacing;
        }
        int dot = (partPos.getX() - doorPos.getX()) * doorFacing.getStepX()
            + (partPos.getZ() - doorPos.getZ()) * doorFacing.getStepZ();
        return dot > 0 ? doorFacing : (dot < 0 ? doorFacing.getOpposite() : null);
    }

    public static boolean isOpen(Level level, BlockPos doorPos) {
        BlockState s = level.getBlockState(doorPos);
        return s.getBlock() instanceof DoorBlock && s.getValue(DoorBlock.OPEN);
    }

    public static void setDoor(Level level, BlockPos doorPos, boolean open) {
        BlockState s = level.getBlockState(doorPos);
        if (s.getBlock() instanceof DoorBlock door) {
            door.setOpen(null, level, s, doorPos, open);
        }
    }

    public static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        if (player.isSpectator() || (player.isSecondaryUseActive() && !player.getItemInHand(hand).isEmpty())) {
            return InteractionResult.PASS;
        }
        BlockState state = level.getBlockState(hit.getBlockPos());
        if (!(state.getBlock() instanceof DoorBlock) || state.getValue(DoorBlock.OPEN)) {
            return InteractionResult.PASS;
        }
        BlockPos door = lower(state, hit.getBlockPos());
        BlockPos panel = findPanel(level, door);
        if (panel == null) {
            return InteractionResult.PASS;
        }
        Direction out = side(level.getBlockState(door), door, level.getBlockState(panel), panel);
        if (out == null) {
            return InteractionResult.PASS;
        }
        Direction facing = state.getValue(DoorBlock.FACING);
        double dx = player.getX() - (door.getX() + 0.5 - facing.getStepX() * 0.40625);
        double dz = player.getZ() - (door.getZ() + 0.5 - facing.getStepZ() * 0.40625);
        if (dx * out.getStepX() + dz * out.getStepZ() <= 0.0) {
            return InteractionResult.PASS;
        }
        level.playSound(player, door, ModSounds.ERROR, SoundSource.BLOCKS, 0.7f, 1.0f);
        return InteractionResult.FAIL;
    }

    private static BlockPos lower(BlockState state, BlockPos pos) {
        return state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
    }
}
