package de.hugosmp.hub;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.hugosmp.hub.feature.CrosshairMod;
import de.hugosmp.hub.feature.HudMod;
import de.hugosmp.hub.feature.SellMacro;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Profile: speichert/lädt Design + Einstellungen der Hub-Mods + Ein/Aus-Zustand aller Kacheln. */
public class HubProfiles {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("thelionking-profiles.json");
    private static JsonObject all = new JsonObject();

    public static void load() {
        try { if (Files.exists(FILE)) all = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject(); }
        catch (Exception e) { System.err.println("[TheLionKing] Profile: " + e); all = new JsonObject(); }
    }
    private static void write() { try { Files.writeString(FILE, GSON.toJson(all)); } catch (Exception e) { System.err.println("[TheLionKing] Profile: " + e); } }

    public static List<String> names() {
        List<String> l = new ArrayList<>(all.keySet()); java.util.Collections.sort(l, String.CASE_INSENSITIVE_ORDER); return l;
    }

    public static void saveCurrent(String name) {
        JsonObject p = new JsonObject();
        p.add("theme", GSON.toJsonTree(HubTheme.I));
        p.add("sell", GSON.toJsonTree(SellMacro.C));
        p.add("crosshair", GSON.toJsonTree(CrosshairMod.C));
        p.add("hud", GSON.toJsonTree(HudMod.C));
        p.add("sounds", GSON.toJsonTree(de.hugosmp.hub.feature.SoundMod.C));
        JsonObject mods = new JsonObject();
        for (ModRegistry.Entry m : ModRegistry.MODS) if (!m.actionOnly && m.installed()) mods.addProperty(m.title, m.isEnabled());
        p.add("mods", mods);
        all.add(name, p); write();
    }

    public static boolean apply(String name) {
        if (!all.has(name)) return false;
        try {
            JsonObject p = all.getAsJsonObject(name);
            if (p.has("theme")) { HubTheme.I = GSON.fromJson(p.get("theme"), HubTheme.class); HubTheme.save(); }
            if (p.has("sell")) { SellMacro.C = GSON.fromJson(p.get("sell"), SellMacro.Cfg.class); SellMacro.save(); }
            if (p.has("crosshair")) { CrosshairMod.C = GSON.fromJson(p.get("crosshair"), CrosshairMod.Cfg.class); CrosshairMod.save(); }
            if (p.has("hud")) { HudMod.C = GSON.fromJson(p.get("hud"), HudMod.Cfg.class); HudMod.save(); }
            if (p.has("sounds")) { de.hugosmp.hub.feature.SoundMod.C = GSON.fromJson(p.get("sounds"), de.hugosmp.hub.feature.SoundMod.Cfg.class); de.hugosmp.hub.feature.SoundMod.save(); }
            if (p.has("mods")) {
                for (Map.Entry<String, com.google.gson.JsonElement> e : p.getAsJsonObject("mods").entrySet())
                    for (ModRegistry.Entry m : ModRegistry.MODS)
                        if (m.title.equals(e.getKey()) && !m.actionOnly && m.installed()) m.setEnabled(e.getValue().getAsBoolean());
            }
            return true;
        } catch (Exception e) { System.err.println("[TheLionKing] Profil laden: " + e); return false; }
    }

    public static void delete(String name) { all.remove(name); write(); }
}
