package com.intercom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public abstract class DoorMountedBlock extends Block {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

    private final VoxelShape north;
    private final VoxelShape south;
    private final VoxelShape east;
    private final VoxelShape west;

    protected DoorMountedBlock(BlockBehaviour.Properties properties,
                               VoxelShape north, VoxelShape south, VoxelShape east, VoxelShape west) {
        super(properties);
        this.north = north;
        this.south = south;
        this.east = east;
        this.west = west;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> this.south;
            case EAST -> this.east;
            case WEST -> this.west;
            default -> this.north;
        };
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction clicked = context.getClickedFace();
        Direction facing = clicked.getAxis().isHorizontal()
            ? clicked
            : context.getHorizontalDirection().getOpposite();
        BlockState state = this.defaultBlockState().setValue(FACING, facing);
        String err = this.placementError(context.getLevel(), context.getClickedPos(), state);
        if (err != null) {
            if (context.getPlayer() instanceof ServerPlayer sp) {
                sp.sendSystemMessage(Component.translatable(err));
            }
            return null;
        }
        return state;
    }

    protected String placementError(Level level, BlockPos pos, BlockState state) {
        BlockPos door = DoorLink.findDoor(level, pos);
        if (door == null) {
            return "message.intercom.no_door";
        }
        if (DoorLink.side(level.getBlockState(door), door, state, pos) == null) {
            return "message.intercom.no_side";
        }
        return null;
    }
}
