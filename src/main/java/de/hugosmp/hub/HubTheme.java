package de.hugosmp.hub;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/** Speichert das Menü-Design (Farben) in config/thelionking-theme.json. */
public class HubTheme {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("thelionking-theme.json");

    // RGB ohne Alpha. Standard = Blau-Lila-Verlauf wie im Vorbild.
    public int colorLeft = 0x14405F;
    public int colorRight = 0x5A1F6E;
    public int accent = 0x5CC8FF;
    public int panelAlpha = 235; // 0-255

    public static HubTheme I = new HubTheme();

    public static void load() {
        try {
            if (Files.exists(FILE)) I = GSON.fromJson(Files.readString(FILE), HubTheme.class);
        } catch (Exception e) { System.err.println("[TheLionKing] Theme: " + e); }
        if (I == null) I = new HubTheme();
    }

    public static void save() {
        try { Files.writeString(FILE, GSON.toJson(I)); }
        catch (Exception e) { System.err.println("[TheLionKing] Theme: " + e); }
    }

    public static int argb(int rgb, int a) { return (a << 24) | (rgb & 0xFFFFFF); }

    public static int lerp(int c1, int c2, float t) {
        int r = (int) (((c1 >> 16) & 255) * (1 - t) + ((c2 >> 16) & 255) * t);
        int g = (int) (((c1 >> 8) & 255) * (1 - t) + ((c2 >> 8) & 255) * t);
        int b = (int) ((c1 & 255) * (1 - t) + (c2 & 255) * t);
        return (r << 16) | (g << 8) | b;
    }
}
