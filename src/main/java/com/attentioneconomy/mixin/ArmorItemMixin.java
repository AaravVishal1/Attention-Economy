package com.attentioneconomy.mixin;

import com.attentioneconomy.AttentionEconomyMod;
import com.attentioneconomy.config.AttentionConfig;
import com.attentioneconomy.data.AttentionDataManager;
import com.attentioneconomy.systems.ArmorAttentionSystem;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Random;
import java.util.function.Consumer;

@Mixin(ItemStack.class)
public abstract class ArmorItemMixin {
    
    private static final Random RANDOM = new Random();
    
    @Inject(
        method = "damage(ILnet/minecraft/entity/LivingEntity;Ljava/util/function/Consumer;)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private <T extends LivingEntity> void onDamage(int amount, T entity, Consumer<T> breakCallback, CallbackInfo ci) {
        if (!(entity instanceof ServerPlayerEntity player)) return;
        
        ItemStack self = (ItemStack)(Object)this;
        if (!(self.getItem() instanceof ArmorItem)) return;
        
        AttentionConfig config = AttentionEconomyMod.getConfig();
        AttentionDataManager dataManager = AttentionEconomyMod.getDataManager();
        
        if (config == null || dataManager == null || !config.armorEnabled) return;
        if (player.isCreative() || player.isSpectator()) return;
        
        double multiplier = ArmorAttentionSystem.getDurabilityDamageMultiplier(player);
        
        if (multiplier > 1.0 && RANDOM.nextDouble() < (multiplier - 1.0)) {
            int extraDamage = 1;
            self.setDamage(self.getDamage() + extraDamage);
        }
    }
}
