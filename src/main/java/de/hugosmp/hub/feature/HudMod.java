package de.hugosmp.hub.feature;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import de.hugosmp.hub.HubClient;
import de.hugosmp.hub.ui.HubSettingsScreen;
import de.hugosmp.hub.ui.HubSettingsScreen.*;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** HUD-Anzeigen: FPS, Koordinaten, Blickrichtung, Ping, Uhrzeit, Totem-Zähler. */
public class HudMod {
    public static final String[] CORNERS = {"Oben links", "Oben rechts", "Unten links", "Unten rechts"};

    public static class Cfg {
        public boolean enabled = false;
        public boolean fps = true, coords = true, direction = true, ping = false, time = false, totems = false;
        public int corner = 0;
        public int color = 0xFFFFFF;
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("thelionking-hud.json");
    public static Cfg C = new Cfg();

    public static void load() {
        try { if (Files.exists(FILE)) C = GSON.fromJson(Files.readString(FILE), Cfg.class); } catch (Exception e) { System.err.println("[TheLionKing] HUD: " + e); }
        if (C == null) C = new Cfg();
    }
    public static void save() { try { Files.writeString(FILE, GSON.toJson(C)); } catch (Exception e) { System.err.println("[TheLionKing] HUD: " + e); } }

    public static void register() {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(HubClient.ID, "info_hud"), (g, tick) -> {
            Minecraft mc = Minecraft.getInstance();
            if (C.enabled && mc.player != null && !mc.options.hideGui) draw(g, mc);
        });
    }

    private static void draw(GuiGraphics g, Minecraft mc) {
        Player p = mc.player;
        List<String> lines = new ArrayList<>();
        if (C.fps) lines.add("FPS: " + mc.getFps());
        if (C.coords) lines.add("XYZ: " + p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ());
        if (C.direction) {
            String d = switch (p.getDirection()) { case NORTH -> "Norden"; case SOUTH -> "Süden"; case EAST -> "Osten"; case WEST -> "Westen"; default -> "?"; };
            lines.add("Blick: " + d);
        }
        if (C.ping) {
            var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(p.getUUID());
            lines.add("Ping: " + (info == null ? "-" : info.getLatency() + " ms"));
        }
        if (C.time) lines.add("Zeit: " + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
        if (C.totems) {
            int n = 0;
            for (int i = 0; i < 36; i++) if (p.getInventory().getItem(i).is(Items.TOTEM_OF_UNDYING)) n += p.getInventory().getItem(i).getCount();
            if (p.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) n += p.getOffhandItem().getCount();
            lines.add("Totems: " + n);
        }
        if (lines.isEmpty()) return;
        int lh = mc.font.lineHeight + 2, hgt = lines.size() * lh;
        int y0 = C.corner >= 2 ? g.guiHeight() - hgt - 6 : 4;
        int col = 0xFF000000 | (C.color & 0xFFFFFF);
        for (int i = 0; i < lines.size(); i++) {
            String s = lines.get(i);
            int x0 = (C.corner % 2 == 1) ? g.guiWidth() - mc.font.width(s) - 4 : 4;
            g.drawString(mc.font, s, x0, y0 + i * lh, col, true);
        }
    }

    public static Screen settings(Screen parent) {
        return new HubSettingsScreen("HUD-Anzeigen", parent,
                new ToggleRow("Aktiv", () -> C.enabled, v -> { C.enabled = v; save(); }),
                new ToggleRow("FPS", () -> C.fps, v -> { C.fps = v; save(); }),
                new ToggleRow("Koordinaten", () -> C.coords, v -> { C.coords = v; save(); }),
                new ToggleRow("Blickrichtung", () -> C.direction, v -> { C.direction = v; save(); }),
                new ToggleRow("Ping", () -> C.ping, v -> { C.ping = v; save(); }),
                new ToggleRow("Uhrzeit", () -> C.time, v -> { C.time = v; save(); }),
                new ToggleRow("Totem-Zähler", () -> C.totems, v -> { C.totems = v; save(); }),
                new CycleRow("Position", () -> CORNERS[Math.floorMod(C.corner, 4)],
                        v -> { for (int i = 0; i < 4; i++) if (CORNERS[i].equals(v)) C.corner = i; save(); }, (Object[]) CORNERS),
                new TextRow("Farbe (HEX)", () -> String.format("%06X", C.color & 0xFFFFFF),
                        v -> { try { if (v.length() == 6) { C.color = Integer.parseInt(v, 16); save(); } } catch (NumberFormatException ignored) { } }, 6));
    }
}
