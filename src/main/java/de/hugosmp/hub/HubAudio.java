package de.hugosmp.hub;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

/** Holt die Audioquelle einer Disc: lokaler Pfad oder http(s)-Link (wird einmal in config/thelionking-cache geladen). */
public class HubAudio {
    /** Öffnet eine OGG-Datei mit dem Decoder von Minecraft (Klassenname je nach Version, daher per Reflection). */
    public static net.minecraft.client.sounds.AudioStream openOgg(Path file) throws IOException {
        InputStream in = Files.newInputStream(file);
        for (String n : new String[]{"net.minecraft.client.sounds.JOrbisAudioStream", "com.mojang.blaze3d.audio.OggAudioStream"}) {
            try {
                String rn = FabricLoader.getInstance().getMappingResolver().mapClassName("named", n);
                Class<?> c = Class.forName(rn);
                var k = c.getDeclaredConstructor(InputStream.class);
                k.setAccessible(true);
                return (net.minecraft.client.sounds.AudioStream) k.newInstance(in);
            } catch (ClassNotFoundException | NoSuchMethodException ignored) {
            } catch (ReflectiveOperationException e) { in.close(); throw new IOException(e); }
        }
        in.close();
        throw new IOException("Kein OGG-Decoder in dieser Minecraft-Version gefunden");
    }

    private static final Path CACHE = FabricLoader.getInstance().getConfigDir().resolve("thelionking-cache");
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(10)).build();

    /** Liefert den Pfad einer gültigen OGG-Datei oder eine Exception mit verständlicher Meldung. */
    public static CompletableFuture<Path> fetch(String src) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                if (HubMusic.isSpotify(src)) throw new IllegalStateException("Spotify-Links lassen sich nicht abspielen (DRM).");
                Path file;
                if (src.startsWith("http://") || src.startsWith("https://")) {
                    Files.createDirectories(CACHE);
                    file = CACHE.resolve(Integer.toHexString(src.hashCode()) + ".ogg");
                    if (!Files.exists(file) || Files.size(file) == 0) {
                        HttpResponse<InputStream> r = HTTP.send(HttpRequest.newBuilder(URI.create(src)).timeout(Duration.ofSeconds(60)).build(),
                                HttpResponse.BodyHandlers.ofInputStream());
                        if (r.statusCode() != 200) throw new IllegalStateException("Download fehlgeschlagen (HTTP " + r.statusCode() + ").");
                        Path tmp = file.resolveSibling(file.getFileName() + ".part");
                        try (InputStream in = r.body()) { Files.copy(in, tmp, java.nio.file.StandardCopyOption.REPLACE_EXISTING); }
                        Files.move(tmp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    }
                } else {
                    file = Path.of(src.replace("\"", "").trim());
                    if (!Files.isRegularFile(file)) throw new IllegalStateException("Datei nicht gefunden: " + file);
                }
                try (InputStream in = Files.newInputStream(file)) {
                    byte[] head = in.readNBytes(4);
                    if (head.length < 4 || head[0] != 'O' || head[1] != 'g' || head[2] != 'g' || head[3] != 'S')
                        throw new IllegalStateException("Keine OGG-Vorbis-Datei (MP3 wird nicht unterstützt).");
                }
                return file;
            } catch (RuntimeException e) { throw e; }
            catch (Exception e) { throw new IllegalStateException("Audio-Fehler: " + e.getMessage()); }
        });
    }
}
