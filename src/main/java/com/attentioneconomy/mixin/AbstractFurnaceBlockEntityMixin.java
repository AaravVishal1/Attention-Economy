package com.attentioneconomy.mixin;

import com.attentioneconomy.AttentionEconomyMod;
import com.attentioneconomy.config.AttentionConfig;
import com.attentioneconomy.systems.FurnaceAttentionSystem;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class AbstractFurnaceBlockEntityMixin {
    
    @Shadow
    int cookTime;
    
    @Shadow
    int cookTimeTotal;
    
    private int attentioneconomy_tickCounter = 0;
    
    @Inject(
        method = "tick",
        at = @At("HEAD")
    )
    private static void onTick(World world, BlockPos pos, BlockState state, AbstractFurnaceBlockEntity blockEntity, CallbackInfo ci) {
        if (world.isClient()) return;
        
        AttentionConfig config = AttentionEconomyMod.getConfig();
        if (config == null || !config.furnacesEnabled) return;
        
        double speedMultiplier = FurnaceAttentionSystem.getSmeltingSpeedMultiplier(world, pos);
        
        if (speedMultiplier < 1.0) {
            AbstractFurnaceBlockEntityAccessor accessor = (AbstractFurnaceBlockEntityAccessor) blockEntity;
            
            if (accessor.getCookTime() > 0 && world.random.nextDouble() > speedMultiplier) {
                int currentCookTime = accessor.getCookTime();
                if (currentCookTime > 1) {
                    accessor.setCookTime(currentCookTime - 1);
                }
            }
        }
    }
}
