package com.attentioneconomy;

import com.attentioneconomy.config.AttentionConfig;
import com.attentioneconomy.data.AttentionDataManager;
import com.attentioneconomy.data.PlayerAttentionData;
import com.attentioneconomy.systems.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.block.entity.BeaconBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AttentionEconomyMod implements ModInitializer {
    public static final String MOD_ID = "attentioneconomy";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    
    private static AttentionDataManager dataManager;
    private static AttentionConfig config;
    
    private ArmorAttentionSystem armorSystem;
    private ToolAttentionSystem toolSystem;
    private CropAttentionSystem cropSystem;
    private FurnaceAttentionSystem furnaceSystem;
    private AnimalAttentionSystem animalSystem;
    private BeaconAttentionSystem beaconSystem;
    private ShieldAttentionSystem shieldSystem;
    
    private int tickCounter = 0;
    private static final int TICK_INTERVAL = 20;
    
    @Override
    public void onInitialize() {
        LOGGER.info("Attention Economy initializing...");
        
        config = AttentionConfig.load();
        
        if (!config.globalEnabled) {
            LOGGER.info("Attention Economy is disabled in config.");
            return;
        }
        
        initializeSystems();
        registerEvents();
        
        LOGGER.info("Attention Economy initialized successfully!");
    }
    
    private void initializeSystems() {
        armorSystem = new ArmorAttentionSystem();
        toolSystem = new ToolAttentionSystem();
        cropSystem = new CropAttentionSystem();
        furnaceSystem = new FurnaceAttentionSystem();
        animalSystem = new AnimalAttentionSystem();
        beaconSystem = new BeaconAttentionSystem();
        shieldSystem = new ShieldAttentionSystem();
    }
    
    private void registerEvents() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            dataManager = new AttentionDataManager(server);
            dataManager.load();
            LOGGER.info("Attention data loaded.");
        });
        
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            if (dataManager != null) {
                dataManager.save();
                LOGGER.info("Attention data saved.");
            }
        });
        
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (dataManager != null) {
                dataManager.initializePlayer(handler.player.getUuid());
            }
        });
        
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            if (dataManager != null) {
                dataManager.save();
            }
        });
        
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (world.isClient() || !(player instanceof ServerPlayerEntity serverPlayer)) {
                return ActionResult.PASS;
            }
            
            if (dataManager == null || !config.globalEnabled) return ActionResult.PASS;
            
            BlockEntity blockEntity = world.getBlockEntity(hitResult.getBlockPos());
            
            if (blockEntity instanceof AbstractFurnaceBlockEntity && config.furnacesEnabled) {
                FurnaceAttentionSystem.onFurnaceInteract(serverPlayer, hitResult.getBlockPos());
            }
            
            if (blockEntity instanceof BeaconBlockEntity && config.beaconsEnabled) {
                BeaconAttentionSystem.onBeaconInteract(serverPlayer, hitResult.getBlockPos());
            }
            
            return ActionResult.PASS;
        });
        
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient() || !(player instanceof ServerPlayerEntity serverPlayer)) {
                return ActionResult.PASS;
            }
            
            if (dataManager == null || !config.globalEnabled) return ActionResult.PASS;
            
            if (entity instanceof AnimalEntity animal && config.animalsEnabled) {
                AnimalAttentionSystem.onAnimalInteract(serverPlayer, animal);
            }
            
            return ActionResult.PASS;
        });
        
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (dataManager == null || !config.globalEnabled) return;
            
            tickCounter++;
            if (tickCounter < TICK_INTERVAL) return;
            tickCounter = 0;
            
            server.getPlayerManager().getPlayerList().forEach(player -> {
                if (player.isCreative() || player.isSpectator()) return;
                if (isPlayerAFK(player)) return;
                
                if (config.armorEnabled) armorSystem.tick(player, dataManager, config);
                if (config.toolsEnabled) toolSystem.tick(player, dataManager, config);
                if (config.cropsEnabled) cropSystem.tick(player, dataManager, config);
                if (config.furnacesEnabled) furnaceSystem.tick(player, dataManager, config);
                if (config.animalsEnabled) animalSystem.tick(player, dataManager, config);
                if (config.beaconsEnabled) beaconSystem.tick(player, dataManager, config);
                if (config.shieldsEnabled) shieldSystem.tick(player, dataManager, config);
            });
        });
    }
    
    private boolean isPlayerAFK(net.minecraft.server.network.ServerPlayerEntity player) {
        if (dataManager == null) return false;
        var playerData = dataManager.getPlayerData(player.getUuid());
        if (playerData == null) return false;
        
        double currentX = player.getX();
        double currentY = player.getY();
        double currentZ = player.getZ();
        float currentYaw = player.getYaw();
        float currentPitch = player.getPitch();
        
        boolean moved = Math.abs(currentX - playerData.lastX) > 0.1 ||
                       Math.abs(currentY - playerData.lastY) > 0.1 ||
                       Math.abs(currentZ - playerData.lastZ) > 0.1 ||
                       Math.abs(currentYaw - playerData.lastYaw) > 1 ||
                       Math.abs(currentPitch - playerData.lastPitch) > 1;
        
        playerData.lastX = currentX;
        playerData.lastY = currentY;
        playerData.lastZ = currentZ;
        playerData.lastYaw = currentYaw;
        playerData.lastPitch = currentPitch;
        
        if (moved) {
            playerData.afkTicks = 0;
        } else {
            playerData.afkTicks++;
        }
        
        return playerData.afkTicks > config.afkThresholdTicks;
    }
    
    public static AttentionDataManager getDataManager() {
        return dataManager;
    }
    
    public static AttentionConfig getConfig() {
        return config;
    }
}
