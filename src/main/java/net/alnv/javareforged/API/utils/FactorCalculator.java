package net.alnv.javareforged.API.utils;

import net.minecraft.Util;

import java.util.Map;
import java.util.WeakHashMap;

public class FactorCalculator {

    private static final Map<Object, AnimationState> states = new WeakHashMap<>();

    public static float animate(Object key, float target, int durationMs) {
        AnimationState state = states.computeIfAbsent(key, k -> new AnimationState());

        // Si la duración es 0 (o negativa), forzamos el valor inmediatamente (Reset/Teletransporte)
        if (durationMs <= 0) {
            state.value = target;
            state.lastTime = Util.getMillis();
            return target;
        }

        long now = Util.getMillis();
        float delta = (float)(now - state.lastTime) / (float)durationMs;
        state.lastTime = now;

        if (state.value < target) {
            state.value = Math.min(state.value + delta, target);
        } else if (state.value > target) {
            state.value = Math.max(state.value - delta, target);
        }

        return state.value;
    }

    private static class AnimationState {
        float value = 0.0f;
        long lastTime = Util.getMillis();
    }
}