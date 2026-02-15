package com.attentioneconomy.systems;

import com.attentioneconomy.config.AttentionConfig;
import com.attentioneconomy.data.AttentionDataManager;
import com.attentioneconomy.data.PlayerAttentionData;
import com.attentioneconomy.data.PlayerAttentionData.AttentionType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;

public class ShieldAttentionSystem implements AttentionSystem {
    
    @Override
    public void tick(ServerPlayerEntity player, AttentionDataManager dataManager, AttentionConfig config) {
        PlayerAttentionData playerData = dataManager.getPlayerData(player.getUuid());
        PlayerAttentionData.AttentionState state = playerData.getState(AttentionType.SHIELDS);
        
        ItemStack mainHand = player.getMainHandStack();
        ItemStack offHand = player.getOffHandStack();
        
        boolean holdingShield = mainHand.isOf(Items.SHIELD) || offHand.isOf(Items.SHIELD);
        boolean usingShield = player.isBlocking();
        
        if (!holdingShield) {
            double recoveryAmount = (config.recoveryRate / config.shieldDecayTime) * 20 * 2;
            playerData.attendTo(AttentionType.SHIELDS, recoveryAmount);
            state.inGracePeriod = true;
            state.gracePeriodRemaining = config.gracePeriodTicks / 20;
            return;
        }
        
        if (usingShield) {
            if (state.inGracePeriod) {
                state.gracePeriodRemaining--;
                if (state.gracePeriodRemaining <= 0) {
                    state.inGracePeriod = false;
                }
            } else {
                double decayAmount = (config.decayRate / config.shieldDecayTime) * 20 * 3;
                playerData.decay(AttentionType.SHIELDS, decayAmount);
            }
        } else {
            double recoveryAmount = (config.recoveryRate / config.shieldDecayTime) * 20;
            playerData.attendTo(AttentionType.SHIELDS, recoveryAmount);
        }
    }
    
    @Override
    public void onAttend(ServerPlayerEntity player, AttentionDataManager dataManager, AttentionConfig config) {
        if (dataManager == null) return;
        
        PlayerAttentionData playerData = dataManager.getPlayerData(player.getUuid());
        double recoveryAmount = (config.recoveryRate / config.shieldDecayTime) * 40;
        playerData.attendTo(AttentionType.SHIELDS, recoveryAmount);
        
        PlayerAttentionData.AttentionState state = playerData.getState(AttentionType.SHIELDS);
        state.gracePeriodRemaining = config.gracePeriodTicks / 20;
    }
    
    public static int getShieldCooldownAddition(ServerPlayerEntity player) {
        AttentionDataManager dataManager = com.attentioneconomy.AttentionEconomyMod.getDataManager();
        AttentionConfig config = com.attentioneconomy.AttentionEconomyMod.getConfig();
        
        if (dataManager == null || config == null || !config.shieldsEnabled) {
            return 0;
        }
        
        PlayerAttentionData playerData = dataManager.getPlayerData(player.getUuid());
        PlayerAttentionData.AttentionState state = playerData.getState(AttentionType.SHIELDS);
        
        double neglectLevel = 1.0 - state.attentionLevel;
        int maxAddition = (int) (100 * config.maxShieldPenalty);
        
        return (int) (neglectLevel * maxAddition);
    }
    
    public static void onShieldBlock(ServerPlayerEntity player) {
        AttentionDataManager dataManager = com.attentioneconomy.AttentionEconomyMod.getDataManager();
        AttentionConfig config = com.attentioneconomy.AttentionEconomyMod.getConfig();
        
        if (dataManager == null || config == null || !config.shieldsEnabled) return;
        
        PlayerAttentionData playerData = dataManager.getPlayerData(player.getUuid());
        PlayerAttentionData.AttentionState state = playerData.getState(AttentionType.SHIELDS);
        
        if (!state.inGracePeriod) {
            double decayAmount = (config.decayRate / config.shieldDecayTime) * 5;
            playerData.decay(AttentionType.SHIELDS, decayAmount);
        }
    }
}
