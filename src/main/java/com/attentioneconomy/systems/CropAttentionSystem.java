package com.attentioneconomy.systems;

import com.attentioneconomy.config.AttentionConfig;
import com.attentioneconomy.data.AttentionDataManager;
import com.attentioneconomy.data.PlayerAttentionData;
import com.attentioneconomy.data.PlayerAttentionData.AttentionType;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class CropAttentionSystem implements AttentionSystem {
    
    private static final Map<ChunkPos, Long> lastVisitedChunks = new ConcurrentHashMap<>();
    private static final Map<ChunkPos, UUID> chunkOwners = new ConcurrentHashMap<>();
    
    @Override
    public void tick(ServerPlayerEntity player, AttentionDataManager dataManager, AttentionConfig config) {
        PlayerAttentionData playerData = dataManager.getPlayerData(player.getUuid());
        PlayerAttentionData.AttentionState state = playerData.getState(AttentionType.CROPS);
        
        BlockPos playerPos = player.getBlockPos();
        ChunkPos chunkPos = new ChunkPos(playerPos);
        
        boolean nearCrops = isNearCrops(player.getWorld(), playerPos, config.cropAttentionRadius);
        
        if (nearCrops) {
            lastVisitedChunks.put(chunkPos, System.currentTimeMillis());
            chunkOwners.put(chunkPos, player.getUuid());
            
            double recoveryAmount = (config.recoveryRate / config.cropDecayTime) * 20;
            playerData.attendTo(AttentionType.CROPS, recoveryAmount);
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
        
        double decayAmount = (config.decayRate / config.cropDecayTime) * 20;
        playerData.decay(AttentionType.CROPS, decayAmount);
    }
    
    @Override
    public void onAttend(ServerPlayerEntity player, AttentionDataManager dataManager, AttentionConfig config) {
        if (dataManager == null) return;
        
        PlayerAttentionData playerData = dataManager.getPlayerData(player.getUuid());
        double recoveryAmount = (config.recoveryRate / config.cropDecayTime) * 20;
        playerData.attendTo(AttentionType.CROPS, recoveryAmount);
    }
    
    private boolean isNearCrops(World world, BlockPos center, int radius) {
        for (int x = -radius; x <= radius; x++) {
            for (int y = -3; y <= 3; y++) {
                for (int z = -radius; z <= radius; z++) {
                    BlockPos pos = center.add(x, y, z);
                    BlockState state = world.getBlockState(pos);
                    if (state.getBlock() instanceof CropBlock) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
    
    public static double getGrowthMultiplier(World world, BlockPos cropPos) {
        AttentionDataManager dataManager = com.attentioneconomy.AttentionEconomyMod.getDataManager();
        AttentionConfig config = com.attentioneconomy.AttentionEconomyMod.getConfig();
        
        if (dataManager == null || config == null || !config.cropsEnabled) {
            return 1.0;
        }
        
        ChunkPos chunkPos = new ChunkPos(cropPos);
        UUID owner = chunkOwners.get(chunkPos);
        
        if (owner == null) {
            return 1.0;
        }
        
        PlayerAttentionData playerData = dataManager.getPlayerData(owner);
        return playerData.getEfficiencyMultiplier(AttentionType.CROPS, config.maxCropPenalty);
    }
    
    public static void cleanupOldChunks() {
        long now = System.currentTimeMillis();
        long maxAge = 1000 * 60 * 30;
        
        lastVisitedChunks.entrySet().removeIf(entry -> 
            now - entry.getValue() > maxAge);
        
        chunkOwners.keySet().removeIf(key -> !lastVisitedChunks.containsKey(key));
    }
}
