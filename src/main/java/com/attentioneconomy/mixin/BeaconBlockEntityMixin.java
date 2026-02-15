package com.attentioneconomy.mixin;

import com.attentioneconomy.AttentionEconomyMod;
import com.attentioneconomy.config.AttentionConfig;
import com.attentioneconomy.systems.BeaconAttentionSystem;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BeaconBlockEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(BeaconBlockEntity.class)
public abstract class BeaconBlockEntityMixin {
    
    @Shadow
    StatusEffect primary;
    
    @Shadow
    StatusEffect secondary;
    
    @Shadow
    int level;
    
    @Inject(
        method = "applyPlayerEffects",
        at = @At("HEAD"),
        cancellable = true
    )
    private static void modifyPlayerEffects(World world, BlockPos pos, int beaconLevel, StatusEffect primaryEffect, StatusEffect secondaryEffect, CallbackInfo ci) {
        if (world.isClient()) return;
        
        AttentionConfig config = AttentionEconomyMod.getConfig();
        if (config == null || !config.beaconsEnabled) return;
        
        double durationMultiplier = BeaconAttentionSystem.getEffectDurationMultiplier(world, pos);
        int amplifierReduction = BeaconAttentionSystem.getEffectAmplifierReduction(world, pos);
        
        if (durationMultiplier >= 1.0 && amplifierReduction == 0) return;
        
        ci.cancel();
        
        double range = beaconLevel * 10 + 10;
        Box box = new Box(pos).expand(range).stretch(0.0, world.getHeight(), 0.0);
        List<PlayerEntity> players = world.getNonSpectatingEntities(PlayerEntity.class, box);
        
        int baseDuration = (int)((9 + beaconLevel * 2) * 20 * durationMultiplier);
        int amplifier = Math.max(0, (beaconLevel >= 4 && primaryEffect == secondaryEffect ? 1 : 0) - amplifierReduction);
        
        for (PlayerEntity player : players) {
            if (primaryEffect != null) {
                player.addStatusEffect(new StatusEffectInstance(primaryEffect, baseDuration, amplifier, true, true));
            }
            
            if (beaconLevel >= 4 && primaryEffect != secondaryEffect && secondaryEffect != null) {
                player.addStatusEffect(new StatusEffectInstance(secondaryEffect, baseDuration, 0, true, true));
            }
        }
    }
}
