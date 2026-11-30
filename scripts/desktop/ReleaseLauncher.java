package kuack.release;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Extract the desktop runtime, then launch the actual client in a separate JVM. */
public final class ReleaseLauncher {
    public static void main(String[] args) throws Exception {
        Path runtime = Files.createTempDirectory("kuack-runtime-");
        int exitCode = 0;
        try {
            try (InputStream input = ReleaseLauncher.class.getResourceAsStream("/desktop-runtime.zip")) {
                if (input == null) throw new IOException("Missing embedded desktop runtime");
                try (ZipInputStream zip = new ZipInputStream(input)) {
                    ZipEntry entry;
                    while ((entry = zip.getNextEntry()) != null) {
                        Path target = runtime.resolve(entry.getName()).normalize();
                        if (!target.startsWith(runtime)) throw new IOException("Invalid runtime entry: " + entry.getName());
                        if (entry.isDirectory()) Files.createDirectories(target);
                        else {
                            Files.createDirectories(target.getParent());
                            Files.copy(zip, target);
                        }
                        zip.closeEntry();
                    }
                }
            }
            if (args.length == 1 && args[0].equals("--verify-runtime")) {
                if (!Files.isRegularFile(runtime.resolve("deps/lwjgl.jar")) ||
                    !Files.isDirectory(runtime.resolve("resources/assets/minecraft")))
                    throw new IOException("Incomplete embedded runtime");
                System.out.println("Embedded desktop runtime verified");
                return;
            }
            Path jar = Paths.get(ReleaseLauncher.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toAbsolutePath();
            Path data = Paths.get(System.getProperty("user.home"), ".kuack-1.8");
            Files.createDirectories(data);
            String java = Paths.get(System.getProperty("java.home"), "bin",
                    System.getProperty("os.name").toLowerCase().contains("win") ? "java.exe" : "java").toString();
            List<String> command = new ArrayList<>();
            command.add(java);
            command.add("-Djava.library.path=" + runtime);
            command.add("-Dkuack.resources=" + runtime.resolve("resources"));
            command.add("-cp");
            command.add(jar + System.getProperty("path.separator") + runtime.resolve("deps/*"));
            command.add("net.lax1dude.eaglercraft.v1_8.internal.lwjgl.MainClass");
            for (String arg : args) command.add(arg);
            Process child = new ProcessBuilder(command).directory(data.toFile()).inheritIO().start();
            exitCode = child.waitFor();
        } finally {
            try (java.util.stream.Stream<Path> paths = Files.walk(runtime)) {
                paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                    try { Files.deleteIfExists(path); } catch (IOException e) { path.toFile().deleteOnExit(); }
                });
            }
        }
        if (exitCode != 0) System.exit(exitCode);
    }
}
