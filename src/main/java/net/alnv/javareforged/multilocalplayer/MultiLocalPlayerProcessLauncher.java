package net.alnv.javareforged.multilocalplayer;

import java.io.File;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MultiLocalPlayerProcessLauncher {
    private static final Logger LOGGER = LoggerFactory.getLogger(MultiLocalPlayerProcessLauncher.class);

    public List<LaunchedChildProcess> launchChildren(MultiLocalPlayerConfig config) {
        List<LaunchedChildProcess> children = new ArrayList<>();
        for (int slot = 1; slot <= config.childCount(); slot++) {
            children.add(this.launchChild(config, slot));
        }
        return children;
    }

    private LaunchedChildProcess launchChild(MultiLocalPlayerConfig config, int slot) {
        Path childGameDirectory = resolveChildGameDirectory(slot);
        List<String> command = new ArrayList<>();
        command.add(resolveJavaExecutable());
        command.addAll(buildLaunchArguments(config, slot, childGameDirectory));

        ProcessBuilder processBuilder = new ProcessBuilder(command);
        processBuilder.directory(new File(System.getProperty("user.dir", ".")));
        processBuilder.environment().remove("JAVA_TOOL_OPTIONS");
        processBuilder.redirectError(ProcessBuilder.Redirect.INHERIT);
        processBuilder.redirectOutput(ProcessBuilder.Redirect.INHERIT);

        try {
            Process process = processBuilder.start();
            LOGGER.info("Launched split child JVM {} with pid {}", slot, process.pid());
            return new LaunchedChildProcess(slot, process);
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to launch split child JVM " + slot, exception);
        }
    }

    private static List<String> buildLaunchArguments(MultiLocalPlayerConfig config, int slot, Path childGameDirectory) {
        List<String> launchArguments = new ArrayList<>();
        launchArguments.addAll(rewriteJvmArguments(currentJvmArguments(), config, slot));
        launchArguments.addAll(rewriteApplicationArguments(currentApplicationArguments(), childGameDirectory, slot));
        return launchArguments;
    }

    private static List<String> currentJvmArguments() {
        List<String> arguments = new ArrayList<>();
        for (String argument : ManagementFactory.getRuntimeMXBean().getInputArguments()) {
            arguments.add(argument);
        }

        String classPath = System.getProperty("java.class.path", "");
        if (classPath.isBlank()) {
            throw new IllegalStateException("java.class.path is empty; unable to relaunch Minecraft");
        }

        arguments.add("-cp");
        arguments.add(classPath);
        return arguments;
    }

    private static List<String> currentApplicationArguments() {
        String javaCommand = System.getProperty("sun.java.command", "");
        String mainClass = extractMainClass(javaCommand);

        List<String> processArguments = currentProcessArguments();
        int mainClassIndex = processArguments.indexOf(mainClass);
        if (mainClassIndex >= 0) {
            return new ArrayList<>(processArguments.subList(mainClassIndex, processArguments.size()));
        }

        List<String> fallback = new ArrayList<>();
        fallback.add(mainClass);
        String remainder = javaCommand.substring(mainClass.length()).trim();
        if (!remainder.isBlank()) {
            if (remainder.startsWith("@")) {
                fallback.add(remainder);
            } else {
                fallback.addAll(tokenizeJavaCommand(remainder));
            }
        }
        return fallback;
    }

    private static List<String> currentProcessArguments() {
        return ProcessHandle.current()
                .info()
                .arguments()
                .map(Arrays::asList)
                .map(ArrayList::new)
                .orElseGet(ArrayList::new);
    }

    private static String extractMainClass(String command) {
        if (command == null || command.isBlank()) {
            throw new IllegalStateException("sun.java.command is empty; unable to relaunch Minecraft");
        }

        int index = 0;
        while (index < command.length() && !Character.isWhitespace(command.charAt(index))) {
            index++;
        }
        return command.substring(0, index);
    }

    private static List<String> rewriteJvmArguments(List<String> hostJvmArguments, MultiLocalPlayerConfig config, int slot) {
        List<String> rewritten = new ArrayList<>();
        for (String argument : hostJvmArguments) {
            if (shouldSkipJvmArgument(argument)) {
                continue;
            }
            rewritten.add(argument);
        }
        rewritten.add("-Xmx" + config.childHeapMb() + "M");
        rewritten.addAll(childProperties(slot));
        return rewritten;
    }

    private static List<String> rewriteApplicationArguments(List<String> hostApplicationArguments, Path childGameDirectory, int slot) {
        if (hostApplicationArguments.isEmpty()) {
            throw new IllegalStateException("Current Minecraft process has no application arguments to relaunch");
        }

        try {
            Files.createDirectories(childGameDirectory);
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to create child game directory " + childGameDirectory, exception);
        }

        List<String> rewritten = new ArrayList<>();
        rewritten.add(hostApplicationArguments.getFirst());

        boolean replacedGameDirectory = false;
        for (int index = 1; index < hostApplicationArguments.size(); index++) {
            String argument = hostApplicationArguments.get(index);
            if (argument.startsWith("@")) {
                rewritten.add("@" + rewriteProgramArgumentFile(argument.substring(1), childGameDirectory, slot));
                replacedGameDirectory = true;
                continue;
            }
            if ("--gameDir".equals(argument)) {
                rewritten.add(argument);
                rewritten.add(childGameDirectory.toAbsolutePath().normalize().toString());
                replacedGameDirectory = true;
                index++;
                continue;
            }
            rewritten.add(argument);
        }

        if (!replacedGameDirectory) {
            rewritten.add("--gameDir");
            rewritten.add(childGameDirectory.toAbsolutePath().normalize().toString());
        }
        return rewritten;
    }

    private static String rewriteProgramArgumentFile(String originalFile, Path childGameDirectory, int slot) {
        Path source = Path.of(originalFile);
        if (!Files.isRegularFile(source)) {
            return originalFile;
        }

        try {
            List<String> lines = Files.readAllLines(source, StandardCharsets.UTF_8);
            List<String> rewritten = new ArrayList<>();
            boolean replacedGameDirectory = false;

            for (int index = 0; index < lines.size(); index++) {
                String line = lines.get(index);
                String trimmed = line.trim();
                if ("--gameDir".equals(trimmed) && index + 1 < lines.size()) {
                    rewritten.add(line);
                    rewritten.add(quoteArgFileValue(childGameDirectory.toAbsolutePath().normalize().toString()));
                    replacedGameDirectory = true;
                    index++;
                    continue;
                }
                rewritten.add(line);
            }

            if (!replacedGameDirectory) {
                rewritten.add("--gameDir");
                rewritten.add(quoteArgFileValue(childGameDirectory.toAbsolutePath().normalize().toString()));
            }

            Path target = source.resolveSibling(source.getFileName().toString().replace(".txt", "") + "-multilocalplayer-" + slot + ".txt");
            Files.write(target, rewritten, StandardCharsets.UTF_8);
            return target.toAbsolutePath().normalize().toString();
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to rewrite program arguments file " + source, exception);
        }
    }

    private static List<String> childProperties(int slot) {
        List<String> properties = new ArrayList<>();
        properties.add("-D" + MultiLocalPlayerConfig.PROP_CHILD + "=true");
        properties.add("-D" + MultiLocalPlayerConfig.PROP_INSTANCES + "=1");
        properties.add("-D" + MultiLocalPlayerConfig.PROP_SLOT + "=" + slot);
        return properties;
    }

    private static String quoteArgFileValue(String value) {
        return "\"" + value.replace('\\', '/').replace("\"", "\\\"") + "\"";
    }

    private static boolean shouldSkipJvmArgument(String argument) {
        return argument.startsWith("-Xmx")
                || argument.startsWith("-Xms")
                || argument.startsWith("-D" + MultiLocalPlayerConfig.PROP_PREFIX)
                || argument.startsWith("-agentlib:jdwp");
    }

    private static Path resolveChildGameDirectory(int slot) {
        Path currentGameDirectory = Path.of(System.getProperty("user.dir", ".")).toAbsolutePath().normalize();
        return currentGameDirectory.resolve("multilocalplayer").resolve("slot" + slot);
    }

    private static String resolveJavaExecutable() {
        String currentCommand = ProcessHandle.current().info().command().orElse(null);
        if (currentCommand != null && !currentCommand.isBlank()) {
            return currentCommand;
        }
        String executableName = isWindows() ? "javaw.exe" : "java";
        Path preferred = Path.of(System.getProperty("java.home"), "bin", executableName);
        if (Files.isRegularFile(preferred)) {
            return preferred.toString();
        }
        return Path.of(System.getProperty("java.home"), "bin", isWindows() ? "java.exe" : "java").toString();
    }

    private static List<String> tokenizeJavaCommand(String command) {
        List<String> tokens = new ArrayList<>();
        if (command == null || command.isBlank()) {
            throw new IllegalStateException("sun.java.command is empty; unable to relaunch Minecraft");
        }

        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int index = 0; index < command.length(); index++) {
            char currentChar = command.charAt(index);
            if (currentChar == '"') {
                inQuotes = !inQuotes;
                continue;
            }
            if (Character.isWhitespace(currentChar) && !inQuotes) {
                if (!current.isEmpty()) {
                    tokens.add(current.toString());
                    current.setLength(0);
                }
                continue;
            }
            current.append(currentChar);
        }
        if (!current.isEmpty()) {
            tokens.add(current.toString());
        }
        return tokens;
    }

    private static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }

    public record LaunchedChildProcess(int slot, Process process) {
    }
}
