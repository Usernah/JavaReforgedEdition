package net.alnv.javareforged.auth;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.minecraft.client.Minecraft;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.attribute.DosFileAttributeView;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

public class AccountStorage {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FOLDER_NAME = ".javareforged";
    private static final String FILE_NAME = "accounts.dat"; // Extensión .dat para que no parezca editable

    private static File getStorageFile() {
        File gameDir = Minecraft.getInstance().gameDirectory;
        File folder = new File(gameDir, FOLDER_NAME);
        
        if (!folder.exists()) {
            folder.mkdirs();
            // Intentar ocultar la carpeta en Windows
            try {
                Files.setAttribute(folder.toPath(), "dos:hidden", true);
            } catch (Exception ignored) {}
        }
        
        return new File(folder, FILE_NAME);
    }

    public static void saveAccounts(List<Account> accounts) {
        File file = getStorageFile();
        try {
            String json = GSON.toJson(accounts);
            String encrypted = encrypt(json);
            
            try (FileWriter writer = new FileWriter(file)) {
                writer.write(encrypted);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static List<Account> loadAccounts() {
        File file = getStorageFile();
        if (!file.exists()) return new ArrayList<>();

        try {
            // Leer todo el contenido
            String encrypted = Files.readString(file.toPath());
            String json = decrypt(encrypted);
            
            Type listType = new TypeToken<ArrayList<Account>>(){}.getType();
            List<Account> accounts = GSON.fromJson(json, listType);
            
            return accounts != null ? accounts : new ArrayList<>();
        } catch (Exception e) {
            System.err.println("Error cargando cuentas (archivo corrupto o clave incorrecta): " + e.getMessage());
            return new ArrayList<>();
        }
    }

    // --- Encriptación Simple (Ofuscación) ---
    // No es seguridad militar, pero evita que el usuario promedio edite el JSON a mano.
    // Usamos Base64 + XOR simple.
    
    private static final String KEY = "GenXReforgedSecretKey"; // Clave fija

    private static String encrypt(String data) {
        byte[] input = data.getBytes(StandardCharsets.UTF_8);
        byte[] output = xor(input);
        return Base64.getEncoder().encodeToString(output);
    }

    private static String decrypt(String data) {
        byte[] input = Base64.getDecoder().decode(data);
        byte[] output = xor(input);
        return new String(output, StandardCharsets.UTF_8);
    }

    private static byte[] xor(byte[] input) {
        byte[] keyBytes = KEY.getBytes(StandardCharsets.UTF_8);
        byte[] output = new byte[input.length];
        for (int i = 0; i < input.length; i++) {
            output[i] = (byte) (input[i] ^ keyBytes[i % keyBytes.length]);
        }
        return output;
    }
}