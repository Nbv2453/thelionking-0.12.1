package de.hugosmp.hub;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Zuordnung Music Disc -> Quelle (Dateipfad oder Direktlink auf OGG/MP3).
 * Spotify-Links lassen sich NICHT abspielen (DRM); die Eingabe wird deshalb nur gespeichert.
 * Die eigentliche Wiedergabe in der Jukebox ist der nächste Schritt (siehe README).
 */
public class HubMusic {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("thelionking-music.json");

    public static final String[] DISCS = {
            "music_disc_13", "music_disc_cat", "music_disc_blocks", "music_disc_chirp", "music_disc_far",
            "music_disc_mall", "music_disc_mellohi", "music_disc_stal", "music_disc_strad", "music_disc_ward",
            "music_disc_11", "music_disc_wait", "music_disc_pigstep", "music_disc_otherside", "music_disc_5",
            "music_disc_relic", "music_disc_creator", "music_disc_creator_music_box", "music_disc_precipice",
            "music_disc_tears", "music_disc_lava_chicken"
    };

    public static Map<String, String> sources = new LinkedHashMap<>();

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                Map<String, String> m = GSON.fromJson(Files.readString(FILE), new TypeToken<Map<String, String>>() {}.getType());
                if (m != null) sources = m;
            }
        } catch (Exception e) { System.err.println("[TheLionKing] Music: " + e); }
    }

    public static void save() {
        try { Files.writeString(FILE, GSON.toJson(sources)); }
        catch (Exception e) { System.err.println("[TheLionKing] Music: " + e); }
    }

    /** Eigene Eingabe hat Vorrang, sonst die gemeinsame aus dem GitHub-Repo. */
    public static String sourceFor(String disc) {
        String l = sources.get(disc);
        if (l != null && !l.isBlank()) return l;
        return HubRemote.remoteMusic.get(disc);
    }

    public static boolean isSpotify(String s) { return s != null && s.contains("spotify.com"); }
}
