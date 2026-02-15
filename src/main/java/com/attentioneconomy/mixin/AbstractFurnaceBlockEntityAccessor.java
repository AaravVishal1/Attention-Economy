package com.attentioneconomy.mixin;

import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractFurnaceBlockEntity.class)
public interface AbstractFurnaceBlockEntityAccessor {
    
    @Accessor("cookTime")
    int getCookTime();
    
    @Accessor("cookTime")
    void setCookTime(int cookTime);
    
    @Accessor("cookTimeTotal")
    int getCookTimeTotal();
    
    @Accessor("cookTimeTotal")
    void setCookTimeTotal(int cookTimeTotal);
}
