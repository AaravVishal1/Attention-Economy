package com.attentioneconomy.systems;

import com.attentioneconomy.config.AttentionConfig;
import com.attentioneconomy.data.AttentionDataManager;
import net.minecraft.server.network.ServerPlayerEntity;

public interface AttentionSystem {
    void tick(ServerPlayerEntity player, AttentionDataManager dataManager, AttentionConfig config);
    void onAttend(ServerPlayerEntity player, AttentionDataManager dataManager, AttentionConfig config);
}
