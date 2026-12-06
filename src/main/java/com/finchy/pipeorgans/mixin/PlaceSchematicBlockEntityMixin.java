package com.finchy.pipeorgans.mixin;

import com.finchy.pipeorgans.content.pipes.generic.GenericPipeBlockEntity;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.schematics.SchematicPrinter;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = SchematicPrinter.class, remap = false)
public class PlaceSchematicBlockEntityMixin {
    
    @Shadow
    private SchematicLevel blockReader;

    /**
     * after the blockReader gets the BlockEntity at the current target, check if it needs to update its NBT based
     * on the surroundings (i.e. check if it's a pipe), then perform said update.
     * <p>
     * the updated NBT data is later saved to a CompoundTag in
     * BlockHelper.prepareBlockEntityData(Level, BlockState, BlockEntity), so any NBT tags that are updated MUST
     * also be saved in {@link SmartBlockEntity#writeSafe(CompoundTag, HolderLookup.Provider)}
     */
    @Inject(method = "handleCurrentTarget", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/schematics/SchematicPrinter$BlockTargetHandler;handle(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/entity/BlockEntity;)V"))
    private void pipeBlockEntityUpdate(SchematicPrinter.BlockTargetHandler blockHandler, SchematicPrinter.EntityTargetHandler entityHandler, CallbackInfo ci,
                                              @Local(name = "blockEntity") BlockEntity blockEntity,
                                              @Local(name = "target") BlockPos target,
                                              @Local(name = "blockState") BlockState blockState) {
        if (blockEntity instanceof GenericPipeBlockEntity pipeBE) {
            pipeBE.reevaluatePitchForSchematic(blockReader, target, blockState);
        }
    }
}
