package net.alnv.javareforged.API.components.meta;

// Ya no necesitamos GSON, así que podemos eliminar estas importaciones.
// import com.google.gson.Gson;
// import com.google.gson.GsonBuilder;

import net.alnv.javareforged.API.utils.ResLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.Resource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.InputStreamReader;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class GenXMetaManager {
    private static final Logger LOGGER = LogManager.getLogger();
    // Ya no necesitamos GSON.
    // private static final Gson GSON = new GsonBuilder().create();
    private static final String SUFFIX = ".genxmeta";
    private static final GenXMetaManager INSTANCE = new GenXMetaManager();

    private final Map<ResLoader, Optional<GenXMeta>> cache = new HashMap<>();

    private GenXMetaManager() {}

    public static GenXMetaManager getInstance() {
        return INSTANCE;
    }

    public Optional<GenXMeta> getMeta(ResLoader texture) {
        if (cache.containsKey(texture)) {
            return cache.get(texture);
        }

        String metaPath = texture.res().toString() + SUFFIX;
        ResLoader metaLoader = ResLoader.PARSE(metaPath);

        try {
            Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(metaLoader.res());

            if (resource.isPresent()) {
                try (Reader reader = new InputStreamReader(resource.get().open())) {
                    // --- ¡AQUÍ ESTÁ EL CAMBIO! ---
                    // ANTES:
                    // GenXMeta meta = GSON.fromJson(reader, GenXMeta.class);
                    // AHORA:
                    GenXMeta meta = GenXMetaParser.parse(reader); // Usamos nuestro parser

                    if (meta != null && meta.type != null && meta.atlasWidth > 0 && meta.atlasHeight > 0) {
                        cache.put(texture, Optional.of(meta));
                        return Optional.of(meta);
                    }
                }
            }
        } catch (Exception ignored) {
            // El archivo no existe o hubo un error al parsear, lo cual es normal.
        }

        cache.put(texture, Optional.empty());
        return Optional.empty();
    }

    public void clearCache() {
        LOGGER.info("Clearing GenX metadata cache.");
        cache.clear();
    }
}