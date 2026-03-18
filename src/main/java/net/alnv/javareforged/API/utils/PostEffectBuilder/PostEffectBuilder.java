package net.alnv.javareforged.API.utils.PostEffectBuilder;

import java.util.ArrayList;
import java.util.List;

public class PostEffectBuilder {
    private final List<PostEffectConfig> effects = new ArrayList<>();

    public static PostEffectBuilder create() {
        return new PostEffectBuilder();
    }

    public PostEffectBuilder addBlur() {
        return addBlur(5.0f);
    }

    public PostEffectBuilder addBlur(float radius) {
        PostEffectConfig config = new PostEffectConfig(PostEffectType.BLUR);
        config.setUniform("Radius", radius);
        config.setUniform("RadiusMultiplier", 1.0f);
        effects.add(config);
        return this;
    }

    public PostEffectBuilder addWarp() {
        return addWarp(-1.0f, 3.0f);
    }

    public PostEffectBuilder addWarp(float strength, float exponent) {
        PostEffectConfig config = new PostEffectConfig(PostEffectType.WARP);
        // Nombres correctos según warp.json
        config.setUniform("Strength", strength);
        config.setUniform("Exponent", exponent);
        effects.add(config);
        return this;
    }

    public PostEffectBuilder addChromaticAberration() {
        return addChromaticAberration(0.003f);
    }

    public PostEffectBuilder addChromaticAberration(float strength) {
        PostEffectConfig config = new PostEffectConfig(PostEffectType.CHROMATIC_ABERRATION);
        // Nombre correcto según chromatic_aberration.json
        config.setUniform("ChromStrength", strength);
        effects.add(config);
        return this;
    }

    public PostEffectBuilder addBloom() {
        return addBloom(0.6f, 1.5f);
    }

    public PostEffectBuilder addBloom(float threshold, float intensity) {
        PostEffectConfig config = new PostEffectConfig(PostEffectType.BLOOM);
        config.setUniform("Threshold", threshold);
        config.setUniform("Intensity", intensity);
        effects.add(config);
        return this;
    }

    public List<PostEffectConfig> build() {
        return effects;
    }
}