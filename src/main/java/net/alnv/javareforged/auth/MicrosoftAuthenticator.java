package net.alnv.javareforged.auth;

import net.hycrafthd.minecraft_authenticator.login.AuthenticationFile;
import net.hycrafthd.minecraft_authenticator.login.Authenticator;
import net.hycrafthd.minecraft_authenticator.login.User;
import net.hycrafthd.simple_minecraft_authenticator.method.AuthenticationMethod;
import net.hycrafthd.simple_minecraft_authenticator.method.WebAuthentication;
import net.hycrafthd.simple_minecraft_authenticator.result.AuthenticationResult;
import net.minecraft.Util;

import java.net.URI;
import java.util.Base64;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MicrosoftAuthenticator {

    // Usamos un solo hilo persistente para evitar que el GC cierre el servidor local
    private static final ExecutorService loginExecutor = Executors.newSingleThreadExecutor();

    public static CompletableFuture<Account> loginWithBrowser() {
        CompletableFuture<Account> future = new CompletableFuture<>();

        // 1. Instanciamos WebAuthentication (usará el puerto 0 / aleatorio) [cite: 16]
        AuthenticationMethod method = new WebAuthentication(System.out, loginExecutor);

        // 2. Definimos qué hacer cuando salga la URL de login [cite: 36]
        method.registerLoginUrlCallback(url -> {
            System.out.println("🌍 Abriendo URL de autenticación...");
            Util.getPlatform().openUri(URI.create(url.toString()));
        });

        // 3. Ejecutamos en un hilo separado para que initalAuthentication() no bloquee el juego
        new Thread(() -> {
            try {
                // Esto inicia los 3 manejadores de peticiones (Login, Response, Result) [cite: 19-21]
                AuthenticationResult result = method.initalAuthentication();

                if (result == null) {
                    throw new Exception("El resultado de la autenticación fue nulo.");
                }

                // 4. Construimos el autenticador final y ejecutamos la validación [cite: 53]
                Authenticator auth = result.buildAuthenticator(false);
                auth.run(); // Aquí se obtienen los tokens XSTS y el Perfil

                // 5. Extraemos el usuario (User es un record)
                User msUser = auth.getUser().orElseThrow(() -> new Exception("No se encontró perfil de Mojang."));

                // 6. Preparamos el archivo de sesión para el AccountStorage [cite: 52]
                AuthenticationFile authFile = result.getFile();
                String authFileData = Base64.getEncoder().encodeToString(authFile.writeCompressed());

                // Formateamos el UUID para Minecraft
                String uuidStr = msUser.uuid().replaceFirst("(\\p{XDigit}{8})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}+)", "$1-$2-$3-$4-$5");

                Account account = new Account(msUser.name(), UUID.fromString(uuidStr), msUser.accessToken(), authFileData);
                future.complete(account);

            } catch (Exception e) {
                // Aquí capturamos el "An exception in the simple authenticator occured"
                System.err.println("❌ Fallo en el flujo de autenticación: " + e.getMessage());
                e.printStackTrace();
                future.completeExceptionally(e);
            }
        }).start();

        return future;
    }

    public static void stopServer() {
        // En esta librería no hay un 'stop' manual, se cierra al terminar runInitalAuthentication() [cite: 23]
    }
}