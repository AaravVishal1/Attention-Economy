package com.attentioneconomy.systems;

import com.attentioneconomy.config.AttentionConfig;
import com.attentioneconomy.data.AttentionDataManager;
import com.attentioneconomy.data.PlayerAttentionData;
import com.attentioneconomy.data.PlayerAttentionData.AttentionType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;

public class ArmorAttentionSystem implements AttentionSystem {
    
    private static final EquipmentSlot[] ARMOR_SLOTS = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    
    @Override
    public void tick(ServerPlayerEntity player, AttentionDataManager dataManager, AttentionConfig config) {
        PlayerAttentionData playerData = dataManager.getPlayerData(player.getUuid());
        PlayerAttentionData.AttentionState state = playerData.getState(AttentionType.ARMOR);
        
        boolean hasArmor = false;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = player.getEquippedStack(slot);
            if (!stack.isEmpty() && stack.getItem() instanceof ArmorItem) {
                hasArmor = true;
                break;
            }
        }
        
        if (!hasArmor) {
            state.attentionLevel = 1.0;
            state.inGracePeriod = true;
            return;
        }
        
        if (state.inGracePeriod) {
            state.gracePeriodRemaining--;
            if (state.gracePeriodRemaining <= 0) {
                state.inGracePeriod = false;
            }
            return;
        }
        
        double decayAmount = (config.decayRate / config.armorDecayTime) * 20;
        playerData.decay(AttentionType.ARMOR, decayAmount);
    }
    
    @Override
    public void onAttend(ServerPlayerEntity player, AttentionDataManager dataManager, AttentionConfig config) {
        if (dataManager == null) return;
        
        PlayerAttentionData playerData = dataManager.getPlayerData(player.getUuid());
        double recoveryAmount = (config.recoveryRate / config.armorDecayTime) * 20;
        playerData.attendTo(AttentionType.ARMOR, recoveryAmount);
        
        PlayerAttentionData.AttentionState state = playerData.getState(AttentionType.ARMOR);
        state.gracePeriodRemaining = config.gracePeriodTicks / 20;
    }
    
    public static double getDurabilityDamageMultiplier(ServerPlayerEntity player) {
        AttentionDataManager dataManager = com.attentioneconomy.AttentionEconomyMod.getDataManager();
        AttentionConfig config = com.attentioneconomy.AttentionEconomyMod.getConfig();
        
        if (dataManager == null || config == null || !config.armorEnabled) {
            return 1.0;
        }
        
        PlayerAttentionData playerData = dataManager.getPlayerData(player.getUuid());
        return playerData.getPenaltyMultiplier(AttentionType.ARMOR, config.maxArmorPenalty);
    }
}
