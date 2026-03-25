package net.alnv.javareforged.LocalPLayerAPI.context;

import com.mojang.authlib.GameProfile;
import java.net.SocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import javax.annotation.Nullable;
import net.alnv.javareforged.LocalPLayerAPI.audio.ContextualSoundRouting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientHandshakePacketListenerImpl;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.login.ClientLoginPacketListener;
import net.minecraft.network.protocol.login.ServerboundHelloPacket;

public final class ClientContextSession {
    private static final long RECONNECT_DELAY_MS = 1000L;

    private final int clientContextId;
    @Nullable
    private final GameProfile profile;
    private final ClientScreenLifecycle screenLifecycle;
    @Nullable
    private Connection connection;
    private long lastConnectAttemptMs;
    @Nullable
    private ClientLevel boundRenderLevel;
    private boolean rendererInitialized;
    private boolean joining;

    public ClientContextSession(int clientContextId, @Nullable GameProfile profile) {
        this.clientContextId = clientContextId;
        this.profile = profile;
        this.screenLifecycle = new ClientScreenLifecycle(clientContextId);
        this.joining = this.isSecondary();
    }

    public int clientContextId() {
        return this.clientContextId;
    }

    public boolean isSecondary() {
        return this.profile != null;
    }

    @Nullable
    public GameProfile profile() {
        return this.profile;
    }

    @Nullable
    public Connection connection() {
        return this.connection;
    }

    public void setConnection(@Nullable Connection connection) {
        this.connection = connection;
        if (connection == null && this.isSecondary()) {
            this.joining = true;
        }
    }

    public boolean isConnected() {
        return this.connection != null && this.connection.isConnected();
    }

    public void ensureConnected(Minecraft minecraft, ClientHostRuntime runtime) {
        if (!this.isSecondary()) {
            ClientPacketListener listener = runtime.primaryPacketListener();
            if (listener != null) {
                Connection primaryConnection = listener.getConnection();
                if (primaryConnection != null) {
                    this.connection = primaryConnection;
                    runtime.bindConnection(primaryConnection, this.clientContextId);
                }
            }
            return;
        }

        ClientContext primaryContext = runtime.primaryContext();
        if (primaryContext.level() == null || minecraft.getSingleplayerServer() == null || primaryContext.player() == null) {
            this.disconnect(runtime);
            return;
        }

        if (this.connection != null) {
            if (!this.connection.isConnected()) {
                this.disconnect(runtime);
            }
            return;
        }

        long now = System.currentTimeMillis();
        if (now - this.lastConnectAttemptMs < RECONNECT_DELAY_MS) {
            return;
        }
        this.lastConnectAttemptMs = now;

        SocketAddress address = minecraft.getSingleplayerServer().getConnection().startMemoryChannel();
        Connection newConnection = Connection.connectToLocalServer(address);
        runtime.bindConnection(newConnection, this.clientContextId);
        ClientHandshakePacketListenerImpl listener = new ClientHandshakePacketListenerImpl(
            newConnection,
            minecraft,
            null,
            null,
            false,
            null,
            component -> {},
            null
        );
        newConnection.initiateServerboundPlayConnection("local", 0, (ClientLoginPacketListener)listener);
        newConnection.send((Packet<?>)new ServerboundHelloPacket(this.profile.getName(), this.profile.getId()));
        this.connection = newConnection;
    }

    public void disconnect(ClientHostRuntime runtime) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null) {
            ContextualSoundRouting.stopContextSounds(minecraft, this.clientContextId);
        }
        Connection connection = this.connection;
        if (connection != null) {
            runtime.unbindConnection(connection);
            connection.disconnect(Component.literal("Closing client context session"));
        }
        this.connection = null;
        this.boundRenderLevel = null;
        this.rendererInitialized = false;
        this.joining = this.isSecondary();
    }

    public static GameProfile profileFor(LocalPlayer primaryPlayer, int ordinal) {
        String name = primaryPlayer.getGameProfile().getName() + ordinal;
        UUID uuid = UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8));
        return new GameProfile(uuid, name);
    }

    ClientScreenLifecycle screenLifecycle() {
        return this.screenLifecycle;
    }

    @Nullable
    ClientLevel boundRenderLevel() {
        return this.boundRenderLevel;
    }

    void bindRenderLevel(@Nullable ClientLevel level) {
        this.boundRenderLevel = level;
    }

    boolean rendererInitialized() {
        return this.rendererInitialized;
    }

    void setRendererInitialized(boolean rendererInitialized) {
        this.rendererInitialized = rendererInitialized;
    }

    boolean isJoining() {
        return this.joining;
    }

    void setJoining(boolean joining) {
        this.joining = this.isSecondary() && joining;
    }
}
