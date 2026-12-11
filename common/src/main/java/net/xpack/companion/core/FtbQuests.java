package net.xpack.companion.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Quêtes FTB Quests (ATM10…, 04/11/2026) : chaque quête du livre compte dans la jauge
 * « Avancement » du site, comme les quêtes BetterQuesting. Solo seulement : on lit
 * <ul>
 *   <li>le livre de l'instance ({@code config/ftbquests/quests/} : chapitres, textes dans
 *       {@code lang/<langue>/}) — le site lit le même livre à l'import, il fait foi pour les
 *       modpacks des plateformes ;</li>
 *   <li>la progression de l'équipe du joueur ({@code <monde>/ftbquests/<équipe>.snbt}, clé
 *       {@code completed} : identifiant hexadécimal → date de fin en ms), réécrite par FTB Quests à
 *       chaque sauvegarde du monde.</li>
 * </ul>
 * Même lecture que celle du serveur XPack (non inclus dans ce dépôt).
 */
public final class FtbQuests {
    /** Préfixe des identifiants XPack : « ftbquests:quest/27F62C4B42B16015 ». */
    public static final String PREFIX = "ftbquests:quest/";
    static final int MAX_DESCRIPTION = 600;

    private FtbQuests() {}

    /** Quête telle que le livre la décrit. */
    public static final class Quest {
        public final String id;
        public final String parent;
        /** Titre déjà traduit (fichier de langue du livre), ou null : le nom de l'objet de la quête. */
        public final String title;
        public final String description;
        public final String icon;
        /** Objet qui nomme une quête sans titre : celui de sa première tâche, sinon l'icône. */
        public final String named;
        /** Type de la première tâche (« checkmark »…), ou null. */
        public final String taskType;
        public final boolean hidden;
        public final String chapter;
        /** Position dans le livre, en demi-cases ; null si absente. */
        public final Integer column;
        public final Integer row;

        Quest(String id, String parent, String title, String description, String icon, String named, String taskType, boolean hidden, String chapter, Integer column, Integer row) {
            this.taskType = taskType;
            this.id = id;
            this.parent = parent;
            this.title = title;
            this.description = description;
            this.icon = icon;
            this.named = named;
            this.hidden = hidden;
            this.chapter = chapter;
            this.column = column;
            this.row = row;
        }
    }

    public static Path booksDir(Path gameDir) {
        return gameDir.resolve("config").resolve("ftbquests").resolve("quests");
    }

    // ------------------------------------------------------------------ livre

    /** Le livre de l'instance dans la langue {@code lang} (repli : anglais), ou une liste vide. */
    public static List<Quest> readBook(Path gameDir, String lang) {
        Path root = booksDir(gameDir);
        Path chaptersDir = root.resolve("chapters");
        if (!Files.isDirectory(chaptersDir)) return Collections.emptyList();
        List<String> groups = new ArrayList<>();
        JsonObject groupFile = readObject(root.resolve("chapter_groups.snbt"));
        for (JsonObject g : objects(groupFile == null ? null : groupFile.get("chapter_groups"))) groups.add(str(g, "id"));
        String code = lang == null ? "en_us" : lang.toLowerCase(Locale.ROOT);
        // Textes : un dossier par langue, ou un seul fichier fusionné par FTB Quests (lang/<langue>.snbt,
        // ATM10 8.4), qui l'emporte : c'est le plus récent. Anglais d'abord, puis la langue du joueur.
        JsonObject singleEn = readObject(root.resolve("lang").resolve("en_us.snbt"));
        JsonObject singleCode = readObject(root.resolve("lang").resolve(code + ".snbt"));
        JsonObject chapterLang = merged(merged(merged(readObject(root.resolve("lang").resolve("en_us").resolve("chapter.snbt")), singleEn),
                readObject(root.resolve("lang").resolve(code).resolve("chapter.snbt"))), singleCode);

        List<JsonObject> chapters = new ArrayList<>();
        Map<JsonObject, String> files = new LinkedHashMap<>();
        try (DirectoryStream<Path> dir = Files.newDirectoryStream(chaptersDir, "*.{snbt,json5}")) {
            for (Path p : dir) {
                JsonObject c = readObject(p);
                if (c == null || str(c, "id") == null) continue;
                String file = p.getFileName().toString();
                files.put(c, file.substring(0, file.lastIndexOf('.')));
                chapters.add(c);
            }
        } catch (IOException | RuntimeException e) {
            XLog.warn("dossier de chapitres FTB Quests illisible", e);
            return Collections.emptyList();
        }
        // Ordre du livre : sans groupe, puis groupe par groupe, puis order_index, puis le nom du fichier.
        chapters.sort((a, b) -> {
            int ga = groupRank(str(a, "group"), groups);
            int gb = groupRank(str(b, "group"), groups);
            if (ga != gb) return Integer.compare(ga, gb);
            int oa = (int) num(a, "order_index", 0);
            int ob = (int) num(b, "order_index", 0);
            if (oa != ob) return Integer.compare(oa, ob);
            return files.get(a).compareTo(files.get(b));
        });

        List<Quest> out = new ArrayList<>();
        for (JsonObject ch : chapters) {
            String chapterId = str(ch, "id");
            String file = files.get(ch);
            JsonObject questLang = merged(merged(merged(readObject(root.resolve("lang").resolve("en_us").resolve("chapters").resolve(file + ".snbt")), singleEn),
                    readObject(root.resolve("lang").resolve(code).resolve("chapters").resolve(file + ".snbt"))), singleCode);
            String chapterTitle = clean(firstNonNull(text(chapterLang.get("chapter." + chapterId + ".title")), text(ch.get("title"))));
            if (chapterTitle.isEmpty()) chapterTitle = pretty(file);
            List<JsonObject> quests = objects(ch.get("quests"));
            Set<String> inChapter = new HashSet<>();
            for (JsonObject q : quests) if (str(q, "id") != null) inChapter.add(str(q, "id"));
            for (JsonObject q : quests) {
                String id = str(q, "id");
                if (id == null) continue;
                String title = clean(firstNonNull(text(questLang.get("quest." + id + ".title")), text(q.get("title"))));
                String subtitle = clean(firstNonNull(text(questLang.get("quest." + id + ".quest_subtitle")), text(q.get("subtitle"))));
                String desc = clean(firstNonNull(text(questLang.get("quest." + id + ".quest_desc")), text(q.get("description"))));
                String d = subtitle.isEmpty() ? desc : subtitle;
                if (d.length() > MAX_DESCRIPTION) d = d.substring(0, MAX_DESCRIPTION - 1).trim() + "…";
                String parent = null;
                for (JsonElement dep : array(q.get("dependencies"))) {
                    String depId = dep.isJsonPrimitive() ? dep.getAsString() : null;
                    if (depId != null && inChapter.contains(depId) && !depId.equals(id)) {
                        parent = PREFIX + depId;
                        break;
                    }
                }
                JsonElement x = q.get("x");
                JsonElement y = q.get("y");
                boolean placed = x != null && y != null && x.isJsonPrimitive() && y.isJsonPrimitive();
                String icon = iconOf(q);
                String task = taskItem(q);
                out.add(new Quest(PREFIX + id, parent, title.isEmpty() ? null : title, d, icon, task != null ? task : icon, firstTaskType(q), bool(q, "invisible"), chapterTitle,
                        placed ? (int) Math.round(x.getAsDouble() * 2) : null, placed ? (int) Math.round(y.getAsDouble() * 2) : null));
            }
        }
        return out;
    }

    /**
     * Le livre sous la forme des progrès du jeu. Une quête sans titre prend le nom de l'objet de sa
     * première tâche, comme dans FTB Quests ({@code translate} : texte du jeu pour une clé, la clé
     * telle quelle s'il ne la connaît pas).
     */
    public static List<XPackCore.AdvancementInfo> catalog(List<Quest> quests, Function<String, String> translate) {
        List<XPackCore.AdvancementInfo> out = new ArrayList<>();
        for (Quest q : quests) {
            // Textes en clés « {clé} » (Star Technology, FTB Quest Localizer) : traduits par le jeu ; une clé inconnue
            // laisse place au titre de secours plutôt que d'afficher la clé.
            String own = q.title == null ? null : resolveKeys(q.title, translate);
            if (own != null && own.isEmpty()) own = null;
            String description = q.description.isEmpty() ? "" : resolveKeys(q.description, translate);
            if (description == null) description = "";
            if (description.length() > MAX_DESCRIPTION) description = description.substring(0, MAX_DESCRIPTION - 1).trim() + "…";
            String chapter = q.chapter == null ? null : resolveKeys(q.chapter, translate);
            if (chapter == null || chapter.isEmpty()) chapter = q.chapter;
            // Ni titre ni objet (tâche « checkmark »…) : le début de la description, plus parlant que le type de tâche.
            String title = own != null ? own : q.named != null ? itemName(q.named, translate) : !description.isEmpty() ? shortLead(description) : q.taskType != null ? pretty(q.taskType) : q.id;
            out.add(new XPackCore.AdvancementInfo(q.id, q.parent, title, description, "task", q.icon == null ? "minecraft:air" : q.icon, q.hidden, chapter,
                    q.column, q.row));
        }
        return out;
    }

    private static final java.util.regex.Pattern KEY = java.util.regex.Pattern.compile("\\{([A-Za-z0-9_.-]+)\\}");

    /**
     * Remplace les clés « {clé} » par le texte du jeu, comme FTB Quests ; null si une clé est inconnue
     * ({@code translate} la renvoie telle quelle).
     */
    static String resolveKeys(String s, Function<String, String> translate) {
        java.util.regex.Matcher m = KEY.matcher(s);
        StringBuffer out = new StringBuffer();
        while (m.find()) {
            String t = translate.apply(m.group(1));
            if (t == null || t.equals(m.group(1))) return null;
            m.appendReplacement(out, java.util.regex.Matcher.quoteReplacement(t));
        }
        m.appendTail(out);
        return clean(out.toString());
    }

    static String itemName(String item, Function<String, String> translate) {
        int colon = item.indexOf(':');
        String key = (colon < 0 ? "minecraft." + item : item.substring(0, colon) + "." + item.substring(colon + 1)).replace('/', '.');
        for (String prefix : new String[] {"item.", "block."}) {
            String t = translate.apply(prefix + key);
            if (t != null && !t.equals(prefix + key)) return t;
        }
        return pretty(item);
    }

    // ------------------------------------------------------------------ progression

    /**
     * Fichier de progression de l'équipe du joueur : {@code <monde>/ftbquests/<uuid>.snbt} (équipe
     * personnelle FTB Teams = UUID du joueur), sinon le fichier de l'équipe (partie FTB Teams) qui
     * cite le joueur, sinon le seul fichier du dossier (monde solo).
     */
    public static Path progressFile(Path worldDir, String playerUuid) {
        Path dir = worldDir.resolve("ftbquests");
        Path own = dir.resolve(playerUuid + ".snbt");
        if (Files.isRegularFile(own)) return own;
        Path own5 = dir.resolve(playerUuid + ".json5");
        if (Files.isRegularFile(own5)) return own5;
        Path parties = worldDir.resolve("ftbteams").resolve("party");
        if (Files.isDirectory(parties)) {
            try (DirectoryStream<Path> files = Files.newDirectoryStream(parties, "*.{snbt,json5}")) {
                for (Path p : files) {
                    String content = new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
                    if (content.toLowerCase(Locale.ROOT).contains(playerUuid.toLowerCase(Locale.ROOT))) {
                        Path team = dir.resolve(p.getFileName().toString());
                        if (Files.isRegularFile(team)) return team;
                    }
                }
            } catch (IOException | RuntimeException e) {
                // dossier illisible : on essaie le repli suivant
            }
        }
        List<Path> all = new ArrayList<>();
        if (Files.isDirectory(dir)) {
            try (DirectoryStream<Path> files = Files.newDirectoryStream(dir, "*.{snbt,json5}")) {
                for (Path p : files) all.add(p);
            } catch (IOException | RuntimeException e) {
                XLog.warn("dossier d'équipes FTB Quests illisible", e);
                return own;
            }
        }
        return all.size() == 1 ? all.get(0) : own;
    }

    /**
     * Quêtes terminées (identifiant XPack → date de fin en ms) parmi {@code known} (null : toutes
     * les entrées, chapitres compris) ; {@code null} si le fichier est illisible (en cours
     * d'écriture), une table vide s'il n'existe pas encore.
     */
    public static Map<String, Long> readCompleted(Path file, Set<String> known) {
        if (!Files.isRegularFile(file)) return Collections.emptyMap();
        JsonObject data = readObject(file);
        if (data == null) return null;
        Map<String, Long> out = new LinkedHashMap<>();
        JsonElement completed = data.get("completed");
        if (completed == null || !completed.isJsonObject()) return out;
        for (Map.Entry<String, JsonElement> e : completed.getAsJsonObject().entrySet()) {
            String id = PREFIX + e.getKey().toUpperCase(Locale.ROOT);
            // FTB Quests 26.x (#56) : identifiants de quête en décimal (long signé) dans la progression .json5.
            String dec = decimalVersHex(e.getKey());
            if (dec != null && (known == null ? e.getKey().length() != 16 && file.getFileName().toString().endsWith(".json5") : (!known.contains(id) && known.contains(PREFIX + dec)))) id = PREFIX + dec;
            if (known != null && !known.contains(id)) continue;
            long at = 0;
            try {
                at = e.getValue().isJsonPrimitive() ? e.getValue().getAsLong() : 0;
            } catch (RuntimeException ex) {
                at = 0;
            }
            out.put(id, at);
        }
        return out;
    }

    /** « 1885667171979165730 » → « 1A2B3C4D5E6F0012 » (16 chiffres hexadécimaux), ou null si ce n'est pas un entier décimal. */
    static String decimalVersHex(String key) {
        if (key == null || !key.matches("-?\\d{1,19}")) return null;
        try {
            return String.format(Locale.ROOT, "%016X", Long.parseLong(key));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    // ------------------------------------------------------------------ source pour QuestWatcher

    /** Suivi FTB Quests d'un monde solo, pour {@link QuestWatcher}. */
    public static QuestWatcher.Source source(Path gameDir, Path worldDir, String playerUuid, java.util.function.Supplier<String> lang) {
        return new QuestWatcher.Source() {
            private volatile Set<String> known;

            @Override
            public Path progressFile() {
                return FtbQuests.progressFile(worldDir, playerUuid);
            }

            @Override
            public List<XPackCore.AdvancementInfo> readCatalog(Function<String, String> translate) {
                List<Quest> book = readBook(gameDir, lang.get());
                Set<String> ids = new HashSet<>();
                for (Quest q : book) ids.add(q.id);
                known = ids;
                return catalog(book, translate);
            }

            @Override
            public Map<String, Long> readCompleted() {
                return FtbQuests.readCompleted(progressFile(), known);
            }
        };
    }

    // ------------------------------------------------------------------ outils

    /** Texte d'affichage : sans codes de couleur (« &7 », « §a »), sur une ligne. */
    static String clean(String s) {
        if (s == null) return "";
        return s.replaceAll("(?i)[&§][0-9a-fk-or]", "").replace("\\n", " ").replace("{@pagebreak}", " ").replaceAll("\\{image:[^}]*\\}", " ").replaceAll("\\s+", " ").trim();
    }

    /** Début d'une description, pour titre : la première phrase, 60 caractères au plus. */
    static String shortLead(String desc) {
        String first = desc.split("(?<=[.!?])\\s", 2)[0].trim();
        return first.length() > 60 ? first.substring(0, 59).trim() + "…" : first;
    }

    private static String firstTaskType(JsonObject q) {
        List<JsonObject> tasks = objects(q.get("tasks"));
        return tasks.isEmpty() ? null : str(tasks.get(0), "type");
    }

    static String pretty(String id) {
        String path = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
        StringBuilder sb = new StringBuilder();
        for (String w : path.split("[_/]")) {
            if (w.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        }
        return sb.toString();
    }

    /** Image personnalisée de FTB Quests (texture dans ses données) : pas un objet à afficher ni à nommer. */
    static final String CUSTOM_ICON = "ftbquests:custom_icon";

    /** Icône d'une quête : la sienne (sauf image personnalisée), sinon l'objet de sa première tâche. */
    private static String iconOf(JsonObject q) {
        JsonElement icon = q.get("icon");
        String id = icon != null && icon.isJsonPrimitive() ? icon.getAsString() : icon != null && icon.isJsonObject() ? str(icon.getAsJsonObject(), "id") : null;
        if (id != null && !id.equals(CUSTOM_ICON)) return id;
        return taskItem(q);
    }

    /** Objet de la première tâche (FTB Quests nomme ainsi une quête sans titre). */
    private static String taskItem(JsonObject q) {
        for (JsonObject t : objects(q.get("tasks"))) {
            JsonElement item = t.get("item");
            String id = item != null && item.isJsonPrimitive() ? item.getAsString() : item != null && item.isJsonObject() ? str(item.getAsJsonObject(), "id") : null;
            if (id != null && !id.equals(CUSTOM_ICON)) return id;
        }
        return null;
    }

    private static int groupRank(String group, List<String> groups) {
        if (group == null || group.isEmpty()) return 0;
        int i = groups.indexOf(group);
        return i < 0 ? groups.size() + 1 : i + 1;
    }

    private static JsonObject readObject(Path file) {
        boolean json5 = file.getFileName().toString().endsWith(".json5");
        if (!Files.isRegularFile(file)) {
            // FTB Quests 26.x : même modèle de données, rangé en .json5 au lieu de .snbt (#56)
            String name = file.getFileName().toString();
            if (!name.endsWith(".snbt")) return null;
            file = file.resolveSibling(name.substring(0, name.length() - ".snbt".length()) + ".json5");
            if (!Files.isRegularFile(file)) return null;
            json5 = true;
        }
        try {
            String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            JsonElement e = json5 ? parseJson5(text) : Snbt.parse(text);
            return e.isJsonObject() ? e.getAsJsonObject() : null;
        } catch (IOException | RuntimeException e) {
            XLog.warn("fichier FTB Quests illisible", e);
            return null; // fichier en cours d'écriture ou abîmé : ignoré
        }
    }

    /** Retire les commentaires et les virgules finales (hors chaînes), que Gson n'accepte pas. */
    static String stripJson5(String s) {
        StringBuilder out = new StringBuilder(s.length());
        int n = s.length();
        for (int i = 0; i < n; i++) {
            char c = s.charAt(i);
            if (c == '"' || c == '\'') {
                int j = i + 1;
                while (j < n && s.charAt(j) != c) j += s.charAt(j) == '\\' ? 2 : 1;
                out.append(s, i, Math.min(n, j + 1));
                i = j;
            } else if (c == '/' && i + 1 < n && s.charAt(i + 1) == '/') {
                while (i < n && s.charAt(i) != '\n') i++;
                out.append('\n');
            } else if (c == '/' && i + 1 < n && s.charAt(i + 1) == '*') {
                int end = s.indexOf("*/", i + 2);
                i = end < 0 ? n : end + 1;
                out.append(' ');
            } else if (c == '}' || c == ']') {
                int k = out.length() - 1;
                while (k >= 0 && Character.isWhitespace(out.charAt(k))) k--;
                if (k >= 0 && out.charAt(k) == ',') out.deleteCharAt(k);
                out.append(c);
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    /** json5 (commentaires, clés sans guillemets, virgules finales) : nettoyé puis lu par Gson en mode souple. */
    static JsonElement parseJson5(String text) {
        com.google.gson.stream.JsonReader reader = new com.google.gson.stream.JsonReader(new java.io.StringReader(stripJson5(text)));
        reader.setLenient(true);
        return com.google.gson.JsonParser.parseReader(reader);
    }

    /** `b` par-dessus `a` (langue du joueur par-dessus l'anglais). */
    private static JsonObject merged(JsonObject a, JsonObject b) {
        JsonObject out = new JsonObject();
        if (a != null) for (Map.Entry<String, JsonElement> e : a.entrySet()) out.add(e.getKey(), e.getValue());
        if (b != null) for (Map.Entry<String, JsonElement> e : b.entrySet()) out.add(e.getKey(), e.getValue());
        return out;
    }

    private static List<JsonObject> objects(JsonElement e) {
        List<JsonObject> out = new ArrayList<>();
        for (JsonElement item : array(e)) if (item.isJsonObject()) out.add(item.getAsJsonObject());
        return out;
    }

    private static JsonArray array(JsonElement e) {
        return e != null && e.isJsonArray() ? e.getAsJsonArray() : new JsonArray();
    }

    /** Texte d'une valeur : une chaîne, ou une liste de lignes (descriptions). */
    private static String text(JsonElement e) {
        if (e == null) return null;
        if (e.isJsonPrimitive()) return e.getAsString();
        if (e.isJsonArray()) {
            StringBuilder sb = new StringBuilder();
            for (JsonElement l : e.getAsJsonArray()) if (l.isJsonPrimitive()) sb.append(sb.length() > 0 ? " " : "").append(l.getAsString());
            return sb.toString();
        }
        return null;
    }

    private static String firstNonNull(String a, String b) {
        return a != null && !clean(a).isEmpty() ? a : b;
    }

    private static String str(JsonObject o, String key) {
        JsonElement e = o == null ? null : o.get(key);
        return e != null && e.isJsonPrimitive() ? e.getAsString() : null;
    }

    private static long num(JsonObject o, String key, long fallback) {
        JsonElement e = o.get(key);
        try {
            return e != null && e.isJsonPrimitive() ? e.getAsLong() : fallback;
        } catch (RuntimeException ex) {
            return fallback;
        }
    }

    private static boolean bool(JsonObject o, String key) {
        JsonElement e = o.get(key);
        if (e == null || !e.isJsonPrimitive()) return false;
        return e.getAsJsonPrimitive().isBoolean() ? e.getAsBoolean() : "1".equals(e.getAsString());
    }
}
