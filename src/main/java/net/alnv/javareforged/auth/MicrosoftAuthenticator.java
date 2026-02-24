package net.alnv.javareforged.auth;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpServer;
import net.minecraft.Util;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class MicrosoftAuthenticator {

    private static final String CLIENT_ID = "970c8b0d-5a48-4ce6-b6e3-462ec1578f91";

    // Configuración fija del usuario
    private static final String REDIRECT_URI = "http://localhost:25585";
    private static final int PORT = 25585;

    private static final String SCOPE = "XboxLive.signin offline_access";
    
    private static final HttpClient CLIENT = HttpClient.newHttpClient();
    private static final Gson GSON = new Gson();
    
    private static HttpServer server;

    public static class DeviceCodeResponse {
        public String user_code;
        public String verification_uri;
    }

    public static CompletableFuture<Account> loginWithBrowser() {
        CompletableFuture<Account> future = new CompletableFuture<>();
        
        try {
            if (server != null) stopServer();
            server = HttpServer.create(new InetSocketAddress(PORT), 0);
            
            // Escuchar en la raíz "/" ya que la URI es http://localhost:25585
            server.createContext("/", exchange -> {
                String query = exchange.getRequestURI().getQuery();
                String code = null;

                if (query != null && query.contains("code=")) {
                    for (String param : query.split("&")) {
                        if (param.startsWith("code=")) {
                            code = param.split("=")[1];
                            break;
                        }
                    }
                }

                String responseText = "<html><body><h1>¡Login Exitoso!</h1><p>Puedes cerrar esta ventana y volver al juego.</p><script>window.close()</script></body></html>";
                if (code == null) {
                    // Ignorar peticiones sin código (ej: favicon.ico)
                    if (!exchange.getRequestURI().getPath().equals("/")) {
                        exchange.sendResponseHeaders(404, -1);
                        return;
                    }
                    responseText = "<html><body><h1>Error</h1><p>No se recibió el código.</p></body></html>";
                    future.completeExceptionally(new RuntimeException("No se recibió código de autorización."));
                }

                exchange.sendResponseHeaders(200, responseText.getBytes(StandardCharsets.UTF_8).length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(responseText.getBytes(StandardCharsets.UTF_8));
                }

                if (code != null) {
                    String finalCode = code;
                    new Thread(() -> processCode(finalCode, future)).start();
                }

                new Thread(() -> {
                    try { Thread.sleep(1000); } catch (InterruptedException e) {}
                    stopServer();
                }).start();
            });

            server.start();

            String authUrl = "https://login.microsoftonline.com/consumers/oauth2/v2.0/authorize" +
                    "?client_id=" + CLIENT_ID +
                    "&response_type=code" +
                    "&redirect_uri=" + URLEncoder.encode(REDIRECT_URI, StandardCharsets.UTF_8) +
                    "&scope=" + URLEncoder.encode(SCOPE, StandardCharsets.UTF_8);

            Util.getPlatform().openUri(URI.create(authUrl));

        } catch (IOException e) {
            future.completeExceptionally(e);
        }

        return future;
    }
    
    public static void stopServer() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
    }
    
    public static CompletableFuture<DeviceCodeResponse> requestDeviceCode() {
        return CompletableFuture.failedFuture(new UnsupportedOperationException("Usar loginWithBrowser()"));
    }
    public static CompletableFuture<Account> pollForToken(DeviceCodeResponse d) {
        return CompletableFuture.failedFuture(new UnsupportedOperationException("Usar loginWithBrowser()"));
    }
    public static void stopPolling() { stopServer(); }

    private static void processCode(String code, CompletableFuture<Account> future) {
        try {
            TokenResponse msToken = getMicrosoftToken(code);
            String xblToken = authXboxLive(msToken.access_token);
            XstsResponse xsts = authXsts(xblToken);
            String mcToken = authMinecraft(xsts.Token, xsts.uhs);
            MinecraftProfile profile = getMinecraftProfile(mcToken);

            Account account = new Account(
                    profile.name,
                    profile.id,
                    msToken.access_token,
                    msToken.refresh_token,
                    msToken.expires_in
            );

            if (!profile.skins.isEmpty()) {
                account.setSkinUrl(profile.skins.get(0).url);
            }

            future.complete(account);

        } catch (Exception e) {
            future.completeExceptionally(e);
        }
    }

    private static class TokenResponse { String access_token; String refresh_token; int expires_in; }
    private static class XblResponse { String Token; }
    private static class XstsResponse { String Token; DisplayClaims DisplayClaims; String uhs; 
        static class DisplayClaims { Xui[] xui; }
        static class Xui { String uhs; }
    }
    private static class McAuthResponse { String access_token; }
    private static class MinecraftProfile { String name; UUID id; java.util.List<Skin> skins; 
        static class Skin { String url; }
    }

    private static TokenResponse getMicrosoftToken(String code) throws Exception {
        String body = "client_id=" + CLIENT_ID +
                "&code=" + code +
                "&grant_type=authorization_code" +
                "&redirect_uri=" + URLEncoder.encode(REDIRECT_URI, StandardCharsets.UTF_8);

        return post("https://login.microsoftonline.com/consumers/oauth2/v2.0/token", body, TokenResponse.class);
    }

    private static String authXboxLive(String msToken) throws Exception {
        JsonObject props = new JsonObject();
        props.addProperty("AuthMethod", "RPS");
        props.addProperty("SiteName", "user.auth.xboxlive.com");
        // FIX: Quitar "d=" según recomendación
        props.addProperty("RpsTicket", "d=" + msToken);
        // Nota: La documentación oficial de Xbox Live Auth dice que debe ser "d=" + token.
        // Si falla con "d=", probaremos sin él. Pero el estándar es con "d=".
        // El error 403 suele ser por falta de User-Agent o cuenta sin perfil Xbox.

        JsonObject req = new JsonObject();
        req.add("Properties", props);
        req.addProperty("RelyingParty", "http://auth.xboxlive.com");
        req.addProperty("TokenType", "JWT");

        XblResponse res = postJson("https://user.auth.xboxlive.com/user/authenticate", req, XblResponse.class);
        return res.Token;
    }

    private static XstsResponse authXsts(String xblToken) throws Exception {
        JsonObject props = new JsonObject();
        props.addProperty("SandboxId", "RETAIL");
        com.google.gson.JsonArray tokens = new com.google.gson.JsonArray();
        tokens.add(xblToken);
        props.add("UserTokens", tokens);

        JsonObject req = new JsonObject();
        req.add("Properties", props);
        req.addProperty("RelyingParty", "rp://api.minecraftservices.com/");
        req.addProperty("TokenType", "JWT");

        XstsResponse res = postJson("https://xsts.auth.xboxlive.com/xsts/authorize", req, XstsResponse.class);
        res.uhs = res.DisplayClaims.xui[0].uhs;
        return res;
    }

    private static String authMinecraft(String xstsToken, String uhs) throws Exception {
        JsonObject req = new JsonObject();
        req.addProperty("identityToken", "XBL3.0 x=" + uhs + ";" + xstsToken);
        return postJson("https://api.minecraftservices.com/authentication/login_with_xbox", req, McAuthResponse.class).access_token;
    }

    private static MinecraftProfile getMinecraftProfile(String mcToken) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://api.minecraftservices.com/minecraft/profile"))
                .header("Authorization", "Bearer " + mcToken)
                .GET()
                .build();

        HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            System.err.println("URL: Profile");
            System.err.println("BODY ERROR: " + response.body());
            throw new RuntimeException("Error obteniendo perfil: " + response.statusCode());
        }

        return GSON.fromJson(response.body(), MinecraftProfile.class);
    }

    private static <T> T post(String url, String body, Class<T> type) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .header("User-Agent", "JavaReforged/1.0") // FIX: Añadir User-Agent
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() >= 400) {
            System.err.println("URL: " + url);
            System.err.println("BODY ERROR: " + response.body()); // FIX: Logging detallado
            throw new RuntimeException("Error HTTP " + response.statusCode() + ": " + response.body());
        }
        return GSON.fromJson(response.body(), type);
    }

    private static <T> T postJson(String url, JsonObject json, Class<T> type) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .header("User-Agent", "JavaReforged/1.0") // FIX: Añadir User-Agent
                .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(json)))
                .build();

        HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() >= 400) {
            System.err.println("URL: " + url);
            System.err.println("BODY ERROR: " + response.body()); // FIX: Logging detallado
            throw new RuntimeException("Error HTTP " + response.statusCode());
        }
        return GSON.fromJson(response.body(), type);
    }
}