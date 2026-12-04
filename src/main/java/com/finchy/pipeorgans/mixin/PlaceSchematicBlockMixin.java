package com.finchy.pipeorgans.mixin;

import com.finchy.pipeorgans.infrastructure.schematics.IHaveSpecialSchematicPlacement;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.simibubi.create.foundation.utility.BlockHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = BlockHelper.class, remap = false)
public class PlaceSchematicBlockMixin {
    
    @Inject(method = "placeSchematicBlock", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/api/registry/SimpleRegistry;get(Lnet/minecraft/world/level/block/state/StateHolder;)Ljava/lang/Object;"))
    private static void checkSpecialSchematicPlacement(Level world, BlockState state, BlockPos target, ItemStack stack, CompoundTag data, CallbackInfo ci,
                                                       @Local(name = "block") Block block,
                                                       @Local(name = "alreadyPlaced") LocalBooleanRef alreadyPlaced) {
        if (block instanceof IHaveSpecialSchematicPlacement sp) {
            sp.placeForSchematic(world, state, target, stack, data);
            alreadyPlaced.set(true);
        }
    }
}
