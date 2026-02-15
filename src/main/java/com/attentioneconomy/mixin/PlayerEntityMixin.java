package com.attentioneconomy.mixin;

import com.attentioneconomy.AttentionEconomyMod;
import com.attentioneconomy.config.AttentionConfig;
import com.attentioneconomy.data.AttentionDataManager;
import com.attentioneconomy.systems.ToolAttentionSystem;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ToolItem;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin {
    
    @Inject(
        method = "getBlockBreakingSpeed",
        at = @At("RETURN"),
        cancellable = true
    )
    private void modifyBlockBreakingSpeed(BlockState block, CallbackInfoReturnable<Float> cir) {
        PlayerEntity self = (PlayerEntity)(Object)this;
        
        if (!(self instanceof ServerPlayerEntity player)) return;
        if (player.isCreative() || player.isSpectator()) return;
        
        ItemStack mainHand = player.getMainHandStack();
        if (!(mainHand.getItem() instanceof ToolItem)) return;
        
        AttentionConfig config = AttentionEconomyMod.getConfig();
        AttentionDataManager dataManager = AttentionEconomyMod.getDataManager();
        
        if (config == null || dataManager == null || !config.toolsEnabled) return;
        
        double multiplier = ToolAttentionSystem.getEfficiencyMultiplier(player);
        float originalSpeed = cir.getReturnValue();
        float modifiedSpeed = (float)(originalSpeed * multiplier);
        
        cir.setReturnValue(modifiedSpeed);
    }
}
