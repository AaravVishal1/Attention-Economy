package com.attentioneconomy.systems;

import com.attentioneconomy.config.AttentionConfig;
import com.attentioneconomy.data.AttentionDataManager;
import com.attentioneconomy.data.PlayerAttentionData;
import com.attentioneconomy.data.PlayerAttentionData.AttentionType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ToolItem;
import net.minecraft.server.network.ServerPlayerEntity;

public class ToolAttentionSystem implements AttentionSystem {
    
    private static final int TOOL_USE_TRACKING_THRESHOLD = 100;
    
    @Override
    public void tick(ServerPlayerEntity player, AttentionDataManager dataManager, AttentionConfig config) {
        PlayerAttentionData playerData = dataManager.getPlayerData(player.getUuid());
        PlayerAttentionData.AttentionState state = playerData.getState(AttentionType.TOOLS);
        
        ItemStack mainHand = player.getMainHandStack();
        boolean holdingTool = mainHand.getItem() instanceof ToolItem;
        
        if (!holdingTool) {
            double recoveryAmount = (config.recoveryRate / config.toolDecayTime) * 20;
            playerData.attendTo(AttentionType.TOOLS, recoveryAmount);
            state.inGracePeriod = true;
            state.gracePeriodRemaining = config.gracePeriodTicks / 20;
            return;
        }
        
        if (state.inGracePeriod) {
            state.gracePeriodRemaining--;
            if (state.gracePeriodRemaining <= 0) {
                state.inGracePeriod = false;
            }
            return;
        }
        
        double decayAmount = (config.decayRate / config.toolDecayTime) * 20;
        playerData.decay(AttentionType.TOOLS, decayAmount);
    }
    
    @Override
    public void onAttend(ServerPlayerEntity player, AttentionDataManager dataManager, AttentionConfig config) {
        if (dataManager == null) return;
        
        PlayerAttentionData playerData = dataManager.getPlayerData(player.getUuid());
        double recoveryAmount = (config.recoveryRate / config.toolDecayTime) * 20;
        playerData.attendTo(AttentionType.TOOLS, recoveryAmount);
        
        PlayerAttentionData.AttentionState state = playerData.getState(AttentionType.TOOLS);
        state.gracePeriodRemaining = config.gracePeriodTicks / 20;
    }
    
    public static double getEfficiencyMultiplier(ServerPlayerEntity player) {
        AttentionDataManager dataManager = com.attentioneconomy.AttentionEconomyMod.getDataManager();
        AttentionConfig config = com.attentioneconomy.AttentionEconomyMod.getConfig();
        
        if (dataManager == null || config == null || !config.toolsEnabled) {
            return 1.0;
        }
        
        PlayerAttentionData playerData = dataManager.getPlayerData(player.getUuid());
        return playerData.getEfficiencyMultiplier(AttentionType.TOOLS, config.maxToolPenalty);
    }
    
    public static void onToolSwapped(ServerPlayerEntity player) {
        AttentionDataManager dataManager = com.attentioneconomy.AttentionEconomyMod.getDataManager();
        AttentionConfig config = com.attentioneconomy.AttentionEconomyMod.getConfig();
        
        if (dataManager == null || config == null || !config.toolsEnabled) return;
        
        PlayerAttentionData playerData = dataManager.getPlayerData(player.getUuid());
        double recoveryAmount = (config.recoveryRate / config.toolDecayTime) * 40;
        playerData.attendTo(AttentionType.TOOLS, recoveryAmount);
    }
}
