package de.hugosmp.hub.feature;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import de.hugosmp.hub.ui.HubSettingsScreen;
import de.hugosmp.hub.ui.HubSettingsScreen.*;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

import java.nio.file.Files;
import java.nio.file.Path;

/** Eigenes Fadenkreuz: ersetzt das Vanilla-Fadenkreuz, wenn aktiviert. */
public class CrosshairMod {
    public static final String[] STYLES = {"Kreuz", "Plus mit Lücke", "Punkt", "Kreis", "Quadrat", "X"};

    public static class Cfg {
        public boolean enabled = false;
        public int style = 1;
        public int color = 0x00FF66;   // RGB
        public int alpha = 255;
        public int size = 6;           // Armlänge / Radius
        public int thickness = 1;
        public int gap = 2;
        public boolean outline = true;
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("thelionking-crosshair.json");
    public static Cfg C = new Cfg();

    public static void load() {
        try { if (Files.exists(FILE)) C = GSON.fromJson(Files.readString(FILE), Cfg.class); } catch (Exception e) { System.err.println("[TheLionKing] Crosshair: " + e); }
        if (C == null) C = new Cfg();
    }
    public static void save() { try { Files.writeString(FILE, GSON.toJson(C)); } catch (Exception e) { System.err.println("[TheLionKing] Crosshair: " + e); } }

    public static void register() {
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, original -> (g, tickCounter) -> {
            Minecraft mc = Minecraft.getInstance();
            if (C.enabled && mc.options.getCameraType().isFirstPerson()) draw(g, g.guiWidth() / 2, g.guiHeight() / 2);
            else original.render(g, tickCounter);
        });
    }

    private static void draw(GuiGraphics g, int cx, int cy) {
        int col = (C.alpha << 24) | (C.color & 0xFFFFFF);
        int t = Math.max(1, C.thickness), s = Math.max(1, C.size), gp = Math.max(0, C.gap);
        int a = t / 2; // Offset, damit die Linie mittig sitzt
        switch (C.style) {
            case 0 -> { bar(g, cx - s, cy - a, cx + s + 1, cy - a + t, col); bar(g, cx - a, cy - s, cx - a + t, cy + s + 1, col); }
            case 1 -> {
                bar(g, cx - gp - s, cy - a, cx - gp, cy - a + t, col); bar(g, cx + gp + 1, cy - a, cx + gp + 1 + s, cy - a + t, col);
                bar(g, cx - a, cy - gp - s, cx - a + t, cy - gp, col); bar(g, cx - a, cy + gp + 1, cx - a + t, cy + gp + 1 + s, col);
            }
            case 2 -> bar(g, cx - t, cy - t, cx + t + 1, cy + t + 1, col);
            case 3 -> {
                for (int dy = -s; dy <= s; dy++) {
                    int outer = (int) Math.round(Math.sqrt(Math.max(0, (double) s * s - dy * dy)));
                    int inner = Math.abs(dy) >= s - t + 1 ? -1 : (int) Math.round(Math.sqrt(Math.max(0, (double) (s - t) * (s - t) - dy * dy)));
                    if (inner < 0) bar(g, cx - outer, cy + dy, cx + outer + 1, cy + dy + 1, col);
                    else { bar(g, cx - outer, cy + dy, cx - inner, cy + dy + 1, col); bar(g, cx + inner + 1, cy + dy, cx + outer + 1, cy + dy + 1, col); }
                }
            }
            case 4 -> {
                bar(g, cx - s, cy - s, cx + s + 1, cy - s + t, col); bar(g, cx - s, cy + s + 1 - t, cx + s + 1, cy + s + 1, col);
                bar(g, cx - s, cy - s, cx - s + t, cy + s + 1, col); bar(g, cx + s + 1 - t, cy - s, cx + s + 1, cy + s + 1, col);
            }
            case 5 -> { for (int i = -s; i <= s; i++) { bar(g, cx + i, cy + i, cx + i + t, cy + i + 1, col); bar(g, cx + i, cy - i, cx + i + t, cy - i + 1, col); } }
            default -> { }
        }
    }

    private static void bar(GuiGraphics g, int x1, int y1, int x2, int y2, int col) {
        if (C.outline) g.fill(x1 - 1, y1 - 1, x2 + 1, y2 + 1, (Math.min(C.alpha, 200) << 24));
        g.fill(x1, y1, x2, y2, col);
    }

    // ------------------------------------------------------------------ Einstellungsseite
    public static Screen settings(Screen parent) {
        return new HubSettingsScreen("Crosshair", parent,
                new ToggleRow("Aktiv", () -> C.enabled, v -> { C.enabled = v; save(); }),
                new CycleRow("Stil", () -> STYLES[Math.floorMod(C.style, STYLES.length)],
                        v -> { for (int i = 0; i < STYLES.length; i++) if (STYLES[i].equals(v)) C.style = i; save(); }, (Object[]) STYLES),
                new TextRow("Farbe (HEX)", () -> String.format("%06X", C.color & 0xFFFFFF),
                        v -> { try { if (v.length() == 6) { C.color = Integer.parseInt(v, 16); save(); } } catch (NumberFormatException ignored) { } }, 6),
                new SliderRow("Größe", 1, 20, 1, () -> C.size, v -> { C.size = (int) Math.round(v); save(); }, false),
                new SliderRow("Dicke", 1, 6, 1, () -> C.thickness, v -> { C.thickness = (int) Math.round(v); save(); }, false),
                new SliderRow("Lücke", 0, 12, 1, () -> C.gap, v -> { C.gap = (int) Math.round(v); save(); }, false),
                new SliderRow("Deckkraft", 30, 255, 5, () -> C.alpha, v -> { C.alpha = (int) Math.round(v); save(); }, false),
                new ToggleRow("Schwarzer Rand", () -> C.outline, v -> { C.outline = v; save(); }));
    }
}
