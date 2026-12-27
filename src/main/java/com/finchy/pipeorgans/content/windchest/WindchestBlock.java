package com.finchy.pipeorgans.content.windchest;

import com.finchy.pipeorgans.ServerConfig;
import com.finchy.pipeorgans.init.AllBlockEntities;
import com.simibubi.create.foundation.block.IBE;
import net.createmod.catnip.data.Iterate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.ticks.TickPriority;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

@SuppressWarnings({"NullableProblems", "deprecation"})
public class WindchestBlock extends Block implements IBE<WindchestBlockEntity> {

    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final EnumProperty<WindchestShape> SHAPE = EnumProperty.create("shape", WindchestShape.class);
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    public WindchestBlock(Properties pProperties) {
        super(pProperties);
        registerDefaultState(defaultBlockState()
                .setValue(FACING, Direction.NORTH)
                .setValue(SHAPE, WindchestShape.END)
                .setValue(POWERED, false)
        );
    }

    // define blockstate params
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FACING, SHAPE, POWERED);
    }

    @Override
    public Class<WindchestBlockEntity> getBlockEntityClass() {
        return WindchestBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends WindchestBlockEntity> getBlockEntityType() {
        return AllBlockEntities.WINDCHEST_BLOCK_ENTITY.get();
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos clickedPos = context.getClickedPos();
        Direction playerFacing = context.getNearestLookingDirection();
        // if player is holding shift, skip fancy placement and just place it facing their direction
        //Direction direction = pContext.getPlayer().isShiftKeyDown() ? playerFacing : getPreferredFacing(level, clickedPos, playerFacing);
        Direction direction = context.getPlayer().isShiftKeyDown() ? playerFacing.getOpposite() : playerFacing;
        WindchestShape preferredShape = getPreferredShape(level, clickedPos, direction);

        // check the previous block in the chain to see if it's powered and copy that state
        BlockState state = level.getBlockState(clickedPos.relative(direction));
        boolean powered = false;
        if (state.getBlock() instanceof WindchestBlock)
            powered = state.getValue(POWERED);
        else if (state.getBlock() instanceof WindchestMasterBlock)
            powered = state.getValue(WindchestMasterBlock.POWERED);

        return Objects.requireNonNull(super.getStateForPlacement(context))
                .setValue(FACING, direction)
                .setValue(SHAPE, preferredShape)
                .setValue(POWERED, powered);
    }

    // only called during placement
    public WindchestShape getPreferredShape(Level level, BlockPos pos, Direction blockFacing) {
        for (Direction d : Iterate.directions) {
            if (d == blockFacing) // safeguard (should prevent null return)
                continue;

            BlockState checkState = level.getBlockState(pos.relative(d));
            if (checkState.getBlock() instanceof WindchestBlock // if the adjacent block is a windchest
                    && checkState.getValue(FACING) == d.getOpposite()) { // and if it's facing the windchest being placed
                return WindchestShape.fromFacingAndOutFacing(blockFacing, d);
            }
        }
        return WindchestShape.END; // default to an end piece
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if ((oldState.getBlock() == state.getBlock()) && (oldState.getValue(FACING) == state.getValue(FACING)))
            return;
        if (movedByPiston)
            return;

        level.scheduleTick(pos, this, 1, TickPriority.HIGH); // delay setting the master pos to allow the windchests to connect
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockPos prevPos = pos.relative(state.getValue(FACING)); // get the pos this windchest is pointing at
        BlockState prevState = level.getBlockState(prevPos);

        if (prevState.getBlock() instanceof WindchestMasterBlock) // if this is the first windchest in the chain, use the master position
            withBlockEntityDo(level, pos, wbe -> wbe.setMasterPos(prevPos));

        else if (level.getBlockEntity(prevPos) instanceof WindchestBlockEntity prevWbe) { // otherwise copy the master pos from the previous windchest
            BlockPos copiedMasterPos = prevWbe.getMasterPos();
            withBlockEntityDo(level, pos, wbe -> wbe.setMasterPos(copiedMasterPos));
            updateAllBehind(level, pos, state, copiedMasterPos, state.getValue(POWERED));
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        if ((newState.getBlock() == state.getBlock()) && (newState.getValue(FACING) == state.getValue(FACING)))
            return;
        if (movedByPiston)
            return;

        updateAllBehind(level, pos, state, null, false); // unpower and remove master from windchests behind
    }

    private void updateAllBehind(Level level, BlockPos pos, BlockState state, BlockPos masterPos, boolean powered) {
        BlockState currentState = state;
        Direction currentOutFacing = getOutDirection(currentState);
        if (currentOutFacing == null) return; // return if this is the last block in the chain

        int distanceToMaster = WindchestBlockEntity.distanceToMaster(level, pos, state); // for figuring out how many blocks to update
        if (distanceToMaster == -1) return; // return if no master found

        BlockPos currentPos = pos;
        for (int i = distanceToMaster+1; i<= ServerConfig.maxWindchestLength; i++) {
            currentPos = currentPos.relative(currentOutFacing);
            currentState = level.getBlockState(currentPos);

            // else the block is a windchest
            if (level.getBlockEntity(currentPos) instanceof WindchestBlockEntity wbe) { // just in case the block entity somehow isn't a windchest block entity
                wbe.setMasterPos(masterPos); // update the master pos
                level.setBlock(currentPos, currentState.setValue(WindchestBlock.POWERED, powered), Block.UPDATE_ALL); // make sure the windchest is correctly powered
            }

            currentOutFacing = WindchestBlock.getOutDirection(currentState);
            if (currentOutFacing == null) // break if this is the last block in the chain
                break;
        }
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block oldNeighbourBlock, BlockPos neighborPos, boolean movedByPiston) {
        if (level.isClientSide) // only on serverside
            return;

        Block newNeighbourBlock = level.getBlockState(neighborPos).getBlock();
        Direction facing = state.getValue(FACING);

        if (pos.relative(facing).equals(neighborPos)) { // suppress updates from up the chain
            return;
        }

        if (newNeighbourBlock instanceof WindchestBlock // if a windchest was just updated/placed
                && state.getValue(SHAPE) == WindchestShape.END) { // and this block can be connected to
            BlockState neighbourState = level.getBlockState(neighborPos);
            Direction neighbourFacing = neighbourState.getValue(FACING);

            if (neighborPos.relative(neighbourFacing).equals(pos)) { // if the neighbour is facing this one
                WindchestShape shape = WindchestShape.fromFacingAndOutFacing(facing, neighbourFacing.getOpposite());
                if (shape != null)
                    state = state.setValue(SHAPE, shape);
            }

        } else {
            Direction outFacing = state.getValue(SHAPE).outDirection(facing);
            if (outFacing != null) // if shape isn't END
                if (!(level.getBlockState(pos.relative(outFacing)).getBlock() instanceof WindchestBlock)) // if this block should now be on the end of a chain
                    state = state.setValue(SHAPE, WindchestShape.END);
        }

        level.setBlock(pos, state, 3);
    }

    // returns null if the block isn't a windchest or is an end piece
    public static Direction getOutDirection(BlockState state) {
        if (!(state.getBlock() instanceof WindchestBlock))
            return null;

        Direction facing = state.getValue(FACING);
        return state.getValue(SHAPE).outDirection(facing);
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
