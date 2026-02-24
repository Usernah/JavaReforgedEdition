package net.alnv.javareforged.launcher;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class SplitLauncher {

    private static final int MAX_PLAYERS = 4;
    // Mapa para rastrear qué slots (2, 3, 4) están ocupados por qué proceso
    private static final Map<Integer, Process> activeInstances = new ConcurrentHashMap<>();

    /**
     * Lanza una nueva instancia buscando el primer slot disponible.
     */
    public static void launchInstance() {
        int freeSlot = findFreeSlot();

        if (freeSlot == -1) {
            System.out.println("[SplitLauncher] Todos los slots (hasta " + MAX_PLAYERS + ") están ocupados.");
            return;
        }

        System.out.println("[SplitLauncher] Slot " + freeSlot + " disponible. Iniciando lanzamiento...");

        try {
            // Obtener comando base
            ProcessHandle current = ProcessHandle.current();
            ProcessHandle.Info info = current.info();
            Optional<String> commandOpt = info.command();
            Optional<String[]> argsOpt = info.arguments();

            List<String> fullCommand = new ArrayList<>();

            if (commandOpt.isPresent() && argsOpt.isPresent() && argsOpt.get().length > 0) {
                // MÉTODO 1: Argumentos directos del sistema
                fullCommand.add(commandOpt.get());
                for (String arg : argsOpt.get()) {
                    fullCommand.add(arg);
                }
            } else {
                // MÉTODO 2: Fallback (reconstrucción manual)
                System.out.println("[SplitLauncher] Usando Fallback para construir comando...");
                fullCommand = buildFallbackCommand();
            }

            // Actualizar nombre de usuario basado en el slot libre
            updateUsernameArg(fullCommand, freeSlot);

            // Lanzar proceso
            startProcess(fullCommand, freeSlot);

        } catch (Exception e) {
            System.err.println("[SplitLauncher] Error fatal al lanzar instancia:");
            e.printStackTrace();
        }
    }

    private static int findFreeSlot() {
        // Buscamos del 2 al 4. El 1 es el Host.
        for (int i = 2; i <= MAX_PLAYERS; i++) {
            if (!activeInstances.containsKey(i)) {
                return i;
            }
            // Doble chequeo: si el proceso en el mapa ya murió pero no se limpió
            Process p = activeInstances.get(i);
            if (!p.isAlive()) {
                activeInstances.remove(i);
                return i;
            }
        }
        return -1; // No hay slots
    }

    private static List<String> buildFallbackCommand() {
        List<String> command = new ArrayList<>();
        String javaBin = System.getProperty("java.home") + File.separator + "bin" + File.separator + "java";
        if (System.getProperty("os.name").toLowerCase().contains("win")) {
            javaBin += "w.exe";
        }
        command.add(javaBin);
        command.addAll(java.lang.management.ManagementFactory.getRuntimeMXBean().getInputArguments());
        command.add("-cp");
        command.add(System.getProperty("java.class.path"));

        String rawCommand = System.getProperty("sun.java.command");
        if (rawCommand != null) {
            if (rawCommand.contains("net.neoforged.devlaunch.net.alnv.javareforged.temp.musicmoods.forge.musicmoods.Main") && rawCommand.contains(" @")) {
                int atIndex = rawCommand.indexOf(" @");
                String mainClass = rawCommand.substring(0, atIndex);
                String argFile = rawCommand.substring(atIndex + 1);
                command.add(mainClass);
                command.add(argFile);
            } else {
                String[] sunArgs = rawCommand.split(" ");
                for (String arg : sunArgs) {
                    command.add(arg);
                }
            }
        }
        return command;
    }

    private static void updateUsernameArg(List<String> command, int slotIndex) {
        for (int i = 0; i < command.size() - 1; i++) {
            if (command.get(i).equals("--username")) {
                String currentName = command.get(i + 1);
                
                // Lógica inteligente de nombres:
                // 1. Quitamos cualquier sufijo existente tipo "_2", "_3" usando Regex.
                //    Esto permite que si el Jugador 2 lanza al Jugador 3, el nombre base sea el del Host.
                String baseName = currentName.replaceAll("_\\d+$", "");
                
                // 2. Añadimos el sufijo del slot actual
                String newName = baseName + "_" + slotIndex;
                
                command.set(i + 1, newName);
                System.out.println("[SplitLauncher] Username ajustado: " + currentName + " -> " + newName);
                return;
            }
        }
        // Si no existe, lo creamos
        command.add("--username");
        command.add("Player_" + slotIndex);
    }

    private static void startProcess(List<String> command, int slotIndex) throws Exception {
        System.out.println("[SplitLauncher] Ejecutando instancia para Slot " + slotIndex + "...");

        ProcessBuilder pb = new ProcessBuilder(command);
        pb.directory(new File(System.getProperty("user.dir")));
        pb.inheritIO();
        
        Process process = pb.start();
        
        // Guardamos el proceso en el mapa de slots ocupados
        activeInstances.put(slotIndex, process);

        // Hook para liberar el slot cuando la ventana se cierre
        process.onExit().thenRun(() -> {
            System.out.println("[SplitLauncher] Instancia del Slot " + slotIndex + " cerrada. Liberando slot.");
            activeInstances.remove(slotIndex);
            // Opcional: Avisar al compositor para que reajuste si es necesario, 
            // aunque el compositor ya tiene su propio loop de detección.
        });

        System.out.println("[SplitLauncher] ¡Proceso lanzado exitosamente!");
        
        // Iniciamos el compositor (si no estaba ya corriendo)
        WindowCompositor.startCompositing();
    }
}