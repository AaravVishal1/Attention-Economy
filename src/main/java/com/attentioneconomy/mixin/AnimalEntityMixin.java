package com.attentioneconomy.mixin;

import com.attentioneconomy.AttentionEconomyMod;
import com.attentioneconomy.config.AttentionConfig;
import com.attentioneconomy.systems.AnimalAttentionSystem;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AnimalEntity.class)
public abstract class AnimalEntityMixin {
    
    @Shadow
    private int loveTicks;
    
    @Inject(
        method = "breed",
        at = @At("HEAD")
    )
    private void onBreed(ServerWorld world, AnimalEntity other, CallbackInfo ci) {
        AnimalEntity self = (AnimalEntity)(Object)this;
        
        AttentionConfig config = AttentionEconomyMod.getConfig();
        if (config == null || !config.animalsEnabled) return;
        
        double cooldownMultiplier = AnimalAttentionSystem.getBreedingCooldownMultiplier(self);
        
        if (cooldownMultiplier > 1.0) {
            int extraCooldown = (int)((cooldownMultiplier - 1.0) * 6000);
            self.setBreedingAge(self.getBreedingAge() + extraCooldown);
        }
    }
    
    @Inject(
        method = "canBreedWith",
        at = @At("RETURN"),
        cancellable = true
    )
    private void modifyCanBreedWith(AnimalEntity other, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue()) return;
        
        AnimalEntity self = (AnimalEntity)(Object)this;
        
        AttentionConfig config = AttentionEconomyMod.getConfig();
        if (config == null || !config.animalsEnabled) return;
        
        double cooldownMultiplier = AnimalAttentionSystem.getBreedingCooldownMultiplier(self);
        
        if (cooldownMultiplier > 1.3) {
            if (self.getWorld().random.nextDouble() < (cooldownMultiplier - 1.0) * 0.5) {
                cir.setReturnValue(false);
            }
        }
    }
}
