package net.alnv.javareforged.LocalPLayerAPI.split;

public enum GpuTrafficStage {
    LEVEL_RENDER,
    COMPILE_SECTIONS,
    SECTION_UPLOAD,
    SECTION_INDEX_UPLOAD,
    BUFFER_BATCH,
    SECTION_LAYER,
    SKY,
    CLOUDS,
    WEATHER,
    WORLD_BORDER
}
