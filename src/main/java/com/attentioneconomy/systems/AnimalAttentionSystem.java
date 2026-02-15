package com.attentioneconomy.systems;

import com.attentioneconomy.config.AttentionConfig;
import com.attentioneconomy.data.AttentionDataManager;
import com.attentioneconomy.data.PlayerAttentionData;
import com.attentioneconomy.data.PlayerAttentionData.AttentionType;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Box;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class AnimalAttentionSystem implements AttentionSystem {
    
    private static final Map<UUID, UUID> animalOwners = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> lastInteracted = new ConcurrentHashMap<>();
    
    @Override
    public void tick(ServerPlayerEntity player, AttentionDataManager dataManager, AttentionConfig config) {
        PlayerAttentionData playerData = dataManager.getPlayerData(player.getUuid());
        PlayerAttentionData.AttentionState state = playerData.getState(AttentionType.ANIMALS);
        
        boolean nearAnimals = isNearAnimals(player, config.animalAttentionRadius);
        
        if (nearAnimals) {
            markNearbyAnimalsAsOwned(player, config.animalAttentionRadius);
            
            double recoveryAmount = (config.recoveryRate / config.animalDecayTime) * 20;
            playerData.attendTo(AttentionType.ANIMALS, recoveryAmount);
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
        
        boolean hasOwnedAnimals = animalOwners.containsValue(player.getUuid());
        if (hasOwnedAnimals) {
            double decayAmount = (config.decayRate / config.animalDecayTime) * 20;
            playerData.decay(AttentionType.ANIMALS, decayAmount);
        }
    }
    
    @Override
    public void onAttend(ServerPlayerEntity player, AttentionDataManager dataManager, AttentionConfig config) {
        if (dataManager == null) return;
        
        PlayerAttentionData playerData = dataManager.getPlayerData(player.getUuid());
        double recoveryAmount = (config.recoveryRate / config.animalDecayTime) * 40;
        playerData.attendTo(AttentionType.ANIMALS, recoveryAmount);
        
        PlayerAttentionData.AttentionState state = playerData.getState(AttentionType.ANIMALS);
        state.gracePeriodRemaining = config.gracePeriodTicks / 20;
    }
    
    private boolean isNearAnimals(ServerPlayerEntity player, int radius) {
        Box searchBox = player.getBoundingBox().expand(radius);
        List<AnimalEntity> animals = player.getWorld().getEntitiesByClass(
            AnimalEntity.class, searchBox, animal -> true);
        return !animals.isEmpty();
    }
    
    private void markNearbyAnimalsAsOwned(ServerPlayerEntity player, int radius) {
        Box searchBox = player.getBoundingBox().expand(radius);
        List<AnimalEntity> animals = player.getWorld().getEntitiesByClass(
            AnimalEntity.class, searchBox, animal -> true);
        
        for (AnimalEntity animal : animals) {
            animalOwners.put(animal.getUuid(), player.getUuid());
            lastInteracted.put(animal.getUuid(), System.currentTimeMillis());
        }
    }
    
    public static void onAnimalInteract(ServerPlayerEntity player, AnimalEntity animal) {
        animalOwners.put(animal.getUuid(), player.getUuid());
        lastInteracted.put(animal.getUuid(), System.currentTimeMillis());
        
        AttentionDataManager dataManager = com.attentioneconomy.AttentionEconomyMod.getDataManager();
        AttentionConfig config = com.attentioneconomy.AttentionEconomyMod.getConfig();
        
        if (dataManager != null && config != null && config.animalsEnabled) {
            new AnimalAttentionSystem().onAttend(player, dataManager, config);
        }
    }
    
    public static double getBreedingCooldownMultiplier(AnimalEntity animal) {
        AttentionDataManager dataManager = com.attentioneconomy.AttentionEconomyMod.getDataManager();
        AttentionConfig config = com.attentioneconomy.AttentionEconomyMod.getConfig();
        
        if (dataManager == null || config == null || !config.animalsEnabled) {
            return 1.0;
        }
        
        UUID owner = animalOwners.get(animal.getUuid());
        if (owner == null) {
            return 1.0;
        }
        
        PlayerAttentionData playerData = dataManager.getPlayerData(owner);
        return playerData.getPenaltyMultiplier(AttentionType.ANIMALS, config.maxAnimalPenalty);
    }
    
    public static void cleanupDeadAnimals() {
        long now = System.currentTimeMillis();
        long maxAge = 1000 * 60 * 60;
        
        lastInteracted.entrySet().removeIf(entry -> 
            now - entry.getValue() > maxAge);
        
        animalOwners.keySet().removeIf(key -> !lastInteracted.containsKey(key));
    }
}
