package com.intercom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Thin wall plate that may only be placed next to a door. */
public abstract class DoorMountedBlock extends Block {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    private final VoxelShape north, south, east, west;

    protected DoorMountedBlock(Properties props, VoxelShape north, VoxelShape south, VoxelShape east, VoxelShape west) {
        super(props);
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
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> south;
            case EAST -> east;
            case WEST -> west;
            default -> north;
        };
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction face = ctx.getClickedFace();
        Direction facing = face.getAxis().isHorizontal() ? face : ctx.getHorizontalDirection().getOpposite();
        BlockState state = defaultBlockState().setValue(FACING, facing);
        String error = placementError(ctx.getLevel(), ctx.getClickedPos(), state);
        if (error == null) return state;
        if (ctx.getPlayer() instanceof ServerPlayer player) player.sendSystemMessage(Component.translatable(error));
        return null;
    }

    protected String placementError(Level level, BlockPos pos, BlockState state) {
        BlockPos door = DoorLink.findDoor(level, pos);
        if (door == null) return "message.intercom.no_door";
        if (DoorLink.side(level.getBlockState(door), door, state, pos) == null) return "message.intercom.no_side";
        return null;
    }
}
