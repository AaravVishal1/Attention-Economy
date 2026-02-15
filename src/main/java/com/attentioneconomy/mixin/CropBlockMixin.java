package com.attentioneconomy.mixin;

import com.attentioneconomy.AttentionEconomyMod;
import com.attentioneconomy.config.AttentionConfig;
import com.attentioneconomy.systems.CropAttentionSystem;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CropBlock.class)
public abstract class CropBlockMixin {
    
    @Inject(
        method = "randomTick",
        at = @At("HEAD"),
        cancellable = true
    )
    private void onRandomTick(BlockState state, ServerWorld world, BlockPos pos, Random random, CallbackInfo ci) {
        AttentionConfig config = AttentionEconomyMod.getConfig();
        if (config == null || !config.cropsEnabled) return;
        
        double growthMultiplier = CropAttentionSystem.getGrowthMultiplier(world, pos);
        
        if (growthMultiplier < 1.0) {
            double chance = 1.0 - growthMultiplier;
            if (random.nextDouble() < chance) {
                ci.cancel();
            }
        }
    }
}
