package com.finchy.pipeorgans.content.windchest;

import com.finchy.pipeorgans.PipeOrgans;
import com.finchy.pipeorgans.ServerConfig;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.kinetics.fan.EncasedFanBlock;
import com.simibubi.create.content.kinetics.fan.EncasedFanBlockEntity;
import net.createmod.catnip.data.Iterate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import org.jetbrains.annotations.Nullable;

@SuppressWarnings({"NullableProblems", "deprecation"})
public class WindchestMasterBlock extends Block implements IWrenchable {

    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    public static final BooleanProperty WINDY = BooleanProperty.create("windy");

    public WindchestMasterBlock(Properties pProperties) {
        super(pProperties);
        registerDefaultState(defaultBlockState()
                .setValue(FACING, Direction.NORTH)
                .setValue(POWERED, false)
                .setValue(WINDY, false)
        );
    }

    // define blockstate params
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FACING, POWERED, WINDY);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext pContext) {
        Level level = pContext.getLevel();
        BlockPos clickedPos = pContext.getClickedPos();
        //Direction face = pContext.getClickedFace();
        Direction facing = pContext.getNearestLookingDirection();

        //if (face.getAxis() == Direction.Axis.Y) { face = pContext.getHorizontalDirection().getOpposite(); }

        return super.getStateForPlacement(pContext)
                .setValue(FACING, pContext.getPlayer().isShiftKeyDown() ? facing.getOpposite() : facing)
                .setValue(POWERED, level.hasNeighborSignal(clickedPos));
    }

    // if neighbour updates
    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
        if (level.isClientSide) // only on serverside
            return;
        if (pos.relative(state.getValue(FACING)).equals(neighborPos)) { return; } // suppress updates from where windchests would be

        boolean previouslyPowered = state.getValue(POWERED);
        boolean shouldBePowered = false;
        Direction facing = state.getValue(FACING);
        for (Direction i : Direction.values()) {
            if (i == facing) continue;
            if (level.getSignal(pos.relative(i), i)>0) {
                shouldBePowered = true;
                break;
            }
        }
        //boolean powered = pLevel.hasNeighborSignal(pPos);
        if (previouslyPowered != shouldBePowered) {
            level.setBlock(pos, state.setValue(POWERED, shouldBePowered), 2);
            updateWindchests(level, pos, state, false);
        }
        if (neighborBlock instanceof EncasedFanBlock) { updateMasterWindy(level, pos); }
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if ((oldState.getBlock() == state.getBlock()) && (oldState.getValue(FACING) == state.getValue(FACING)))
            return;
        if (movedByPiston)
            return;
        updateWindchests(level, pos, state, false);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        if ((newState.getBlock() == state.getBlock()) && (newState.getValue(FACING) == state.getValue(FACING)))
            return;
        if (movedByPiston)
            return;
        updateWindchests(level, pos, state, true);
    }

    public static void updateWindchests(Level level, BlockPos masterPos, BlockState state, boolean removing) {
        PipeOrgans.LOGGER.debug("UPDATE WINDCHESTS");
        BlockState currentState = state;
        Direction currentOutFacing = currentState.getValue(FACING);
        BlockPos currentPos = masterPos;
        boolean powered = removing ? false : state.getValue(POWERED); // if removing, disable powered state
        masterPos = removing ? null : masterPos; // if removing, clear the master pos

        for (int i=1; i<=ServerConfig.maxWindchestLength; i++) {
            currentPos = currentPos.relative(currentOutFacing);
            currentState = level.getBlockState(currentPos);

            if (level.getBlockEntity(currentPos) instanceof WindchestBlockEntity wbe) { // if the block is a windchest
                wbe.setMasterPos(masterPos);
                level.setBlock(currentPos, currentState.setValue(WindchestBlock.POWERED, powered), Block.UPDATE_ALL); // make sure the windchest's powered state is correct
            }

            currentOutFacing = WindchestBlock.getOutDirection(currentState);
            if (currentOutFacing == null) // break if this is the last block in the chain
                break;
        }
    }

    public static boolean updateMasterWindy(Level level, BlockPos masterPos) {
        if (level.isClientSide) { return false; }
        int activeFans = 0;
        for (Direction d : Iterate.directions) {
            if (level.getBlockEntity(masterPos.relative(d)) instanceof EncasedFanBlockEntity fanBE) {
                BlockState fanState = fanBE.getBlockState();
                if (fanState.getValue(EncasedFanBlock.FACING) == d.getOpposite() && (fanBE.getSpeed()*d.getAxisDirection().getStep() < 0)) {
                    activeFans++;
                }
            }
        }
        level.setBlock(masterPos, level.getBlockState(masterPos).setValue(WINDY, activeFans>0), 2);
        return activeFans > 0;
    }

    @Override
    public BlockState rotate(BlockState pState, Rotation pRotation) {
        return pState.setValue(FACING, pRotation.rotate(pState.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState pState, Mirror pMirror) {
        return pMirror == Mirror.NONE ? pState : pState.rotate(pMirror.getRotation(pState.getValue(FACING)));
    }

}
