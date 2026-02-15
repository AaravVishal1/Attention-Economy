package com.attentioneconomy.mixin;

import com.attentioneconomy.AttentionEconomyMod;
import com.attentioneconomy.config.AttentionConfig;
import com.attentioneconomy.data.AttentionDataManager;
import com.attentioneconomy.systems.ToolAttentionSystem;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerInventory.class)
public abstract class PlayerInventoryMixin {
    
    @Shadow
    @Final
    public net.minecraft.entity.player.PlayerEntity player;
    
    @Shadow
    public int selectedSlot;
    
    private int attentioneconomy_lastSelectedSlot = 0;
    
    @Inject(
        method = "scrollInHotbar",
        at = @At("TAIL")
    )
    private void onScrollInHotbar(double scrollAmount, CallbackInfo ci) {
        if (!(player instanceof ServerPlayerEntity serverPlayer)) return;
        
        if (selectedSlot != attentioneconomy_lastSelectedSlot) {
            attentioneconomy_lastSelectedSlot = selectedSlot;
            
            AttentionConfig config = AttentionEconomyMod.getConfig();
            if (config == null || !config.toolsEnabled) return;
            
            ToolAttentionSystem.onToolSwapped(serverPlayer);
        }
    }
}
