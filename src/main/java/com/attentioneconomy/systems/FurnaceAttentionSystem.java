package com.attentioneconomy.systems;

import com.attentioneconomy.config.AttentionConfig;
import com.attentioneconomy.data.AttentionDataManager;
import com.attentioneconomy.data.PlayerAttentionData;
import com.attentioneconomy.data.PlayerAttentionData.AttentionType;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class FurnaceAttentionSystem implements AttentionSystem {
    
    private static final Map<BlockPos, UUID> furnaceOwners = new ConcurrentHashMap<>();
    private static final Map<BlockPos, Long> lastInteracted = new ConcurrentHashMap<>();
    
    @Override
    public void tick(ServerPlayerEntity player, AttentionDataManager dataManager, AttentionConfig config) {
        PlayerAttentionData playerData = dataManager.getPlayerData(player.getUuid());
        PlayerAttentionData.AttentionState state = playerData.getState(AttentionType.FURNACES);
        
        boolean nearFurnace = isNearOwnedFurnace(player, config.furnaceAttentionRadius);
        
        if (nearFurnace) {
            double recoveryAmount = (config.recoveryRate / config.furnaceDecayTime) * 20;
            playerData.attendTo(AttentionType.FURNACES, recoveryAmount);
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
        
        boolean hasOwnedFurnaces = furnaceOwners.containsValue(player.getUuid());
        if (hasOwnedFurnaces) {
            double decayAmount = (config.decayRate / config.furnaceDecayTime) * 20;
            playerData.decay(AttentionType.FURNACES, decayAmount);
        }
    }
    
    @Override
    public void onAttend(ServerPlayerEntity player, AttentionDataManager dataManager, AttentionConfig config) {
        if (dataManager == null) return;
        
        PlayerAttentionData playerData = dataManager.getPlayerData(player.getUuid());
        double recoveryAmount = (config.recoveryRate / config.furnaceDecayTime) * 40;
        playerData.attendTo(AttentionType.FURNACES, recoveryAmount);
        
        PlayerAttentionData.AttentionState state = playerData.getState(AttentionType.FURNACES);
        state.gracePeriodRemaining = config.gracePeriodTicks / 20;
    }
    
    public static void onFurnaceInteract(ServerPlayerEntity player, BlockPos pos) {
        furnaceOwners.put(pos, player.getUuid());
        lastInteracted.put(pos, System.currentTimeMillis());
        
        AttentionDataManager dataManager = com.attentioneconomy.AttentionEconomyMod.getDataManager();
        AttentionConfig config = com.attentioneconomy.AttentionEconomyMod.getConfig();
        
        if (dataManager != null && config != null && config.furnacesEnabled) {
            new FurnaceAttentionSystem().onAttend(player, dataManager, config);
        }
    }
    
    private boolean isNearOwnedFurnace(ServerPlayerEntity player, int radius) {
        BlockPos playerPos = player.getBlockPos();
        UUID playerId = player.getUuid();
        
        for (Map.Entry<BlockPos, UUID> entry : furnaceOwners.entrySet()) {
            if (entry.getValue().equals(playerId)) {
                BlockPos furnacePos = entry.getKey();
                if (furnacePos.isWithinDistance(playerPos, radius)) {
                    return true;
                }
            }
        }
        return false;
    }
    
    public static double getSmeltingSpeedMultiplier(World world, BlockPos furnacePos) {
        AttentionDataManager dataManager = com.attentioneconomy.AttentionEconomyMod.getDataManager();
        AttentionConfig config = com.attentioneconomy.AttentionEconomyMod.getConfig();
        
        if (dataManager == null || config == null || !config.furnacesEnabled) {
            return 1.0;
        }
        
        UUID owner = furnaceOwners.get(furnacePos);
        if (owner == null) {
            return 1.0;
        }
        
        PlayerAttentionData playerData = dataManager.getPlayerData(owner);
        return playerData.getEfficiencyMultiplier(AttentionType.FURNACES, config.maxFurnacePenalty);
    }
    
    public static void cleanupOldFurnaces() {
        long now = System.currentTimeMillis();
        long maxAge = 1000 * 60 * 60;
        
        lastInteracted.entrySet().removeIf(entry -> 
            now - entry.getValue() > maxAge);
        
        furnaceOwners.keySet().removeIf(key -> !lastInteracted.containsKey(key));
    }
}
