package com.attentioneconomy.systems;

import com.attentioneconomy.config.AttentionConfig;
import com.attentioneconomy.data.AttentionDataManager;
import com.attentioneconomy.data.PlayerAttentionData;
import com.attentioneconomy.data.PlayerAttentionData.AttentionType;
import net.minecraft.block.entity.BeaconBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class BeaconAttentionSystem implements AttentionSystem {
    
    private static final Map<BlockPos, UUID> beaconOwners = new ConcurrentHashMap<>();
    private static final Map<BlockPos, Long> lastInteracted = new ConcurrentHashMap<>();
    
    @Override
    public void tick(ServerPlayerEntity player, AttentionDataManager dataManager, AttentionConfig config) {
        PlayerAttentionData playerData = dataManager.getPlayerData(player.getUuid());
        PlayerAttentionData.AttentionState state = playerData.getState(AttentionType.BEACONS);
        
        boolean nearBeacon = isNearOwnedBeacon(player, config.beaconAttentionRadius);
        
        if (nearBeacon) {
            double recoveryAmount = (config.recoveryRate / config.beaconDecayTime) * 20;
            playerData.attendTo(AttentionType.BEACONS, recoveryAmount);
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
        
        boolean hasOwnedBeacons = beaconOwners.containsValue(player.getUuid());
        if (hasOwnedBeacons) {
            double decayAmount = (config.decayRate / config.beaconDecayTime) * 20;
            playerData.decay(AttentionType.BEACONS, decayAmount);
        }
    }
    
    @Override
    public void onAttend(ServerPlayerEntity player, AttentionDataManager dataManager, AttentionConfig config) {
        if (dataManager == null) return;
        
        PlayerAttentionData playerData = dataManager.getPlayerData(player.getUuid());
        double recoveryAmount = (config.recoveryRate / config.beaconDecayTime) * 40;
        playerData.attendTo(AttentionType.BEACONS, recoveryAmount);
        
        PlayerAttentionData.AttentionState state = playerData.getState(AttentionType.BEACONS);
        state.gracePeriodRemaining = config.gracePeriodTicks / 20;
    }
    
    public static void onBeaconInteract(ServerPlayerEntity player, BlockPos pos) {
        beaconOwners.put(pos, player.getUuid());
        lastInteracted.put(pos, System.currentTimeMillis());
        
        AttentionDataManager dataManager = com.attentioneconomy.AttentionEconomyMod.getDataManager();
        AttentionConfig config = com.attentioneconomy.AttentionEconomyMod.getConfig();
        
        if (dataManager != null && config != null && config.beaconsEnabled) {
            new BeaconAttentionSystem().onAttend(player, dataManager, config);
        }
    }
    
    private boolean isNearOwnedBeacon(ServerPlayerEntity player, int radius) {
        BlockPos playerPos = player.getBlockPos();
        UUID playerId = player.getUuid();
        
        for (Map.Entry<BlockPos, UUID> entry : beaconOwners.entrySet()) {
            if (entry.getValue().equals(playerId)) {
                BlockPos beaconPos = entry.getKey();
                if (beaconPos.isWithinDistance(playerPos, radius)) {
                    return true;
                }
            }
        }
        return false;
    }
    
    public static int getEffectAmplifierReduction(World world, BlockPos beaconPos) {
        AttentionDataManager dataManager = com.attentioneconomy.AttentionEconomyMod.getDataManager();
        AttentionConfig config = com.attentioneconomy.AttentionEconomyMod.getConfig();
        
        if (dataManager == null || config == null || !config.beaconsEnabled) {
            return 0;
        }
        
        UUID owner = beaconOwners.get(beaconPos);
        if (owner == null) {
            return 0;
        }
        
        PlayerAttentionData playerData = dataManager.getPlayerData(owner);
        PlayerAttentionData.AttentionState state = playerData.getState(AttentionType.BEACONS);
        
        if (state.isSeverelyNeglected()) {
            return 1;
        }
        
        return 0;
    }
    
    public static double getEffectDurationMultiplier(World world, BlockPos beaconPos) {
        AttentionDataManager dataManager = com.attentioneconomy.AttentionEconomyMod.getDataManager();
        AttentionConfig config = com.attentioneconomy.AttentionEconomyMod.getConfig();
        
        if (dataManager == null || config == null || !config.beaconsEnabled) {
            return 1.0;
        }
        
        UUID owner = beaconOwners.get(beaconPos);
        if (owner == null) {
            return 1.0;
        }
        
        PlayerAttentionData playerData = dataManager.getPlayerData(owner);
        return playerData.getEfficiencyMultiplier(AttentionType.BEACONS, config.maxBeaconPenalty);
    }
    
    public static void cleanupOldBeacons() {
        long now = System.currentTimeMillis();
        long maxAge = 1000 * 60 * 60 * 2;
        
        lastInteracted.entrySet().removeIf(entry -> 
            now - entry.getValue() > maxAge);
        
        beaconOwners.keySet().removeIf(key -> !lastInteracted.containsKey(key));
    }
}
