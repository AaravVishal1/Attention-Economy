package com.attentioneconomy.data;

import com.attentioneconomy.AttentionEconomyMod;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.WorldSavePath;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class AttentionDataManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String DATA_FILE = "attention_data.json";
    
    private final MinecraftServer server;
    private final Map<UUID, PlayerAttentionData> playerData;
    private Path savePath;
    
    public AttentionDataManager(MinecraftServer server) {
        this.server = server;
        this.playerData = new ConcurrentHashMap<>();
        this.savePath = server.getSavePath(WorldSavePath.ROOT).resolve("attentioneconomy");
    }
    
    public void load() {
        try {
            Files.createDirectories(savePath);
            Path dataFile = savePath.resolve(DATA_FILE);
            
            if (Files.exists(dataFile)) {
                String json = Files.readString(dataFile);
                Type type = new TypeToken<Map<String, SavedPlayerData>>(){}.getType();
                Map<String, SavedPlayerData> saved = GSON.fromJson(json, type);
                
                if (saved != null) {
                    saved.forEach((uuidStr, data) -> {
                        UUID uuid = UUID.fromString(uuidStr);
                        PlayerAttentionData playerAttention = new PlayerAttentionData(uuid);
                        
                        if (data.attentionLevels != null) {
                            data.attentionLevels.forEach((typeStr, level) -> {
                                try {
                                    PlayerAttentionData.AttentionType attType = 
                                        PlayerAttentionData.AttentionType.valueOf(typeStr);
                                    PlayerAttentionData.AttentionState state = playerAttention.getState(attType);
                                    state.attentionLevel = level;
                                    state.inGracePeriod = false;
                                } catch (IllegalArgumentException ignored) {
                                }
                            });
                        }
                        
                        playerData.put(uuid, playerAttention);
                    });
                }
            }
        } catch (IOException e) {
            AttentionEconomyMod.LOGGER.error("Failed to load attention data: ", e);
        }
    }
    
    public void save() {
        try {
            Files.createDirectories(savePath);
            Path dataFile = savePath.resolve(DATA_FILE);
            
            Map<String, SavedPlayerData> toSave = new ConcurrentHashMap<>();
            
            playerData.forEach((uuid, data) -> {
                SavedPlayerData saved = new SavedPlayerData();
                saved.attentionLevels = new ConcurrentHashMap<>();
                
                data.attentionStates.forEach((type, state) -> {
                    saved.attentionLevels.put(type.name(), state.attentionLevel);
                });
                
                toSave.put(uuid.toString(), saved);
            });
            
            Files.writeString(dataFile, GSON.toJson(toSave));
        } catch (IOException e) {
            AttentionEconomyMod.LOGGER.error("Failed to save attention data: ", e);
        }
    }
    
    public void initializePlayer(UUID playerId) {
        playerData.computeIfAbsent(playerId, PlayerAttentionData::new);
    }
    
    public PlayerAttentionData getPlayerData(UUID playerId) {
        return playerData.computeIfAbsent(playerId, PlayerAttentionData::new);
    }
    
    public void removePlayer(UUID playerId) {
        playerData.remove(playerId);
    }
    
    private static class SavedPlayerData {
        Map<String, Double> attentionLevels;
    }
}
