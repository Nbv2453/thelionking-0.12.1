package de.hugosmp.hub;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Liest drei Dateien aus deinem GitHub-Repo (nur lesend, keine Zugangsdaten):
 *  hub.json   -> neueste Version (+ optional sha256) -> Auto-Update
 *  music.json -> gemeinsame Disc-Quellen für alle
 *  users.json -> Nutzerliste (von dir gepflegt)
 */
public class HubRemote {
    public static final String USER = "Nbv2453", REPO = "hugosmp-hub", BRANCH = "main";
    static final String RAW = "https://raw.githubusercontent.com/" + USER + "/" + REPO + "/" + BRANCH + "/";
    static final String JAR_URL = "https://github.com/" + USER + "/" + REPO + "/releases/latest/download/thelionking.jar";

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(10)).build();
    private static final Path STAGED = FabricLoader.getInstance().getConfigDir().resolve("thelionking-cache").resolve("update.jar");

    public static volatile Map<String, String> remoteMusic = new HashMap<>();
    public static volatile List<String> users = new ArrayList<>();
    public static volatile String status = "";          // Anzeige im Menü
    public static volatile boolean updateStaged = false;

    /** Zusätzliche Mods aus hub.json ("extras"): erscheinen im Menü, Jar wird in den mods-Ordner geladen. */
    public static class Extra {
        public final String id, title, desc; public volatile String category = "Utility"; public volatile String state = "Wird geladen …";
        Extra(String id, String title, String desc) { this.id = id; this.title = title; this.desc = desc; }
    }
    public static volatile List<Extra> extras = new ArrayList<>();

    public static String currentVersion() {
        return FabricLoader.getInstance().getModContainer(HubClient.ID)
                .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("0");
    }

    public static void load() {
        Thread t = new Thread(HubRemote::run, "thelionking-remote");
        t.setDaemon(true); t.start();
    }

    private static void run() {
        try { loadMusic(); } catch (Exception e) { log("music.json", e); }
        try { loadAdvent(); } catch (Exception e) { log("advent.json", e); }
        try { loadUsers(); } catch (Exception e) { log("users.json", e); }
        try { checkUpdate(); } catch (Exception e) { log("hub.json", e); }
    }

    private static void loadMusic() throws Exception {
        Map<String, String> m = new HashMap<>();
        for (var e : JsonParser.parseString(get("music.json")).getAsJsonObject().entrySet())
            if (e.getValue().isJsonPrimitive()) m.put(e.getKey(), e.getValue().getAsString());
        remoteMusic = m;
    }

    private static void loadAdvent() throws Exception {
        JsonArray a = JsonParser.parseString(get("advent.json")).getAsJsonObject().getAsJsonArray("gifts");
        List<HubAdvent.Gift> l = new ArrayList<>();
        for (JsonElement e : a) { JsonObject o = e.getAsJsonObject(); l.add(new HubAdvent.Gift(o.get("type").getAsString(), o.get("text").getAsString())); }
        if (l.size() == 24) HubAdvent.remote = l;
    }

    private static void loadUsers() throws Exception {
        JsonObject o = JsonParser.parseString(get("users.json")).getAsJsonObject();
        List<String> l = new ArrayList<>();
        JsonArray a = o.getAsJsonArray("users");
        if (a != null) for (JsonElement e : a) l.add(e.getAsString());
        users = l;
    }

    private static void checkUpdate() throws Exception {
        JsonObject o = JsonParser.parseString(get("hub.json")).getAsJsonObject();
        try { handleExtras(o); } catch (Exception e) { log("extras", e); }
        String latest = o.get("version").getAsString();
        String sha = o.has("sha256") ? o.get("sha256").getAsString().trim().toLowerCase() : "";
        if (compare(latest, currentVersion()) <= 0) { status = ""; return; }

        Path cur = currentJar();
        if (cur == null) { status = "Update " + latest + " verfügbar (Dev-Umgebung)"; return; }

        Files.createDirectories(STAGED.getParent());
        HttpResponse<InputStream> r = HTTP.send(HttpRequest.newBuilder(URI.create(JAR_URL)).timeout(Duration.ofSeconds(120)).build(),
                HttpResponse.BodyHandlers.ofInputStream());
        if (r.statusCode() != 200) throw new IllegalStateException("Download HTTP " + r.statusCode());
        try (InputStream in = r.body()) { Files.copy(in, STAGED, StandardCopyOption.REPLACE_EXISTING); }

        if (!sha.isEmpty() && !sha.equals(sha256(STAGED))) {
            Files.deleteIfExists(STAGED);
            status = "Update " + latest + " abgelehnt (Prüfsumme falsch)";
            return;
        }
        installOnExit(cur);
        updateStaged = true;
        status = "Update " + latest + " bereit – wird beim Beenden installiert";
    }

    private static void handleExtras(JsonObject o) throws Exception {
        if (!o.has("extras")) return;
        List<Extra> list = new ArrayList<>();
        Path mods = FabricLoader.getInstance().getGameDir().resolve("mods");
        for (JsonElement el : o.getAsJsonArray("extras")) {
            JsonObject x = el.getAsJsonObject();
            String id = x.get("id").getAsString();
            if (!id.matches("[A-Za-z0-9_\\-]+") || FabricLoader.getInstance().isModLoaded(id)) continue; // schon aktiv
            Extra ex = new Extra(id, x.get("title").getAsString(), x.has("desc") ? x.get("desc").getAsString() : "");
            if (x.has("category")) ex.category = x.get("category").getAsString();
            list.add(ex);
            Path target = mods.resolve(id + ".jar");
            if (Files.exists(target)) { ex.state = "Neustart nötig"; continue; }
            try {
                String sha = x.has("sha256") ? x.get("sha256").getAsString().trim().toLowerCase() : "";
                Path tmp = mods.resolve(id + ".jar.part");
                HttpResponse<InputStream> r = HTTP.send(HttpRequest.newBuilder(URI.create(x.get("url").getAsString())).timeout(Duration.ofSeconds(120)).build(),
                        HttpResponse.BodyHandlers.ofInputStream());
                if (r.statusCode() != 200) throw new IllegalStateException("HTTP " + r.statusCode());
                try (InputStream in = r.body()) { Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING); }
                if (!sha.isEmpty() && !sha.equals(sha256(tmp))) { Files.deleteIfExists(tmp); ex.state = "Prüfsumme falsch"; continue; }
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
                ex.state = "Neustart nötig";
            } catch (Exception e) { ex.state = "Fehler beim Laden"; log("extra " + id, e); }
        }
        extras = list;
    }

    /** Beim Beenden des Spiels: kurzer Hilfsprozess ersetzt die alte Jar (unter Windows ist sie bis dahin gesperrt). */
    private static void installOnExit(Path cur) {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                boolean win = System.getProperty("os.name", "").toLowerCase().contains("win");
                String from = STAGED.toAbsolutePath().toString(), to = cur.toAbsolutePath().toString();
                ProcessBuilder pb = win
                        ? new ProcessBuilder("cmd", "/c", "ping -n 4 127.0.0.1 >nul & move /Y \"" + from + "\" \"" + to + "\"")
                        : new ProcessBuilder("sh", "-c", "sleep 3; mv -f '" + from + "' '" + to + "'");
                pb.start();
            } catch (Exception ignored) { }
        }));
    }

    private static Path currentJar() {
        try {
            Path p = FabricLoader.getInstance().getModContainer(HubClient.ID).orElseThrow()
                    .getOrigin().getPaths().get(0);
            return p.toString().endsWith(".jar") && Files.isRegularFile(p) ? p : null;
        } catch (Throwable t) { return null; }
    }

    private static String get(String file) throws Exception {
        HttpResponse<String> r = HTTP.send(HttpRequest.newBuilder(URI.create(RAW + file)).timeout(Duration.ofSeconds(15)).build(),
                HttpResponse.BodyHandlers.ofString());
        if (r.statusCode() != 200) throw new IllegalStateException(file + ": HTTP " + r.statusCode());
        // Serverzeit merken (für den Adventskalender, damit eine verstellte Systemuhr nichts bringt)
        r.headers().firstValue("date").ifPresent(d -> {
            try { HubAdvent.serverOffsetMs = java.time.ZonedDateTime.parse(d, java.time.format.DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli() - System.currentTimeMillis(); }
            catch (Exception ignored) { }
        });
        return r.body();
    }

    private static String sha256(Path p) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        try (InputStream in = Files.newInputStream(p)) { byte[] b = new byte[8192]; int n; while ((n = in.read(b)) > 0) md.update(b, 0, n); }
        StringBuilder sb = new StringBuilder(); for (byte x : md.digest()) sb.append(String.format("%02x", x));
        return sb.toString();
    }

    /** Vergleicht "0.3.0" mit "0.4.1" usw. */
    static int compare(String a, String b) {
        String[] x = a.split("\\."), y = b.split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int xi = i < x.length ? num(x[i]) : 0, yi = i < y.length ? num(y[i]) : 0;
            if (xi != yi) return Integer.compare(xi, yi);
        }
        return 0;
    }
    private static int num(String s) { try { return Integer.parseInt(s.replaceAll("\\D.*", "")); } catch (Exception e) { return 0; } }
    private static void log(String f, Exception e) { System.err.println("[TheLionKing] " + f + ": " + e); }
}
