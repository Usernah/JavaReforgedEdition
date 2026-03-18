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

    // El token listo para inyectarse en el juego
    private String accessToken;

    // El archivo mágico de HyCraftHD (codificado en Base64) para renovar la sesión sin navegador
    private String authFileDataBase64;

    // Caché visual
    private String skinUrl;

    // Constructor para Offline
    public Account(String username) {
        this.type = Type.OFFLINE;
        this.username = username;
        this.uuid = UUID.nameUUIDFromBytes(("OfflinePlayer:" + username).getBytes());
        this.accessToken = null;
        this.authFileDataBase64 = null;
    }

    // Constructor para Microsoft
    public Account(String username, UUID uuid, String accessToken, String authFileDataBase64) {
        this.type = Type.MICROSOFT;
        this.username = username;
        this.uuid = uuid;
        this.accessToken = accessToken;
        this.authFileDataBase64 = authFileDataBase64;
    }

    // Getters
    public Type getType() { return type; }
    public String getUsername() { return username; }
    public UUID getUuid() { return uuid; }
    public String getAccessToken() { return accessToken; }
    public String getAuthFileDataBase64() { return authFileDataBase64; }
    public String getSkinUrl() { return skinUrl; }

    // Setters
    public void updateSession(String newAccess, String newAuthFile) {
        this.accessToken = newAccess;
        this.authFileDataBase64 = newAuthFile;
    }

    public void setSkinUrl(String skinUrl) {
        this.skinUrl = skinUrl;
    }
}