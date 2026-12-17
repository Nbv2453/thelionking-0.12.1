package de.hugosmp.hub;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Notizblock: einzeilige Notizen + Button zum Speichern der aktuellen Koordinaten. */
public class HubNotes {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("thelionking-notes.json");
    public static List<String> notes = new ArrayList<>();

    public static void load() {
        try { if (Files.exists(FILE)) { List<String> l = GSON.fromJson(Files.readString(FILE), new TypeToken<List<String>>() {}.getType()); if (l != null) notes = l; } }
        catch (Exception e) { System.err.println("[TheLionKing] Notizen: " + e); }
    }
    public static void save() { try { Files.writeString(FILE, GSON.toJson(notes)); } catch (Exception e) { System.err.println("[TheLionKing] Notizen: " + e); } }

    public static void add(String s) { if (s != null && !s.isBlank()) { notes.add(0, s.trim()); save(); } }
    public static void remove(int i) { if (i >= 0 && i < notes.size()) { notes.remove(i); save(); } }

    /** Fügt "Koordinaten: X Y Z (Dimension)" hinzu. */
    public static void addCoords() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        String dim = "?";
        Matcher m = Pattern.compile("/ ([^\\]]+)\\]").matcher(mc.level.dimension().toString());
        if (m.find()) {
            String d = m.group(1).trim();
            dim = d.endsWith("overworld") ? "Overworld" : d.endsWith("the_nether") ? "Nether" : d.endsWith("the_end") ? "End" : d;
        }
        add("Koordinaten: " + mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ() + " (" + dim + ")");
    }
}
