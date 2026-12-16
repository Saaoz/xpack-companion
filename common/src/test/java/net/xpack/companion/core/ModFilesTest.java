package net.xpack.companion.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Empreintes des jars (#76) : seulement les .jar du dossier, triées, sans nom de fichier. */
class ModFilesTest {
    @TempDir
    Path dir;

    @Test
    void empreintesDesJarsSeulement() throws Exception {
        Files.write(dir.resolve("b.jar"), "abc".getBytes(StandardCharsets.UTF_8));
        Files.write(dir.resolve("a.JAR"), "".getBytes(StandardCharsets.UTF_8));
        Files.write(dir.resolve("notes.txt"), "abc".getBytes(StandardCharsets.UTF_8));
        Files.write(dir.resolve("c.jar.disabled"), "x".getBytes(StandardCharsets.UTF_8));
        Files.createDirectories(dir.resolve("sous").resolve("d.jar"));
        List<String> out = ModFiles.sha1Of(dir);
        // SHA-1 de "abc" et de la chaîne vide, triés.
        assertEquals(List.of("a9993e364706816aba3e25717850c26c9cd0d89d", "da39a3ee5e6b4b0d3255bfef95601890afd80709"), out);
    }

    @Test
    void dossierAbsent() {
        assertTrue(ModFiles.sha1Of(dir.resolve("absent")).isEmpty());
    }
}
