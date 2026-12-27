package com.finchy.pipeorgans.content.windchest;

import com.finchy.pipeorgans.ServerConfig;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.createmod.catnip.nbt.NBTHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class WindchestBlockEntity extends SmartBlockEntity implements IWrenchable {

    private BlockPos master = null;

    public WindchestBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (master == null)
            tag.put("Master", NbtUtils.writeBlockPos(getBlockPos())); // the master pos is considered null if it's equal to this block's pos
        else
            tag.put("Master", NbtUtils.writeBlockPos(master));
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (tag.contains("Master")) {
            master = NBTHelper.readBlockPos(tag, "Master");
            if (master.equals(getBlockPos()))
                master = null;
        }
    }

    // returns null if no master is found
    @Nullable
    public static BlockPos locateMaster(Level level, BlockPos pos, BlockState state) {
        BlockPos currentPos = pos;
        Direction facing = state.getValue(WindchestBlock.FACING);
        for (int i = 1; i<= ServerConfig.maxWindchestLength; i++) {
            currentPos = currentPos.relative(facing);
            BlockState currentState = level.getBlockState(currentPos);

            if (currentState.getBlock() instanceof WindchestMasterBlock && currentState.getValue(WindchestMasterBlock.FACING) == facing.getOpposite()) {
                return currentPos;

            } else if (currentState.getBlock() instanceof WindchestBlock) {
                Direction currentFacing = currentState.getValue(WindchestBlock.FACING);
                Direction outFacing = WindchestBlock.getOutDirection(currentState);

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

    // returns -1 if no master is found
    public static int distanceToMaster(Level level, BlockPos pos, BlockState state) {
        BlockPos currentPos = pos;
        Direction facing = state.getValue(WindchestBlock.FACING);
        for (int i = 1; i<= ServerConfig.maxWindchestLength; i++) {
            currentPos = currentPos.relative(facing);
            BlockState currentState = level.getBlockState(currentPos);

            if (currentState.getBlock() instanceof WindchestMasterBlock && currentState.getValue(WindchestMasterBlock.FACING) == facing.getOpposite()) {
                return i;

            } else if (currentState.getBlock() instanceof WindchestBlock) {
                Direction currentFacing = currentState.getValue(WindchestBlock.FACING);
                Direction outFacing = WindchestBlock.getOutDirection(currentState);

                // if the windchest we're checking connects to the previous windchest (the windchest further out from the master)
                if (outFacing != null && outFacing.getOpposite() == facing) {
                    facing = currentFacing;
                    continue;
                }
            }

            return -1; // either not a windchest master, not a windchest, or is a windchest but doesn't connect
        }
        return -1;
    }

    public BlockPos getMasterPos() {
        return master;
    }

    public void setMasterPos(BlockPos newMasterPos) {
        master = newMasterPos;
        notifyUpdate();
    }

    public boolean isMasterActive() {
        if (master != null) {
            BlockState masterState = level.getBlockState(master);
            if (masterState.getBlock() instanceof WindchestMasterBlock) {
                return masterState.getValue(WindchestMasterBlock.POWERED) && masterState.getValue(WindchestMasterBlock.WINDY);
            }
            setMasterPos(locateMaster(level, worldPosition, getBlockState()));
        }
        return false;
    }


}
