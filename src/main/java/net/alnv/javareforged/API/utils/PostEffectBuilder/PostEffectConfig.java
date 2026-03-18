package net.alnv.javareforged.API.utils.PostEffectBuilder;

import java.util.HashMap;
import java.util.Map;

public class PostEffectConfig {
    private final PostEffectType type;
    private final Map<String, Float> uniforms = new HashMap<>();

    public PostEffectConfig(PostEffectType type) {
        this.type = type;
    }

    public PostEffectType getType() {
        return type;
    }

    public Map<String, Float> getUniforms() {
        return uniforms;
    }

    public PostEffectConfig setUniform(String name, float value) {
        this.uniforms.put(name, value);
        return this;
    }
}