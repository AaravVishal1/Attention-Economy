package com.attentioneconomy.mixin;

import com.attentioneconomy.AttentionEconomyMod;
import com.attentioneconomy.config.AttentionConfig;
import com.attentioneconomy.systems.ShieldAttentionSystem;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    
    @Inject(
        method = "damageShield",
        at = @At("TAIL")
    )
    private void onDamageShield(float amount, CallbackInfo ci) {
        LivingEntity self = (LivingEntity)(Object)this;
        
        if (!(self instanceof ServerPlayerEntity player)) return;
        
        AttentionConfig config = AttentionEconomyMod.getConfig();
        if (config == null || !config.shieldsEnabled) return;
        
        int extraCooldown = ShieldAttentionSystem.getShieldCooldownAddition(player);
        
        if (extraCooldown > 0) {
            player.getItemCooldownManager().set(player.getActiveItem().getItem(), extraCooldown);
        }
        
        ShieldAttentionSystem.onShieldBlock(player);
    }
}
