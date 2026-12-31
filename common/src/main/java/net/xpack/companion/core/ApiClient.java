package net.xpack.companion.core;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

/** Client HTTP de l'API XPack (service du site, non inclus dans ce dépôt). Asynchrone : n'est jamais appelé depuis le thread de rendu en mode bloquant. */
public final class ApiClient implements Backend {
    /** Réponse brute ; {@code status = 0} signale une erreur réseau. */
    public static final class Response {
        private final int status;
        private final JsonObject body;

        public Response(int status, JsonObject body) {
            this.status = status;
            this.body = body;
        }

        public int status() {
            return status;
        }

        public JsonObject body() {
            return body;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Response)) return false;
            Response other = (Response) o;
            return java.util.Objects.equals(status, other.status) && java.util.Objects.equals(body, other.body);
        }

        @Override
        public int hashCode() {
            return java.util.Objects.hash(status, body);
        }

        @Override
        public String toString() {
            return "Response[" + "status=" + status + ", body=" + body + "]";
        }

        /** Certificat du serveur refusé par Java (voir {@link Tls#isCertificateRefused}) : pas une coupure de réseau. */
        public boolean certificateRefused() {
            return status == 0 && body != null && body.has(CERTIFICATE_REFUSED);
        }

        public boolean ok() {
            return status >= 200 && status < 300;
        }

    }

    /** Couche transport, remplaçable dans les tests. */
    public interface Transport {
        CompletableFuture<Response> send(String method, String path, JsonObject body, String token);
    }

    private static final String CERTIFICATE_REFUSED = "certificateRefused";

    static Response certificateRefusedResponse() {
        JsonObject body = new JsonObject();
        body.addProperty(CERTIFICATE_REFUSED, true);
        return new Response(0, body);
    }

    private static final Gson GSON = new Gson();
    private final Transport transport;

    public ApiClient(Transport transport) {
        this.transport = transport;
    }

    /** Les requêtes partent sur ces fils (démon : ils ne retiennent jamais la fermeture du jeu). */
    private static final java.util.concurrent.ExecutorService IO = java.util.concurrent.Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "XPack http");
        t.setDaemon(true);
        return t;
    });

    /** HttpURLConnection plutôt que java.net.http (Java 11) : le mod doit tourner en Java 8 (Minecraft 1.12.2). */
    public static Transport http(String baseUrl, String userAgent) {
        return http(() -> baseUrl, userAgent);
    }

    /** Adresse relue à chaque requête : le serveur (en ligne ou local) peut changer sans relancer le jeu. */
    public static Transport http(java.util.function.Supplier<String> baseUrl, String userAgent) {
        return (method, path, body, token) -> CompletableFuture.supplyAsync(() -> {
            java.net.HttpURLConnection con = null;
            try {
                String base = baseUrl.get();
                if (base.endsWith("/")) base = base.substring(0, base.length() - 1);
                // Défense en profondeur : jamais d'envoi vers une adresse qui n'est pas un serveur XPack connu.
                if (!Config.isAllowedApi(base)) return new Response(0, new JsonObject());
                con = (java.net.HttpURLConnection) new java.net.URL(base + path).openConnection();
                if (con instanceof javax.net.ssl.HttpsURLConnection && Tls.socketFactory() != null) {
                    ((javax.net.ssl.HttpsURLConnection) con).setSSLSocketFactory(Tls.socketFactory());
                }
                // Serveur local : il répond tout de suite ou pas du tout.
                con.setConnectTimeout(Config.LOCAL_API.equals(base) ? 1_500 : 8_000);
                con.setReadTimeout(15_000);
                con.setRequestMethod(method);
                con.setRequestProperty("Accept", "application/json");
                con.setRequestProperty("User-Agent", userAgent);
                if (token != null) con.setRequestProperty("Authorization", "Bearer " + token);
                if (body != null) {
                    con.setRequestProperty("Content-Type", "application/json");
                    con.setDoOutput(true);
                    try (java.io.OutputStream out = con.getOutputStream()) {
                        out.write(GSON.toJson(body).getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    }
                }
                int status = con.getResponseCode();
                java.io.InputStream in = status >= 400 ? con.getErrorStream() : con.getInputStream();
                return new Response(status, parse(in == null ? null : readAll(in)));
            } catch (java.io.IOException | RuntimeException e) {
                XLog.warn("appel à l'API XPack impossible", e);
                return Tls.isCertificateRefused(e) ? certificateRefusedResponse() : new Response(0, new JsonObject());
            } finally {
                if (con != null) con.disconnect();
            }
        }, IO);
    }

    /** Taille maximale d'une réponse lue (1 Mo) : un serveur ou un proxy défaillant ne doit pas remplir la mémoire. */
    static final int MAX_RESPONSE_BYTES = 1_048_576;

    private static String readAll(java.io.InputStream in) throws java.io.IOException {
        try (java.io.InputStream is = in; java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            for (int n; (n = is.read(buf)) > 0; ) {
                if (out.size() + n > MAX_RESPONSE_BYTES) throw new java.io.IOException("réponse trop grande");
                out.write(buf, 0, n);
            }
            return new String(out.toByteArray(), java.nio.charset.StandardCharsets.UTF_8);
        }
    }
    static JsonObject parse(String s) {
        try {
            JsonElement el = J8.parseJson(s == null || J8.isBlank(s) ? "{}" : s);
            if (el.isJsonArray()) {
                // Un tableau à la racine (ex. /v1/speedrun/categories) : rangé sous « items ».
                JsonObject wrapped = new JsonObject();
                wrapped.add(SpeedrunCategories.ITEMS, el);
                return wrapped;
            }
            return el.isJsonObject() ? el.getAsJsonObject() : new JsonObject();
        } catch (RuntimeException e) {
            XLog.warn("réponse de l'API XPack illisible", e);
            return new JsonObject();
        }
    }

    /** {@code GET /v1/health} : {@code { ok: true, service: "xpack" }} pour une API XPack. */
    @Override
    public CompletableFuture<Response> health() {
        return transport.send("GET", "/v1/health", null, null);
    }

    @Override
    public CompletableFuture<Response> linkStart(String minecraftUuid, String minecraftName) {
        JsonObject b = new JsonObject();
        b.addProperty("minecraftUuid", minecraftUuid);
        b.addProperty("minecraftName", minecraftName);
        return transport.send("POST", "/v1/link/start", b, null);
    }

    @Override
    public CompletableFuture<Response> linkPoll(String deviceCode) {
        JsonObject b = new JsonObject();
        b.addProperty("deviceCode", deviceCode);
        return transport.send("POST", "/v1/link/poll", b, null);
    }

    @Override
    public CompletableFuture<Response> openSession(JsonObject body, String token) {
        return transport.send("POST", "/v1/sessions", body, token);
    }

    @Override
    public CompletableFuture<Response> postEvents(String sessionId, JsonObject body, String token) {
        return transport.send("POST", "/v1/sessions/" + sessionId + "/events", body, token);
    }

    /** Catalogue des progrès du modpack (#80) : ils deviennent les succès XPack. */
    @Override
    public CompletableFuture<Response> postCatalog(String sessionId, JsonObject body, String token) {
        return transport.send("POST", "/v1/sessions/" + sessionId + "/catalog", body, token);
    }

    /** Objets du modpack dont l'import n'a pas pu lire la texture : le jeu peut en dessiner l'icône (#189). */
    @Override
    public CompletableFuture<Response> iconGaps(String sessionId, String token) {
        return transport.send("GET", "/v1/sessions/" + sessionId + "/icon-gaps", null, token);
    }

    /** Icône d'un objet dessinée en jeu (PNG en base64) ; le serveur ne l'accepte que pour un objet demandé. */
    @Override
    public CompletableFuture<Response> postIcon(String sessionId, String item, String pngBase64, String token) {
        JsonObject b = new JsonObject();
        b.addProperty("item", item);
        b.addProperty("png", pngBase64);
        return transport.send("POST", "/v1/sessions/" + sessionId + "/icons", b, token);
    }

    /** Demande au support (contestation d'une détection), envoyée par e-mail à l'équipe. */
    @Override
    public CompletableFuture<Response> supportReport(JsonObject body, String token) {
        return transport.send("POST", "/v1/support/reports", body, token);
    }

    /**
     * Présence en multijoueur (#126) : empreintes des autres joueurs de la liste. Sans jeton (compte
     * pas encore lié), {@code body} porte l'empreinte du joueur. La réponse sert à {@code /xpack check}.
     */
    @Override
    public CompletableFuture<Response> presence(JsonObject body, String token) {
        return transport.send("POST", "/v1/presence", body, token);
    }

    /** Équipe XPack (#145) : inviter un joueur détecté sur le serveur ({@code sessionId}, {@code uuidHash}). */
    @Override
    public CompletableFuture<Response> teamInvite(JsonObject body, String token) {
        return transport.send("POST", "/v1/teams/invite", body, token);
    }

    /** Accepter ou refuser une invitation reçue. */
    @Override
    public CompletableFuture<Response> teamAnswer(String inviteId, boolean accept, JsonObject body, String token) {
        return transport.send("POST", "/v1/teams/invites/" + inviteId + "/" + (accept ? "accept" : "decline"), body, token);
    }

    @Override
    public CompletableFuture<Response> teamLeave(String teamId, JsonObject body, String token) {
        return transport.send("POST", "/v1/teams/" + teamId + "/leave", body, token);
    }

    /** {@code GET /v1/speedrun/categories} (#222) : catégories de speedrun des modpacks. Lecture seule, sans jeton ni corps. */
    @Override
    public CompletableFuture<Response> speedrunCategories() {
        return transport.send("GET", "/v1/speedrun/categories", null, null);
    }

    @Override
    public CompletableFuture<Response> unlink(String token) {
        return transport.send("DELETE", "/v1/link", null, token);
    }
}
