package de.hugosmp.hub.feature;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import de.hugosmp.hub.HubAudio;
import de.hugosmp.hub.HubPlayer;
import de.hugosmp.hub.ui.HubSettingsScreen;
import de.hugosmp.hub.ui.HubSettingsScreen.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Eigene Sounds für Ereignisse (Totem-Pop, Tod, Welt betreten).
 * Quelle: Pfad oder Direktlink auf eine .ogg-Datei. TikTok/YouTube/Spotify-Seiten liefern keine Audiodatei
 * und sind nicht abspielbar; die Datei muss vorher z. B. mit Audacity als OGG exportiert und gehostet werden.
 */
public class SoundMod {
    public static class Cfg {
        public boolean enabled = false;
        public String popSelf = "", popOthers = "", death = "", join = "";
        public int volume = 100;      // 0-150 %
        public int maxSeconds = 4;    // Sound wird nach so vielen Sekunden gestoppt
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("thelionking-sounds.json");
    public static Cfg C = new Cfg();

    private static final Map<String, Path> READY = new ConcurrentHashMap<>();
    private static final Set<String> LOADING = ConcurrentHashMap.newKeySet();
    private static boolean deathPlayed = false, pendingJoin = false;

    public static void load() {
        try { if (Files.exists(FILE)) C = GSON.fromJson(Files.readString(FILE), Cfg.class); } catch (Exception e) { System.err.println("[TheLionKing] Sounds: " + e); }
        if (C == null) C = new Cfg();
    }
    public static void save() { try { Files.writeString(FILE, GSON.toJson(C)); } catch (Exception e) { System.err.println("[TheLionKing] Sounds: " + e); } }

    // ------------------------------------------------------------------ Ereignisse
    public static void onJoin() { pendingJoin = true; }

    /** Vom Mixin aufgerufen (Entity-Event 35 = Totem wurde verbraucht). */
    public static void onTotemPop(Entity e) {
        Minecraft mc = Minecraft.getInstance();
        if (!C.enabled || !mc.isSameThread()) return;
        if (e == mc.player) play(C.popSelf, false);
        else if (e instanceof Player) play(C.popOthers, false);
    }

    public static void tick(Minecraft mc) {
        if (C.enabled) {
            if (mc.screen instanceof DeathScreen) { if (!deathPlayed) { deathPlayed = true; play(C.death, false); } }
            else deathPlayed = false;
            if (pendingJoin && mc.player != null) { pendingJoin = false; play(C.join, false); }
        }
    }

    // ------------------------------------------------------------------ Abspielen
    public static void play(String src, boolean force) {
        if (src == null || src.isBlank() || (!C.enabled && !force)) return;
        String s = src.trim();
        Minecraft mc = Minecraft.getInstance();
        Path ready = READY.get(s);
        if (ready != null) { start(ready); return; }
        if (!LOADING.add(s)) return; // wird schon geladen
        HubAudio.fetch(s).whenComplete((path, err) -> mc.execute(() -> {
            LOADING.remove(s);
            if (err != null) { toast(mc, (err.getCause() != null ? err.getCause() : err).getMessage()); return; }
            READY.put(s, path);
            start(path);
        }));
    }

    /** Lädt alle eingestellten Quellen im Hintergrund vor, damit der erste Sound ohne Verzögerung kommt. */
    public static void warmup() {
        for (String s : new String[]{C.popSelf, C.popOthers, C.death, C.join}) {
            if (s == null || s.isBlank() || READY.containsKey(s.trim()) || !LOADING.add(s.trim())) continue;
            String key = s.trim();
            HubAudio.fetch(key).whenComplete((path, err) -> { LOADING.remove(key); if (err == null) READY.put(key, path); });
        }
    }

    private static void start(Path file) {
        HubPlayer.play(file, Math.max(0, C.volume) / 100f, Math.max(1, C.maxSeconds));
    }

    private static void toast(Minecraft mc, String msg) {
        if (mc.player != null && msg != null) mc.player.displayClientMessage(Component.literal("[Sounds] " + msg), true);
    }

    // ------------------------------------------------------------------ Einstellungsseite
    public static Screen settings(Screen parent) {
        return new HubSettingsScreen("Custom Sounds", parent,
                new ToggleRow("Aktiv", () -> C.enabled, v -> { C.enabled = v; save(); }),
                new TextRow("Totem-Pop (du) - Link/Pfad .ogg", () -> C.popSelf, v -> { C.popSelf = v; save(); }, 400),
                new TextRow("Totem-Pop (andere Spieler)", () -> C.popOthers, v -> { C.popOthers = v; save(); }, 400),
                new TextRow("Tod", () -> C.death, v -> { C.death = v; save(); }, 400),
                new TextRow("Welt betreten", () -> C.join, v -> { C.join = v; save(); }, 400),
                new SliderRow("Lautstärke (%)", 0, 150, 5, () -> C.volume, v -> { C.volume = (int) Math.round(v); save(); }, false),
                new SliderRow("Max. Länge (Sek.)", 1, 15, 1, () -> C.maxSeconds, v -> { C.maxSeconds = (int) Math.round(v); save(); }, false),
                new ButtonRow("Quellen laden & testen", "Totem-Pop testen", () -> { warmup(); play(C.popSelf, true); }));
    }
}
