package net.alnv.javareforged.multilocalplayer;

public record MultiLocalPlayerConfig(int totalInstances, int childHeapMb, long pollIntervalMs, boolean childProcess) {
    public static final String PROP_PREFIX = "javareforged.multilocalplayer.";
    public static final String PROP_INSTANCES = PROP_PREFIX + "instances";
    public static final String PROP_CHILD = PROP_PREFIX + "child";
    public static final String PROP_CHILD_HEAP_MB = PROP_PREFIX + "childHeapMb";
    public static final String PROP_POLL_MS = PROP_PREFIX + "pollMs";
    public static final String PROP_SLOT = PROP_PREFIX + "slot";

    public static MultiLocalPlayerConfig fromSystemProperties() {
        int configuredInstances = Integer.getInteger(PROP_INSTANCES, 1);
        int totalInstances = Math.max(1, Math.min(4, configuredInstances));
        int childHeapMb = Math.max(512, Integer.getInteger(PROP_CHILD_HEAP_MB, 2048));
        long pollIntervalMs = Math.max(100L, Long.getLong(PROP_POLL_MS, 250L));
        boolean childProcess = Boolean.getBoolean(PROP_CHILD);
        return new MultiLocalPlayerConfig(totalInstances, childHeapMb, pollIntervalMs, childProcess);
    }

    public boolean enabled() {
        return !this.childProcess && this.totalInstances > 1;
    }

    public int childCount() {
        return Math.max(0, this.totalInstances - 1);
    }
}
