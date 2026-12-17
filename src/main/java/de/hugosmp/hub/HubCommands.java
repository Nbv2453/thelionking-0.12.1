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

/** Schnellbefehle: eigene Chat-Befehle als Klick-Liste (z. B. /home, /ah). */
public class HubCommands {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("thelionking-commands.json");
    public static List<String> list = new ArrayList<>();

    public static void load() {
        try { if (Files.exists(FILE)) { List<String> l = GSON.fromJson(Files.readString(FILE), new TypeToken<List<String>>() {}.getType()); if (l != null) list = l; } }
        catch (Exception e) { System.err.println("[TheLionKing] Befehle: " + e); }
    }
    public static void save() { try { Files.writeString(FILE, GSON.toJson(list)); } catch (Exception e) { System.err.println("[TheLionKing] Befehle: " + e); } }
    public static void add(String s) { if (s != null && !s.isBlank() && !list.contains(s.trim())) { list.add(s.trim()); save(); } }
    public static void remove(int i) { if (i >= 0 && i < list.size()) { list.remove(i); save(); } }

    /** Führt den Eintrag aus: mit "/" als Befehl, sonst als Chat-Nachricht. */
    public static void run(String s) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        mc.setScreen(null);
        if (s.startsWith("/")) mc.player.connection.sendCommand(s.substring(1)); else mc.player.connection.sendChat(s);
    }
}
