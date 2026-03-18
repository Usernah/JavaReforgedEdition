package net.alnv.javareforged.bootstrap;

import net.neoforged.fml.loading.FMLConfig;
import net.neoforged.neoforgespi.earlywindow.GraphicsBootstrapper;

public final class JavaReforgedGraphicsBootstrapper implements GraphicsBootstrapper {
    private static final String VANILLA_EARLY_WINDOW_PROVIDER = "fmlearlywindow";

    @Override
    public String name() {
        return "javareforged_bootstrap";
    }

    @Override
    public void bootstrap(String[] arguments) {
        FMLConfig.updateConfig(FMLConfig.ConfigValue.EARLY_WINDOW_CONTROL, Boolean.TRUE);
        FMLConfig.updateConfig(FMLConfig.ConfigValue.EARLY_WINDOW_PROVIDER, VANILLA_EARLY_WINDOW_PROVIDER);
    }
}
