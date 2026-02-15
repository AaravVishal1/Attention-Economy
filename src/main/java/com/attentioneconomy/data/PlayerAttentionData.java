package com.attentioneconomy.data;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PlayerAttentionData {
    public UUID playerId;
    
    public double lastX;
    public double lastY;
    public double lastZ;
    public float lastYaw;
    public float lastPitch;
    public int afkTicks;
    
    public Map<AttentionType, AttentionState> attentionStates;
    
    public PlayerAttentionData(UUID playerId) {
        this.playerId = playerId;
        this.attentionStates = new HashMap<>();
        
        for (AttentionType type : AttentionType.values()) {
            attentionStates.put(type, new AttentionState());
        }
    }
    
    public AttentionState getState(AttentionType type) {
        return attentionStates.computeIfAbsent(type, k -> new AttentionState());
    }
    
    public void attendTo(AttentionType type, double amount) {
        AttentionState state = getState(type);
        state.attentionLevel = Math.min(1.0, state.attentionLevel + amount);
        state.lastAttendedTick = System.currentTimeMillis();
        state.inGracePeriod = true;
    }
    
    public void decay(AttentionType type, double amount) {
        AttentionState state = getState(type);
        if (state.inGracePeriod) return;
        state.attentionLevel = Math.max(0.0, state.attentionLevel - amount);
    }
    
    public double getPenaltyMultiplier(AttentionType type, double maxPenalty) {
        AttentionState state = getState(type);
        double neglectLevel = 1.0 - state.attentionLevel;
        return 1.0 + (neglectLevel * maxPenalty);
    }
    
    public double getEfficiencyMultiplier(AttentionType type, double maxPenalty) {
        AttentionState state = getState(type);
        double neglectLevel = 1.0 - state.attentionLevel;
        return 1.0 - (neglectLevel * maxPenalty);
    }
    
    public static class AttentionState {
        public double attentionLevel = 1.0;
        public long lastAttendedTick = 0;
        public boolean inGracePeriod = true;
        public int gracePeriodRemaining = 0;
        
        public boolean isNeglected() {
            return attentionLevel < 0.8;
        }
        
        public boolean isSeverelyNeglected() {
            return attentionLevel < 0.4;
        }
    }
    
    public enum AttentionType {
        ARMOR,
        TOOLS,
        CROPS,
        FURNACES,
        ANIMALS,
        BEACONS,
        SHIELDS
    }
}
