package com.finchy.pipeorgans.content.windchest;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.createmod.catnip.nbt.NBTHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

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

    public BlockPos getMasterPos() {
        return master;
    }

    public void clearMasterPos() {
        master = null;
        notifyUpdate();
    }

    public void reevaluateMasterPos() {
        master = WindchestBlock.getMasterPos(level, getBlockState().getValue(WindchestBlock.FACING), worldPosition);
        notifyUpdate();
    }

    public void copyMasterPosFromPrevious() {
        Direction facing = getBlockState().getValue(WindchestBlock.FACING);
        BlockPos previous = worldPosition.relative(facing);
        if (level.getBlockEntity(previous) instanceof WindchestBlockEntity wbe) {
            master = wbe.getMasterPos();

        } else if (level.getBlockState(previous).getBlock() instanceof WindchestMasterBlock) {
            master = previous;
        }
        notifyUpdate();

    }

    public boolean isMasterActive() {
        if (master != null) {
            BlockState masterState = level.getBlockState(master);
            if (masterState.getBlock() instanceof WindchestMasterBlock) {
                return masterState.getValue(WindchestMasterBlock.POWERED) && masterState.getValue(WindchestMasterBlock.WINDY);
            }
            reevaluateMasterPos();
        }
        return false;
    }


}
