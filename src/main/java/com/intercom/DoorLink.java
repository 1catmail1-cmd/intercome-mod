package com.intercom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Door <-> panel linking. Derived only from block states, so client and server agree
 * without syncing the block entity (which holds secret codes).
 */
public final class DoorLink {
    private static final int[][] NEAR = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}, {1, -1}, {1, 1}, {-1, 1}, {-1, -1}};

    /** Lower half of the door next to a mounted block, or null. */
    public static BlockPos findDoor(Level level, BlockPos pos) {
        for (int dy = 0; dy >= -1; dy--) {
            for (int[] o : NEAR) {
                BlockPos p = pos.offset(o[0], dy, o[1]);
                BlockState s = level.getBlockState(p);
                if (s.getBlock() instanceof DoorBlock) return lower(s, p);
            }
        }
        return null;
    }

    /** Position of the panel linked to this door, or null. */
    public static BlockPos findPanel(Level level, BlockPos door) {
        for (int dy = 0; dy <= 2; dy++) {
            for (int[] o : NEAR) {
                BlockPos p = door.offset(o[0], dy, o[1]);
                if (level.getBlockState(p).getBlock() instanceof PanelBlock && door.equals(findDoor(level, p))) return p;
            }
        }
        return null;
    }

    /** Which side of the door a mounted block serves. */
    public static Direction side(BlockState door, BlockPos doorPos, BlockState mounted, BlockPos pos) {
        Direction axis = door.getValue(DoorBlock.FACING);
        Direction face = mounted.getValue(DoorMountedBlock.FACING);
        if (face.getAxis() == axis.getAxis()) return face;
        int d = (pos.getX() - doorPos.getX()) * axis.getStepX() + (pos.getZ() - doorPos.getZ()) * axis.getStepZ();
        return d > 0 ? axis : d < 0 ? axis.getOpposite() : null;
    }

    public static void setDoor(Level level, BlockPos pos, boolean open) {
        BlockState s = level.getBlockState(pos);
        if (s.getBlock() instanceof DoorBlock door) door.setOpen(null, level, s, pos, open);
    }

    public static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        if (player.isSpectator() || (player.isSecondaryUseActive() && !player.getItemInHand(hand).isEmpty())) {
            return InteractionResult.PASS;
        }
        BlockState state = level.getBlockState(hit.getBlockPos());
        if (!(state.getBlock() instanceof DoorBlock) || state.getValue(DoorBlock.OPEN)) return InteractionResult.PASS;

        BlockPos door = lower(state, hit.getBlockPos());
        BlockPos panel = findPanel(level, door);
        if (panel == null) return InteractionResult.PASS;

        Direction out = side(level.getBlockState(door), door, level.getBlockState(panel), panel);
        if (out == null) return InteractionResult.PASS;

        // A closed door sits on the edge opposite to its FACING.
        Direction facing = state.getValue(DoorBlock.FACING);
        double dx = player.getX() - (door.getX() + 0.5 - facing.getStepX() * 0.40625);
        double dz = player.getZ() - (door.getZ() + 0.5 - facing.getStepZ() * 0.40625);
        if (dx * out.getStepX() + dz * out.getStepZ() <= 0) return InteractionResult.PASS;

        level.playSound(player, door, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 1.0f, 0.6f);
        return InteractionResult.FAIL;
    }

    private static BlockPos lower(BlockState state, BlockPos pos) {
        return state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
    }
}
