package com.finchy.pipeorgans.content.windchest;

import com.finchy.pipeorgans.PipeOrgans;
import com.finchy.pipeorgans.ServerConfig;
import com.finchy.pipeorgans.init.AllBlockEntities;
import com.simibubi.create.foundation.block.IBE;
import net.createmod.catnip.data.Iterate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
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
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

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

    @Nullable
    public static BlockPos getMasterPos(Level level, Direction facing, BlockPos pos) {
        BlockPos currentPos = pos;
        for (int i=1; i<=ServerConfig.maxWindchestLength; i++) {
            currentPos = currentPos.relative(facing);
            BlockState currentState = level.getBlockState(currentPos);
            
            if (currentState.getBlock() instanceof WindchestMasterBlock && currentState.getValue(WindchestMasterBlock.FACING) == facing.getOpposite()) {
                return currentPos;
                
            } else if (currentState.getBlock() instanceof WindchestBlock) {
                Direction currentFacing = currentState.getValue(FACING);
                Direction outFacing = getOutDirection(currentState);
                
                // if the windchest we're checking connects to the previous windchest (the windchest further out from the master)
                if (outFacing != null && outFacing.getOpposite() == facing) {
                    facing = currentFacing;
                    continue;
                }
            }
            
            return null; // either not a windchest master, not a windchest, or is a windchest but doesn't connect
        }
        return null;
    }

    static int NO_WINDCHEST_MASTER = Integer.MAX_VALUE;
    // a value of 1 indicates the first block after the master
    @Nullable
    public static int getMasterDistance(Level level, Direction facing, BlockPos pos) {
        BlockPos currentPos = pos;
        for (int i=1; i<=ServerConfig.maxWindchestLength; i++) {
            currentPos = currentPos.relative(facing);
            BlockState currentState = level.getBlockState(currentPos);

            if (currentState.getBlock() instanceof WindchestMasterBlock && currentState.getValue(WindchestMasterBlock.FACING) == facing.getOpposite()) {
                return i;

            } else if (currentState.getBlock() instanceof WindchestBlock) {
                Direction currentFacing = currentState.getValue(FACING);
                Direction outFacing = getOutDirection(currentState);

                // if the windchest we're checking connects to the previous windchest (the windchest further out from the master)
                if (outFacing != null && outFacing.getOpposite() == facing) {
                    facing = currentFacing;
                    continue;
                }
            }

            return NO_WINDCHEST_MASTER; // either not a windchest master, not a windchest, or is a windchest but doesn't connect
        }
        return NO_WINDCHEST_MASTER;
    }
    
    // returns null if the block isn't a windchest or is an end piece
    public static Direction getOutDirection(BlockState state) {
        if (!(state.getBlock() instanceof WindchestBlock))
            return null;
        
        Direction facing = state.getValue(FACING);
        return state.getValue(SHAPE).outDirection(facing);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext pContext) {
        Level level = pContext.getLevel();
        BlockPos clickedPos = pContext.getClickedPos();
        Direction playerFacing = pContext.getNearestLookingDirection();
        // if player is holding shift, skip fancy placement and just place it facing their direction
        //Direction direction = pContext.getPlayer().isShiftKeyDown() ? playerFacing : getPreferredFacing(level, clickedPos, playerFacing);
        Direction direction = pContext.getPlayer().isShiftKeyDown() ? playerFacing.getOpposite() : playerFacing;
        WindchestShape preferredShape = getPreferredShape(level, clickedPos, direction);

        // check the previous block in the chain to see if it's powered and copy that state
        BlockState state = level.getBlockState(clickedPos.relative(direction));
        boolean powered = false;
        if (state.getBlock() instanceof WindchestBlock)
            powered = state.getValue(POWERED);
        else if (state.getBlock() instanceof WindchestMasterBlock)
            powered = state.getValue(WindchestMasterBlock.POWERED);

        return Objects.requireNonNull(super.getStateForPlacement(pContext))
                .setValue(FACING, direction)
                .setValue(SHAPE, preferredShape)
                .setValue(POWERED, powered);

    }

    // only called during placement
    public Direction getPreferredFacing(Level level, BlockPos pos, Direction playerFacing) {
        List<Direction> viable = new ArrayList<>();
        for (Direction d : Iterate.directions) {
            BlockState checkState = level.getBlockState(pos.relative(d));
            
            if (checkState.getBlock() instanceof WindchestMasterBlock // if the adjacent block is a windchest master
                    && checkState.getValue(WindchestMasterBlock.FACING) == d.getOpposite()) { // and if it's facing the windchest being placed
                return d;
                
            } else if (checkState.getBlock() instanceof WindchestBlock) {

                Direction checkOutFacing = getOutDirection(checkState);
                if (checkOutFacing == null) { // if the windchest in that direction isn't already connected
                    if (d == playerFacing) { // if the player is looking in that direction
                        return d; // prefer that direction

                    } else {
                        viable.add(d);
                    }
                } // else the windchest in that direction is already connected, so ignore it
            }
        }
        if (!viable.isEmpty())
            return viable.getFirst(); // return the first direction that can be connected to
        
        return playerFacing; // default to the player's look direction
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

    // used for updating windchests further in the chain when placing or breaking a windchest in the middle of the chain
    private void updateAllAfterPosition(BlockState state, Level level, BlockPos pos, boolean powered, Consumer<WindchestBlockEntity> action) {
        Direction outFacing = state.getValue(FACING).getOpposite();
        int distanceToMaster = getMasterDistance(level, outFacing.getOpposite(), pos);
        BlockPos currentPos = pos;

        for (int i=distanceToMaster+1; i<=ServerConfig.maxWindchestLength; i++) {
            currentPos = currentPos.relative(outFacing);
            BlockState currentState = level.getBlockState(currentPos);
            if (currentState.getBlock() instanceof WindchestBlock && currentState.getValue(WindchestBlock.FACING) == outFacing.getOpposite()) { // if the next block is a windchest and it's facing the previous windchest
                PipeOrgans.LOGGER.debug("block {} is continuous", currentPos);
                level.setBlock(currentPos, currentState.setValue(POWERED, powered), 2);
                withBlockEntityDo(level, pos, action);

                Direction newOutFacing = WindchestBlock.getOutDirection(currentState);
                if (newOutFacing != null) {
                    outFacing = newOutFacing;
                } else { // if we've reached the end of the chain
                    return;
                }

            } else { // if we've reached the end of the chain
                return;
            }
        }
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block oldNeighbourBlock, BlockPos neighborPos, boolean movedByPiston) {
        Block newNeighbourBlock = level.getBlockState(neighborPos).getBlock();
        Direction facing = state.getValue(FACING);

        if (pos.relative(facing).equals(neighborPos)) { // if the previous block in the chain was just updated
            boolean powered = (newNeighbourBlock instanceof WindchestBlock && level.getBlockState(neighborPos).getValue(POWERED))
                    || (newNeighbourBlock instanceof WindchestMasterBlock && level.getBlockState(neighborPos).getValue(WindchestMasterBlock.POWERED));
            withBlockEntityDo(level, pos, WindchestBlockEntity::reevaluateMasterPos); // recheck this windchest's stored master pos
            state.setValue(POWERED, powered);
            updateAllAfterPosition(state, level, pos, powered, WindchestBlockEntity::copyMasterPosFromPrevious); // and then propagate that down the chain
        }
        
        if (newNeighbourBlock instanceof WindchestBlock // if a windchest was just updated/placed
                && state.getValue(SHAPE) == WindchestShape.END) { // and this block can be connected to
            BlockState neighbourState = level.getBlockState(neighborPos);
            Direction neighbourFacing = neighbourState.getValue(FACING);
            
            if (neighborPos.relative(neighbourFacing).equals(pos) // if the neighbour is facing this one
                    && neighbourFacing != facing.getOpposite()) { // and they're not facing each other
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

    @Override
    public BlockState rotate(BlockState pState, Rotation pRotation) {
        return pState.setValue(FACING, pRotation.rotate(pState.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState pState, Mirror pMirror) {
        return pMirror == Mirror.NONE ? pState : pState.rotate(pMirror.getRotation(pState.getValue(FACING)));
    }
}
