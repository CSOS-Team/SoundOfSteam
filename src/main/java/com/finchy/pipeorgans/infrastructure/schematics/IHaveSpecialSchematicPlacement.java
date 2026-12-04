package com.finchy.pipeorgans.infrastructure.schematics;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public interface IHaveSpecialSchematicPlacement {
    void placeForSchematic(Level world, BlockState state, BlockPos target, ItemStack stack,
                           @Nullable CompoundTag data);
}
