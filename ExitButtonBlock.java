package com.intercom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

public class ExitButtonBlock extends DoorMountedBlock {
    public static final IntegerProperty TIMER = IntegerProperty.create("timer", 0, 5);

    public ExitButtonBlock(BlockBehaviour.Properties properties) {
        super(
            properties,
            Block.box(5.0, 6.0, 14.0, 11.0, 12.0, 16.0),
            Block.box(5.0, 6.0, 0.0, 11.0, 12.0, 2.0),
            Block.box(0.0, 6.0, 5.0, 2.0, 12.0, 11.0),
            Block.box(14.0, 6.0, 5.0, 16.0, 12.0, 11.0)
        );
        this.registerDefaultState(this.defaultBlockState().setValue(FACING, Direction.NORTH).setValue(TIMER, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(TIMER);
    }

    @Override
    protected String placementError(Level level, BlockPos pos, BlockState state) {
        String base = super.placementError(level, pos, state);
        if (base != null) {
            return base;
        }
        BlockPos door = DoorLink.findDoor(level, pos);
        if (door != null) {
            BlockPos panel = DoorLink.findPanel(level, door);
            if (panel != null) {
                BlockState doorState = level.getBlockState(door);
                Direction panelSide = DoorLink.side(doorState, door, level.getBlockState(panel), panel);
                Direction buttonSide = DoorLink.side(doorState, door, state, pos);
                if (panelSide != null && panelSide == buttonSide) {
                    return "message.intercom.inside_only";
                }
            }
        }
        return null;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        BlockPos door = DoorLink.findDoor(level, pos);
        if (door == null) {
            return InteractionResult.PASS;
        }
        level.playSound(null, pos, ModSounds.EXIT_BTN, SoundSource.BLOCKS, 0.85f, 1.0f);
        BlockPos panel = DoorLink.findPanel(level, door);
        if (panel != null && level.getBlockEntity(panel) instanceof IntercomBlockEntity be) {
            be.openFromExit();
            if (state.getValue(TIMER) != 0) {
                level.setBlock(pos, state.setValue(TIMER, 0), 2);
            }
        } else {
            DoorLink.setDoor(level, door, true);
            level.setBlock(pos, state.setValue(TIMER, 5), 2);
            if (!level.getBlockTicks().hasScheduledTick(pos, this)) {
                level.scheduleTick(pos, this, 20);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int cur = state.getValue(TIMER);
        if (cur <= 0) {
            return;
        }
        BlockPos door = DoorLink.findDoor(level, pos);
        int next = cur - 1;
        level.setBlock(pos, state.setValue(TIMER, next), 2);
        if (next > 0) {
            level.playSound(null, pos, ModSounds.TICK, SoundSource.BLOCKS, 0.7f, 1.0f);
            level.scheduleTick(pos, this, 20);
        } else if (door != null && DoorLink.isOpen(level, door)) {
            DoorLink.setDoor(level, door, false);
            level.playSound(null, door, ModSounds.LOCK, SoundSource.BLOCKS, 0.85f, 1.0f);
        }
    }
}
