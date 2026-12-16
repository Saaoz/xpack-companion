package net.xpack.companion.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Empreintes SHA-1 des jars du dossier {@code mods/} (#76, recouvrement avec la version officielle du modpack).
 * Ce sont les empreintes que Modrinth et CurseForge publient pour chaque fichier : le serveur les compare à la
 * liste officielle du pack pour reconnaître un modpack que le lanceur n'a pas nommé. Rien de personnel : ni nom
 * de fichier, ni chemin, seulement l'empreinte du contenu d'un jar public (ou d'un jar perso, qui ne correspond
 * à rien). Calculées une fois, en arrière-plan, pour ne pas bloquer l'entrée dans le monde.
 */
public final class ModFiles {
    /** Au plus autant de jars (le serveur refuse au-delà). */
    public static final int MAX_FILES = 1000;
    /** Un jar plus gros est ignoré (ce n'est pas un mod ordinaire, et le lire coûterait trop). */
    static final long MAX_BYTES = 256L * 1024 * 1024;

    private static volatile List<String> hashes;
    private static volatile boolean started;

    private ModFiles() {}

    /** Lance le calcul une seule fois, dans un fil de fond. */
    public static synchronized void start(Path gameDir) {
        if (started || gameDir == null) return;
        started = true;
        Thread t = new Thread(() -> {
            try {
                hashes = sha1Of(gameDir.resolve("mods"));
            } catch (RuntimeException e) {
                XLog.warn("empreintes des mods illisibles", e);
            }
        }, "XPack mod files");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }

    /** Ajoute {@code modFiles} à l'empreinte si le calcul est fini (sinon, la session suivante l'aura). */
    public static void addTo(JsonObject fingerprint, Path gameDir) {
        start(gameDir);
        List<String> done = hashes;
        if (done == null || done.isEmpty()) return;
        JsonArray list = new JsonArray();
        for (String h : done) list.add(new JsonPrimitive(h)); // Gson de 1.7.10 : pas de add(String)
        fingerprint.add("modFiles", list);
    }

    /** Empreintes triées des jars de {@code dir} (sans sous-dossiers), {@link #MAX_FILES} au plus. */
    static List<String> sha1Of(Path dir) {
        List<String> out = new ArrayList<>();
        if (!Files.isDirectory(dir)) return out;
        List<Path> jars = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
            for (Path p : stream) {
                String name = p.getFileName().toString().toLowerCase(Locale.ROOT);
                if (name.endsWith(".jar") && Files.isRegularFile(p)) jars.add(p);
            }
        } catch (IOException e) {
            XLog.warn("dossier mods illisible", e);
            return out;
        }
        Collections.sort(jars);
        for (Path jar : jars) {
            if (out.size() >= MAX_FILES) break;
            try {
                if (Files.size(jar) > MAX_BYTES) continue;
                out.add(sha1(jar));
            } catch (IOException e) {
                XLog.warn("jar illisible", e);
            }
        }
        Collections.sort(out);
        return out;
    }

    static String sha1(Path file) throws IOException {
        MessageDigest md;
        try {
            md = MessageDigest.getInstance("SHA-1");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
        byte[] buf = new byte[64 * 1024];
        try (InputStream in = Files.newInputStream(file)) {
            int n;
            while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
        }
        return J8.hex(md.digest());
    }
}
