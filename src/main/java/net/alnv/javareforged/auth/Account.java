package net.alnv.javareforged.auth;

import java.util.UUID;

public class Account {
    public enum Type {
        MICROSOFT,
        OFFLINE
    }

    private final Type type;
    private final String username;
    private final UUID uuid;
    
    // Datos específicos de Microsoft (null si es Offline)
    private String accessToken;
    private String refreshToken;
    private long tokenExpiry; // Timestamp de expiración

    // Caché visual
    private String skinUrl;

    // Constructor para Offline
    public Account(String username) {
        this.type = Type.OFFLINE;
        this.username = username;
        // Generar UUID offline basado en el nombre (estándar de Minecraft)
        this.uuid = UUID.nameUUIDFromBytes(("OfflinePlayer:" + username).getBytes());
        this.accessToken = null;
        this.refreshToken = null;
    }

    // Constructor para Microsoft
    public Account(String username, UUID uuid, String accessToken, String refreshToken, long expiresInSeconds) {
        this.type = Type.MICROSOFT;
        this.username = username;
        this.uuid = uuid;
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.tokenExpiry = System.currentTimeMillis() + (expiresInSeconds * 1000);
    }

    public boolean isExpired() {
        if (type == Type.OFFLINE) return false;
        // Consideramos expirado si falta poco (ej: 5 minutos) para evitar fallos en mitad de juego
        return System.currentTimeMillis() > (tokenExpiry - 300000);
    }

    // Getters
    public Type getType() { return type; }
    public String getUsername() { return username; }
    public UUID getUuid() { return uuid; }
    public String getAccessToken() { return accessToken; }
    public String getRefreshToken() { return refreshToken; }
    public String getSkinUrl() { return skinUrl; }

    // Setters (para actualizar tokens o skin)
    public void updateTokens(String newAccess, String newRefresh, long expiresInSeconds) {
        this.accessToken = newAccess;
        this.refreshToken = newRefresh;
        this.tokenExpiry = System.currentTimeMillis() + (expiresInSeconds * 1000);
    }

    public void setSkinUrl(String skinUrl) {
        this.skinUrl = skinUrl;
    }
}