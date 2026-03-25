package net.alnv.javareforged.LocalPLayerAPI.input;

import javax.annotation.Nullable;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientHostRuntime;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientRuntimeStateAccess;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;

public final class GameplayKeyStateOverride {
    private GameplayKeyStateOverride() {
    }

    public static Scope suppressIfNotControlling(Minecraft minecraft, int clientContextId) {
        ClientHostRuntime runtime = ClientRuntimeStateAccess.runtime(minecraft);
        if (runtime == null || runtime.isControllingContext(clientContextId)) {
            return Scope.noop();
        }

        KeyMapping[] watchedKeys = watchedKeys(minecraft.options);
        boolean[] states = new boolean[watchedKeys.length];
        for (int index = 0; index < watchedKeys.length; index++) {
            states[index] = watchedKeys[index].isDown();
            watchedKeys[index].setDown(false);
        }
        return new Scope(watchedKeys, states);
    }

    private static KeyMapping[] watchedKeys(Options options) {
        return new KeyMapping[]{
            options.keyUp,
            options.keyDown,
            options.keyLeft,
            options.keyRight,
            options.keyJump,
            options.keyShift,
            options.keySprint,
            options.keyAttack,
            options.keyUse,
            options.keyPickItem
        };
    }

    public static final class Scope implements AutoCloseable {
        @Nullable
        private final KeyMapping[] watchedKeys;
        @Nullable
        private final boolean[] states;

        private Scope(@Nullable KeyMapping[] watchedKeys, @Nullable boolean[] states) {
            this.watchedKeys = watchedKeys;
            this.states = states;
        }

        private static Scope noop() {
            return new Scope(null, null);
        }

        @Override
        public void close() {
            if (this.watchedKeys == null || this.states == null) {
                return;
            }

            for (int index = 0; index < this.watchedKeys.length; index++) {
                this.watchedKeys[index].setDown(this.states[index]);
            }
        }
    }
}
