package com.attentioneconomy.config;

import com.attentioneconomy.AttentionEconomyMod;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class AttentionConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String CONFIG_FILE = "attentioneconomy.json";
    
    public boolean globalEnabled = true;
    
    public boolean armorEnabled = true;
    public boolean toolsEnabled = true;
    public boolean cropsEnabled = true;
    public boolean furnacesEnabled = true;
    public boolean animalsEnabled = true;
    public boolean beaconsEnabled = true;
    public boolean shieldsEnabled = true;
    
    public int gracePeriodTicks = 6000;
    public double decayRate = 1.0;
    public double recoveryRate = 2.0;
    public double hardcoreMultiplier = 1.5;
    
    public int afkThresholdTicks = 1200;
    
    public double maxArmorPenalty = 0.5;
    public double maxToolPenalty = 0.4;
    public double maxCropPenalty = 0.6;
    public double maxFurnacePenalty = 0.5;
    public double maxAnimalPenalty = 0.5;
    public double maxBeaconPenalty = 0.3;
    public double maxShieldPenalty = 0.4;
    
    public int armorAttentionRadius = 0;
    public int toolAttentionRadius = 0;
    public int cropAttentionRadius = 16;
    public int furnaceAttentionRadius = 8;
    public int animalAttentionRadius = 16;
    public int beaconAttentionRadius = 32;
    public int shieldAttentionRadius = 0;
    
    public int armorDecayTime = 12000;
    public int toolDecayTime = 6000;
    public int cropDecayTime = 24000;
    public int furnaceDecayTime = 12000;
    public int animalDecayTime = 24000;
    public int beaconDecayTime = 18000;
    public int shieldDecayTime = 6000;
    
    public static AttentionConfig load() {
        Path configPath = FabricLoader.getInstance().getConfigDir().resolve(CONFIG_FILE);
        
        if (Files.exists(configPath)) {
            try {
                String json = Files.readString(configPath);
                AttentionConfig config = GSON.fromJson(json, AttentionConfig.class);
                if (config != null) {
                    config.save();
                    return config;
                }
            } catch (IOException e) {
                AttentionEconomyMod.LOGGER.error("Failed to load config: ", e);
            }
        }
        
        AttentionConfig config = new AttentionConfig();
        config.save();
        return config;
    }
    
    public void save() {
        Path configPath = FabricLoader.getInstance().getConfigDir().resolve(CONFIG_FILE);
        try {
            Files.writeString(configPath, GSON.toJson(this));
        } catch (IOException e) {
            AttentionEconomyMod.LOGGER.error("Failed to save config: ", e);
        }
    }
}
