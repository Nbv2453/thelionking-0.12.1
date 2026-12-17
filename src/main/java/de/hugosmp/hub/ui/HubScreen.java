package de.hugosmp.hub.ui;

import de.hugosmp.hub.HubAdvent;
import de.hugosmp.hub.HubCommands;
import de.hugosmp.hub.HubMusic;
import de.hugosmp.hub.HubRemote;
import de.hugosmp.hub.HubNotes;
import de.hugosmp.hub.HubProfiles;
import de.hugosmp.hub.HubTheme;
import de.hugosmp.hub.ModRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * Hauptmenü im Stil des Vorbilds: oben Tabs (Mods / Design / Musik / Nutzer),
 * links Seitenleiste mit Kategorien, rechts Suche + große Kacheln.
 */
public class HubScreen extends Screen {
    private enum Tab { MODS("Mods"), DESIGN("Design"), MUSIK("Musik"), PROFILE("Profile"), NOTES("Notizen"), BEFEHLE("Befehle"), ADVENT("Advent"), NUTZER("Nutzer");
        final String label; Tab(String l) { label = l; } }

    private static final String[] CATS = {"Alle Mods", "PvP", "Automation", "Utility", "Spiele", "Visuell"};
    private static final int SIDE = 126;

    private final Screen parent;
    private Tab tab = Tab.MODS;
    private int x, y, w, h;

    // Mods-Tab
    private String category = "Alle Mods", query = "";
    private EditBox searchBox;
    // Design-Tab
    private EditBox leftBox, rightBox, accentBox;
    // Musik-Tab
    private int musicScroll = 0, editingDisc = -1;
    private EditBox discBox;
    // Profile / Notizen
    private EditBox nameBox, noteBox;
    private String profileSel = null, profileMsg = "";
    private boolean draggingAlpha = false;
    private int notesScroll = 0, cmdScroll = 0, advSel = 0;
    private EditBox cmdBox;
    // Animation
    private long openedAt = 0;
    private final float[] hoverAmt = new float[16];

    public HubScreen(Screen parent) { super(Component.literal("TheLionKing")); this.parent = parent; }

    @Override
    protected void init() {
        w = Math.min(width - 40, 560);
        h = Math.min(height - 40, 330);
        x = (width - w) / 2; y = (height - h) / 2;
        if (openedAt == 0) openedAt = System.nanoTime();
        rebuildTabWidgets();
    }

    private void rebuildTabWidgets() {
        clearWidgets();
        leftBox = rightBox = accentBox = discBox = searchBox = nameBox = noteBox = cmdBox = null;
        if (tab == Tab.MODS) {
            searchBox = addRenderableWidget(new EditBox(font, x + SIDE + 16, y + 52, w - SIDE - 32, 18, Component.literal("Suchen")));
            searchBox.setHint(Component.literal("Suchen"));
            searchBox.setValue(query);
            searchBox.setResponder(v -> query = v.toLowerCase().trim());
        } else if (tab == Tab.DESIGN) {
            leftBox = addRenderableWidget(new EditBox(font, x + 150, y + 100, 80, 18, Component.literal("links")));
            rightBox = addRenderableWidget(new EditBox(font, x + 150, y + 126, 80, 18, Component.literal("rechts")));
            accentBox = addRenderableWidget(new EditBox(font, x + 150, y + 152, 80, 18, Component.literal("akzent")));
            leftBox.setValue(hex(HubTheme.I.colorLeft)); rightBox.setValue(hex(HubTheme.I.colorRight)); accentBox.setValue(hex(HubTheme.I.accent));
            leftBox.setResponder(s -> { Integer c = parse(s); if (c != null) { HubTheme.I.colorLeft = c; HubTheme.save(); } });
            rightBox.setResponder(s -> { Integer c = parse(s); if (c != null) { HubTheme.I.colorRight = c; HubTheme.save(); } });
            accentBox.setResponder(s -> { Integer c = parse(s); if (c != null) { HubTheme.I.accent = c; HubTheme.save(); } });
        } else if (tab == Tab.PROFILE) {
            nameBox = addRenderableWidget(new EditBox(font, x + 142, y + 54, 200, 18, Component.literal("Profilname")));
            nameBox.setHint(Component.literal("Profilname")); nameBox.setMaxLength(30);
        } else if (tab == Tab.NOTES) {
            noteBox = addRenderableWidget(new EditBox(font, x + 142, y + 54, w - SIDE - 16 - 16 - 110, 18, Component.literal("Notiz")));
            noteBox.setHint(Component.literal("Neue Notiz (Enter)")); noteBox.setMaxLength(120);
        } else if (tab == Tab.BEFEHLE) {
            cmdBox = addRenderableWidget(new EditBox(font, x + 142, y + 54, w - SIDE - 16 - 16 - 110, 18, Component.literal("Befehl")));
            cmdBox.setHint(Component.literal("/befehl oder Nachricht (Enter)")); cmdBox.setMaxLength(100);
        } else if (tab == Tab.MUSIK && editingDisc >= 0) {
            discBox = addRenderableWidget(new EditBox(font, x + 140, y + h - 56, w - 260, 18, Component.literal("Quelle")));
            discBox.setMaxLength(400);
            discBox.setValue(HubMusic.sources.getOrDefault(HubMusic.DISCS[editingDisc], ""));
            setFocused(discBox);
        }
    }

    private static String hex(int c) { return String.format("%06X", c & 0xFFFFFF); }
    private static Integer parse(String s) { try { return s.length() == 6 ? Integer.parseInt(s, 16) : null; } catch (NumberFormatException e) { return null; } }

    // ================================================================== Zeichnen
    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        float fade = Math.min(1f, (System.nanoTime() - openedAt) / 2.0e8f);
        g.fill(0, 0, width, height, ((int) (0x88 * fade) << 24));
        HubTheme t = HubTheme.I;
        hGradient(g, x, y, x + w, y + h, HubTheme.argb(t.colorLeft, t.panelAlpha), HubTheme.argb(t.colorRight, t.panelAlpha));
        border(g, x, y, x + w, y + h, 0xFF7C8AA5);
        g.fill(x, y, x + SIDE, y + h, 0x22000000);
        g.fill(x + SIDE, y, x + SIDE + 1, y + h, 0x33000000);

        // Logo + Kategorien (Seitenleiste)
        // Name der Mod: Buchstaben laufen vom Akzent- zum Weißton
        String modName = "TheLionKing";
        int lx = x + 14;
        for (int i = 0; i < modName.length(); i++) {
            String ch = String.valueOf(modName.charAt(i));
            int col = 0xFF000000 | HubTheme.lerp(t.accent, 0xFFFFFF, (float) i / (modName.length() - 1));
            g.drawString(font, ch, lx, y + 14, col, true);
            lx += font.width(ch);
        }
        g.drawString(font, "Hub-Menü", x + 14, y + 27, 0xFF9AA4B8, false);
        for (int i = 0; i < CATS.length; i++) {
            int cy = y + 52 + i * 26;
            boolean sel = tab == Tab.MODS && CATS[i].equals(category), hov = in(mx, my, x + 8, cy, 110, 22);
            if (sel || hov) g.fill(x + 8, cy, x + 118, cy + 22, sel ? 0x44FFFFFF : 0x22FFFFFF);
            if (sel) g.fill(x + 6, cy + 3, x + 8, cy + 19, HubTheme.argb(t.accent, 255));
            g.drawString(font, CATS[i], x + 18, cy + 7, sel ? 0xFFFFFFFF : 0xFFB8C0D0, false);
        }
        g.drawString(font, "v" + HubRemote.currentVersion(), x + 14, y + h - 16, 0xFF8A93A8, false);
        if (!HubRemote.status.isEmpty())
            g.drawWordWrap(font, Component.literal(HubRemote.status), x + 8, y + h - 70, 112, 0xFFFFD27A);

        // Tabs (oben)
        int tx = x + SIDE + 16;
        for (Tab tb : Tab.values()) {
            int tw = font.width(tb.label);
            boolean sel = tb == tab, hov = in(mx, my, tx - 4, y + 10, tw + 8, 22);
            g.drawString(font, tb.label, tx, y + 18, sel ? 0xFFFFFFFF : (hov ? 0xFFDDE3F0 : 0xFFB8C0D0), false);
            if (tb == Tab.ADVENT && HubAdvent.availableCount() > 0) g.drawString(font, "•", tx + tw + 2, y + 17, 0xFFFF4D4D, false);
            if (sel) g.fill(tx - 2, y + 31, tx + tw + 2, y + 33, HubTheme.argb(t.accent, 255));
            tx += tw + 16;
        }
        boolean xh = in(mx, my, x + w - 30, y + 10, 20, 20);
        g.drawCenteredString(font, "x", x + w - 20, y + 16, xh ? 0xFFFFFFFF : 0xFFB8C0D0);
        g.fill(x + SIDE + 1, y + 40, x + w - 1, y + 41, 0x44FFFFFF);

        switch (tab) {
            case MODS -> renderMods(g, mx, my);
            case DESIGN -> renderDesign(g);
            case MUSIK -> renderMusic(g, mx, my);
            case PROFILE -> renderProfiles(g, mx, my);
            case NOTES -> renderNotes(g, mx, my);
            case BEFEHLE -> renderCommands(g, mx, my);
            case ADVENT -> renderAdvent(g, mx, my);
            case NUTZER -> renderUsers(g);
        }
        super.render(g, mx, my, dt);
        if (fade < 1f) { // Einblend-Animation: Deckschicht blendet aus
            int a = (int) ((1f - fade) * 255);
            hGradient(g, x, y, x + w, y + h, HubTheme.argb(t.colorLeft, a), HubTheme.argb(t.colorRight, a));
        }
    }

    private int[] tile(int i) { // x, y, w, h der i-ten Kachel (2 Spalten)
        int cw = (w - SIDE - 16 * 3) / 2, chh = 60;
        return new int[]{x + SIDE + 16 + (i % 2) * (cw + 16), y + 82 + (i / 2) * (chh + 8), cw, chh};
    }

    private boolean matches(String cat, String title, String desc) {
        if (!category.equals("Alle Mods") && !category.equalsIgnoreCase(cat)) return false;
        return query.isEmpty() || title.toLowerCase().contains(query) || desc.toLowerCase().contains(query);
    }

    private List<ModRegistry.Entry> visibleMods() {
        List<ModRegistry.Entry> l = new ArrayList<>();
        for (ModRegistry.Entry m : ModRegistry.MODS) if (matches(m.category, m.title, m.desc)) l.add(m);
        return l;
    }

    private void renderMods(GuiGraphics g, int mx, int my) {
        HubTheme t = HubTheme.I;
        int n = 0;
        for (ModRegistry.Entry m : visibleMods()) {
            if (n >= 8) break;
            int[] r = tile(n++);
            boolean hov = in(mx, my, r[0], r[1], r[2], r[3]), on = m.isEnabled();
            int ti = n - 1;
            hoverAmt[ti] += ((hov ? 1f : 0f) - hoverAmt[ti]) * 0.25f;
            g.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], 0x44000000);
            g.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], ((int) (hoverAmt[ti] * 0x44) << 24) | 0xFFFFFF);
            border(g, r[0], r[1], r[0] + r[2], r[1] + r[3], on && !m.actionOnly ? HubTheme.argb(t.accent, 255) : 0xFF55607A);
            g.renderItem(new ItemStack(m.icon), r[0] + 8, r[1] + 8);
            g.drawCenteredString(font, m.title, r[0] + r[2] / 2, r[1] + 12, 0xFFFFFFFF);
            g.drawCenteredString(font, m.desc, r[0] + r[2] / 2, r[1] + 28, 0xFFB8C0D0);
            String st = !m.installed() ? "nicht installiert" : m.actionOnly ? "ÖFFNEN" : on ? "AN" : "AUS";
            int col = !m.installed() ? 0xFF8A93A8 : m.actionOnly ? 0xFFFFD27A : on ? 0xFF6BE675 : 0xFFFF6B7A;
            g.drawCenteredString(font, st, r[0] + r[2] / 2, r[1] + 44, col);
        }
        for (var ex : HubRemote.extras) {
            if (n >= 8 || !matches(ex.category, ex.title, ex.desc)) continue;
            int[] r = tile(n++);
            g.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], 0x33000000);
            border(g, r[0], r[1], r[0] + r[2], r[1] + r[3], 0xFFFFD27A);
            g.renderItem(new ItemStack(Items.ENDER_CHEST), r[0] + 8, r[1] + 8);
            g.drawCenteredString(font, ex.title, r[0] + r[2] / 2, r[1] + 12, 0xFFFFFFFF);
            g.drawCenteredString(font, ex.desc, r[0] + r[2] / 2, r[1] + 28, 0xFFB8C0D0);
            g.drawCenteredString(font, "NEU: " + ex.state, r[0] + r[2] / 2, r[1] + 44, 0xFFFFD27A);
        }
        if (n == 0) g.drawCenteredString(font, "Keine Mods gefunden", x + SIDE + (w - SIDE) / 2, y + 140, 0xFF8A93A8);
        g.drawString(font, "Links: Ein/Aus   Rechts: Einstellungen", x + SIDE + 16, y + h - 16, 0xFF8A93A8, false);
    }

    private static final int[][] PRESETS = {
            {0x14405F, 0x5A1F6E, 0x5CC8FF}, {0x0F4D3A, 0x1D2E6B, 0x6BE675}, {0x5C1A1A, 0x2A1450, 0xFF6B7A},
            {0x6A3B0F, 0x3B1458, 0xFFB84D}, {0x222222, 0x444444, 0xFFFFFF}};

    private void renderDesign(GuiGraphics g) {
        g.drawString(font, "Farbe links (HEX)", x + 142, y + 88, 0xFFB8C0D0, false);
        g.drawString(font, "Farbe rechts (HEX)", x + 142, y + 114, 0xFFB8C0D0, false);
        g.drawString(font, "Akzent (HEX)", x + 142, y + 140, 0xFFB8C0D0, false);
        g.drawString(font, "Transparenz", x + 142, y + 242, 0xFFFFFFFF, true);
        int sx = x + 142, sy = y + 256, sw = 200;
        g.fill(sx, sy, sx + sw, sy + 12, 0x66000000); border(g, sx, sy, sx + sw, sy + 12, 0xFF55607A);
        float f = (HubTheme.I.panelAlpha - 100) / 155f;
        g.fill(sx, sy, sx + (int) (sw * f), sy + 12, HubTheme.argb(HubTheme.I.accent, 150));
        g.fill(sx + (int) ((sw - 4) * f), sy, sx + (int) ((sw - 4) * f) + 4, sy + 12, 0xFFFFFFFF);
        g.drawString(font, "Vorlagen", x + 142, y + 186, 0xFFFFFFFF, true);
        for (int i = 0; i < PRESETS.length; i++) {
            int px = x + 142 + i * 62, py = y + 202;
            hGradient(g, px, py, px + 54, py + 30, 0xFF000000 | PRESETS[i][0], 0xFF000000 | PRESETS[i][1]);
            border(g, px, py, px + 54, py + 30, 0xFFAAB3C5);
        }
    }

    private int musicRows() { return Math.max(1, (h - 130) / 16); }

    private void renderMusic(GuiGraphics g, int mx, int my) {
        g.drawString(font, "Datei-Pfad oder Direktlink auf eine .ogg-Datei. Spotify/MP3 geht nicht.", x + 142, y + 50, 0xFFB8C0D0, false);
        for (int i = 0; i < musicRows() && i + musicScroll < HubMusic.DISCS.length; i++) {
            int idx = i + musicScroll, ry = y + 66 + i * 16;
            String id = HubMusic.DISCS[idx];
            if (in(mx, my, x + 136, ry, w - 150, 15) || idx == editingDisc) g.fill(x + 136, ry, x + w - 14, ry + 15, 0x33FFFFFF);
            String own = HubMusic.sources.get(id), src = HubMusic.sourceFor(id);
            boolean shared = (own == null || own.isBlank()) && src != null;
            g.drawString(font, id.replace("music_disc_", ""), x + 142, ry + 4, 0xFFFFFFFF, false);
            String shown = src == null || src.isBlank() ? "—" : (HubMusic.isSpotify(src) ? "Spotify (geht nicht)" : (shared ? "[gemeinsam] " : "") + trim(src, 30));
            g.drawString(font, shown, x + 250, ry + 4, src == null || src.isBlank() ? 0xFF8A93A8 : 0xFF6BE675, false);
        }
        if (editingDisc >= 0) {
            g.drawString(font, "Quelle für " + HubMusic.DISCS[editingDisc] + " (Enter = speichern):", x + 140, y + h - 70, 0xFFFFFFFF, false);
        } else {
            g.drawString(font, "Disc anklicken = bearbeiten", x + 142, y + h - 16, 0xFF8A93A8, false);
            shareBtn(g, x + w - 214, y + h - 32, "Kopieren", mx, my);
            shareBtn(g, x + w - 112, y + h - 32, "Einfügen", mx, my);
        }
    }

    private void shareBtn(GuiGraphics g, int bx, int by, String text, int mx, int my) {
        g.fill(bx, by, bx + 96, by + 20, in(mx, my, bx, by, 96, 20) ? 0x66FFFFFF : 0x66000000);
        border(g, bx, by, bx + 96, by + 20, 0xFF55607A);
        g.drawCenteredString(font, text, bx + 48, by + 6, 0xFFFFFFFF);
    }

    /** Teilen ohne Server: alle Disc-Quellen als Text kopieren/einfügen. */
    private void shareClick(boolean paste) {
        Minecraft mc = Minecraft.getInstance();
        var gson = new com.google.gson.Gson();
        if (!paste) { mc.keyboardHandler.setClipboard(gson.toJson(HubMusic.sources)); return; }
        try {
            java.util.Map<String, String> m = gson.fromJson(mc.keyboardHandler.getClipboard(),
                    new com.google.gson.reflect.TypeToken<java.util.Map<String, String>>() {}.getType());
            if (m != null) { HubMusic.sources.putAll(m); HubMusic.save(); }
        } catch (Exception ignored) { /* keine Disc-Liste in der Zwischenablage */ }
    }

    private void renderProfiles(GuiGraphics g, int mx, int my) {
        smallBtn(g, x + 350, y + 53, 90, "Speichern", mx, my);
        List<String> names = HubProfiles.names();
        if (names.isEmpty()) g.drawString(font, "Noch keine Profile. Name eingeben und speichern.", x + 142, y + 90, 0xFF8A93A8, false);
        for (int i = 0; i < names.size() && i < 8; i++) {
            int ry = y + 84 + i * 18;
            boolean sel = names.get(i).equals(profileSel);
            if (sel || in(mx, my, x + 136, ry, w - SIDE - 24, 16)) g.fill(x + 136, ry, x + w - 14, ry + 16, sel ? 0x55FFFFFF : 0x22FFFFFF);
            g.drawString(font, names.get(i), x + 144, ry + 4, 0xFFFFFFFF, false);
        }
        if (profileSel != null) {
            smallBtn(g, x + 142, y + h - 40, 90, "Laden", mx, my);
            smallBtn(g, x + 240, y + h - 40, 90, "Löschen", mx, my);
        }
        g.drawString(font, profileMsg.isEmpty() ? "Profil = Design + Einstellungen + Ein/Aus aller Mods" : profileMsg, x + 142, y + h - 16,
                profileMsg.isEmpty() ? 0xFF8A93A8 : 0xFF6BE675, false);
    }

    private int noteRows() { return Math.max(1, (h - 84 - 30) / 14); }

    private void renderNotes(GuiGraphics g, int mx, int my) {
        smallBtn(g, x + w - 16 - 100, y + 53, 100, "+ Koordinaten", mx, my);
        List<String> notes = HubNotes.notes;
        if (notes.isEmpty()) g.drawString(font, "Keine Notizen. Schreibe etwas oder speichere deine Koordinaten.", x + 142, y + 90, 0xFF8A93A8, false);
        for (int i = 0; i < noteRows() && i + notesScroll < notes.size(); i++) {
            int ry = y + 84 + i * 14;
            if (in(mx, my, x + 136, ry, w - SIDE - 24, 13)) g.fill(x + 136, ry, x + w - 14, ry + 13, 0x33FFFFFF);
            g.drawString(font, trim(notes.get(i + notesScroll), 60), x + 144, ry + 3, 0xFFFFFFFF, false);
            g.drawString(font, "x", x + w - 24, ry + 3, in(mx, my, x + w - 28, ry, 14, 13) ? 0xFFFF6B7A : 0xFF8A93A8, false);
        }
        g.drawString(font, "Klick = kopieren, x = löschen, Mausrad = scrollen", x + 142, y + h - 16, 0xFF8A93A8, false);
    }

    // ------------------------------------------------------------------ Schnellbefehle
    private int cmdRows() { return Math.max(1, (h - 84 - 30) / 14); }

    private void renderCommands(GuiGraphics g, int mx, int my) {
        smallBtn(g, x + w - 16 - 100, y + 53, 100, "+ Hinzufügen", mx, my);
        List<String> l = HubCommands.list;
        if (l.isEmpty()) g.drawString(font, "Noch leer. Beispiel: /home oder /ah", x + 142, y + 90, 0xFF8A93A8, false);
        for (int i = 0; i < cmdRows() && i + cmdScroll < l.size(); i++) {
            int ry = y + 84 + i * 14;
            if (in(mx, my, x + 136, ry, w - SIDE - 24, 13)) g.fill(x + 136, ry, x + w - 14, ry + 13, 0x33FFFFFF);
            g.drawString(font, trim(l.get(i + cmdScroll), 60), x + 144, ry + 3, 0xFFFFFFFF, false);
            g.drawString(font, "x", x + w - 24, ry + 3, in(mx, my, x + w - 28, ry, 14, 13) ? 0xFFFF6B7A : 0xFF8A93A8, false);
        }
        g.drawString(font, "Klick = ausführen (mit / als Befehl, sonst als Chat)", x + 142, y + h - 16, 0xFF8A93A8, false);
    }

    private void addCmdFromBox() {
        if (cmdBox != null && !cmdBox.getValue().isBlank()) { HubCommands.add(cmdBox.getValue()); cmdBox.setValue(""); cmdScroll = 0; }
    }

    // ------------------------------------------------------------------ Adventskalender
    private int[] advCell(int i) {
        int gap = 6, cw = (w - SIDE - 32 - 5 * gap) / 6;
        int ch = Math.max(30, Math.min(52, (h - 76 - 34 - 3 * gap) / 4));
        return new int[]{x + SIDE + 16 + (i % 6) * (cw + gap), y + 76 + (i / 6) * (ch + gap), cw, ch};
    }
    private int[] advPopup() { int pw = 250, ph = 130; return new int[]{x + SIDE + (w - SIDE - pw) / 2, y + 90, pw, ph}; }

    private void renderAdvent(GuiGraphics g, int mx, int my) {
        var today = HubAdvent.today();
        g.drawString(font, "Adventskalender " + today.getYear() + "   Heute: " + today.getDayOfMonth() + "." + today.getMonthValue() + ".",
                x + SIDE + 16, y + 48, 0xFFFFFFFF, true);
        String cd = HubAdvent.countdown();
        if (!cd.isEmpty()) g.drawString(font, cd, x + SIDE + 16, y + 60, 0xFFFFD27A, false);
        float pulse = 0.5f + 0.5f * (float) Math.sin(System.nanoTime() / 3.0e8);
        for (int i = 0; i < 24; i++) {
            int d = i + 1; int[] r = advCell(i);
            boolean open = HubAdvent.isOpen(d), can = HubAdvent.canOpen(d), hov = in(mx, my, r[0], r[1], r[2], r[3]);
            int fill = open ? 0x5538A65A : can ? (((int) (0x40 + 0x30 * pulse)) << 24) | 0xFFD27A : 0x44000000;
            g.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], fill);
            if (hov && (can || open)) g.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], 0x22FFFFFF);
            border(g, r[0], r[1], r[0] + r[2], r[1] + r[3], open ? 0xFF6BE675 : can ? 0xFFFFD27A : 0xFF55607A);
            if (open) {
                g.renderItem(new ItemStack(HubAdvent.icon(HubAdvent.gift(d))), r[0] + r[2] / 2 - 8, r[1] + 4);
                g.drawCenteredString(font, String.valueOf(d), r[0] + r[2] / 2, r[1] + r[3] - 12, 0xFFFFFFFF);
            } else {
                g.drawCenteredString(font, String.valueOf(d), r[0] + r[2] / 2, r[1] + r[3] / 2 - 8, can ? 0xFFFFFFFF : 0xFF8A93A8);
                g.drawCenteredString(font, can ? "Öffnen" : "gesperrt", r[0] + r[2] / 2, r[1] + r[3] / 2 + 3, can ? 0xFFFFD27A : 0xFF6B7488);
            }
        }
        g.drawString(font, "Geschenke löst du beim Server-Team ein (Kopieren-Knopf).", x + SIDE + 16, y + h - 16, 0xFF8A93A8, false);
        if (advSel > 0) {
            int[] p = advPopup(); var gift = HubAdvent.gift(advSel);
            g.fill(p[0], p[1], p[0] + p[2], p[1] + p[3], 0xEE101018); border(g, p[0], p[1], p[0] + p[2], p[1] + p[3], 0xFFFFD27A);
            g.renderItem(new ItemStack(HubAdvent.icon(gift)), p[0] + 12, p[1] + 12);
            g.drawString(font, "Türchen " + advSel, p[0] + 38, p[1] + 12, 0xFFFFD27A, true);
            int col = gift.type().equals("Geld") ? 0xFFFFD27A : gift.type().equals("Item") ? 0xFF7FD8FF : 0xFFFF9BE8;
            g.drawString(font, gift.type() + ":", p[0] + 12, p[1] + 44, col, true);
            g.drawString(font, trim(gift.text(), 36), p[0] + 12, p[1] + 58, 0xFFFFFFFF, false);
            smallBtn(g, p[0] + 10, p[1] + p[3] - 30, 150, "Zum Einlösen kopieren", mx, my);
            smallBtn(g, p[0] + 170, p[1] + p[3] - 30, 70, "Schließen", mx, my);
        }
    }

    private void smallBtn(GuiGraphics g, int bx, int by, int bw, String text, int mx, int my) {
        g.fill(bx, by, bx + bw, by + 20, in(mx, my, bx, by, bw, 20) ? 0x66FFFFFF : 0x66000000);
        border(g, bx, by, bx + bw, by + 20, 0xFF55607A);
        g.drawCenteredString(font, text, bx + bw / 2, by + 6, 0xFFFFFFFF);
    }

    private void saveProfileFromBox() {
        String n = nameBox == null ? "" : nameBox.getValue().trim();
        if (n.isEmpty()) return;
        HubProfiles.saveCurrent(n); profileSel = n; profileMsg = "Profil \"" + n + "\" gespeichert";
    }

    private void addNoteFromBox() {
        if (noteBox != null && !noteBox.getValue().isBlank()) { HubNotes.add(noteBox.getValue()); noteBox.setValue(""); notesScroll = 0; }
    }

    private void renderUsers(GuiGraphics g) {
        String me = Minecraft.getInstance().getUser().getName();
        int ly = y + 56;
        g.drawString(font, me + " (du)", x + 142, ly, 0xFF6BE675, false);
        for (String u : HubRemote.users) {
            if (u.equalsIgnoreCase(me)) continue;
            ly += 14;
            if (ly > y + h - 40) break;
            g.drawString(font, u, x + 142, ly, 0xFFFFFFFF, false);
        }
        g.drawString(font, "Liste kommt aus users.json im GitHub-Repo.", x + 142, y + h - 16, 0xFF8A93A8, false);
    }

    // ================================================================== Eingabe
    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        double mx = e.x(), my = e.y();
        int btn = e.button();
        if (in(mx, my, x + w - 30, y + 10, 20, 20)) { onClose(); return true; }
        // Kategorien
        for (int i = 0; i < CATS.length; i++) {
            if (in(mx, my, x + 8, y + 52 + i * 26, 110, 22)) { category = CATS[i]; if (tab != Tab.MODS) { tab = Tab.MODS; editingDisc = -1; rebuildTabWidgets(); } return true; }
        }
        // Tabs
        int tx = x + SIDE + 16;
        for (Tab tb : Tab.values()) {
            int tw = font.width(tb.label);
            if (in(mx, my, tx - 4, y + 10, tw + 8, 22)) { tab = tb; editingDisc = -1; rebuildTabWidgets(); return true; }
            tx += tw + 16;
        }
        if (tab == Tab.MODS) {
            List<ModRegistry.Entry> vis = visibleMods();
            for (int i = 0; i < vis.size() && i < 8; i++) {
                int[] r = tile(i);
                if (in(mx, my, r[0], r[1], r[2], r[3])) {
                    ModRegistry.Entry m = vis.get(i);
                    if (!m.installed()) return true;
                    if (btn == 1 || (btn == 0 && m.actionOnly)) m.openSettings(this);
                    else if (btn == 0) m.setEnabled(!m.isEnabled());
                    return true;
                }
            }
        } else if (tab == Tab.DESIGN) {
            if (in(mx, my, x + 142, y + 252, 200, 20)) { draggingAlpha = true; setAlpha(mx); return true; }
            for (int i = 0; i < PRESETS.length; i++) {
                if (in(mx, my, x + 142 + i * 62, y + 202, 54, 30)) {
                    HubTheme.I.colorLeft = PRESETS[i][0]; HubTheme.I.colorRight = PRESETS[i][1]; HubTheme.I.accent = PRESETS[i][2];
                    HubTheme.save(); rebuildTabWidgets(); return true;
                }
            }
        } else if (tab == Tab.PROFILE) {
            if (in(mx, my, x + 350, y + 53, 90, 20)) { saveProfileFromBox(); return true; }
            List<String> names = HubProfiles.names();
            for (int i = 0; i < names.size() && i < 8; i++)
                if (in(mx, my, x + 136, y + 84 + i * 18, w - SIDE - 24, 16)) { profileSel = names.get(i); profileMsg = ""; return true; }
            if (profileSel != null && in(mx, my, x + 142, y + h - 40, 90, 20)) { profileMsg = HubProfiles.apply(profileSel) ? "Profil geladen" : "Profil konnte nicht geladen werden"; rebuildTabWidgets(); return true; }
            if (profileSel != null && in(mx, my, x + 240, y + h - 40, 90, 20)) { HubProfiles.delete(profileSel); profileSel = null; profileMsg = "Profil gelöscht"; return true; }
        } else if (tab == Tab.NOTES) {
            if (in(mx, my, x + w - 16 - 100, y + 53, 100, 20)) { HubNotes.addCoords(); notesScroll = 0; return true; }
            for (int i = 0; i < noteRows() && i + notesScroll < HubNotes.notes.size(); i++) {
                int ry = y + 84 + i * 14;
                if (in(mx, my, x + w - 28, ry, 14, 13)) { HubNotes.remove(i + notesScroll); return true; }
                if (in(mx, my, x + 136, ry, w - SIDE - 24, 13)) { Minecraft.getInstance().keyboardHandler.setClipboard(HubNotes.notes.get(i + notesScroll)); return true; }
            }
        } else if (tab == Tab.BEFEHLE) {
            if (in(mx, my, x + w - 16 - 100, y + 53, 100, 20)) { addCmdFromBox(); return true; }
            for (int i = 0; i < cmdRows() && i + cmdScroll < HubCommands.list.size(); i++) {
                int ry = y + 84 + i * 14;
                if (in(mx, my, x + w - 28, ry, 14, 13)) { HubCommands.remove(i + cmdScroll); return true; }
                if (in(mx, my, x + 136, ry, w - SIDE - 24, 13)) { HubCommands.run(HubCommands.list.get(i + cmdScroll)); return true; }
            }
        } else if (tab == Tab.ADVENT) {
            if (advSel > 0) {
                int[] p = advPopup(); var gift = HubAdvent.gift(advSel);
                if (in(mx, my, p[0] + 10, p[1] + p[3] - 30, 150, 20)) {
                    Minecraft.getInstance().keyboardHandler.setClipboard("[Adventskalender " + HubAdvent.today().getYear() + "] "
                            + Minecraft.getInstance().getUser().getName() + " - Türchen " + advSel + ": " + gift.type() + " " + gift.text());
                    return true;
                }
                advSel = 0; // Schließen oder Klick daneben
                return true;
            }
            for (int i = 0; i < 24; i++) {
                int[] r = advCell(i);
                if (in(mx, my, r[0], r[1], r[2], r[3])) {
                    int d = i + 1;
                    if (HubAdvent.isOpen(d)) advSel = d;
                    else if (HubAdvent.canOpen(d)) { HubAdvent.open(d); advSel = d; }
                    return true;
                }
            }
        } else if (tab == Tab.MUSIK) {
            if (editingDisc < 0) {
                if (in(mx, my, x + w - 214, y + h - 32, 96, 20)) { shareClick(false); return true; }
                if (in(mx, my, x + w - 112, y + h - 32, 96, 20)) { shareClick(true); return true; }
            }
            for (int i = 0; i < musicRows() && i + musicScroll < HubMusic.DISCS.length; i++) {
                if (in(mx, my, x + 136, y + 66 + i * 16, w - 150, 15)) { editingDisc = i + musicScroll; rebuildTabWidgets(); return true; }
            }
        }
        return super.mouseClicked(e, dbl);
    }

    private void setAlpha(double mx) {
        double f = Math.max(0, Math.min(1, (mx - (x + 142)) / 200.0));
        HubTheme.I.panelAlpha = 100 + (int) Math.round(f * 155);
        HubTheme.save();
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (draggingAlpha) { setAlpha(e.x()); return true; }
        return super.mouseDragged(e, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) { draggingAlpha = false; return super.mouseReleased(e); }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (tab == Tab.MUSIK) {
            musicScroll = Math.max(0, Math.min(HubMusic.DISCS.length - musicRows(), musicScroll - (int) Math.signum(sy)));
            return true;
        }
        if (tab == Tab.NOTES) {
            notesScroll = Math.max(0, Math.min(Math.max(0, HubNotes.notes.size() - noteRows()), notesScroll - (int) Math.signum(sy)));
            return true;
        }
        if (tab == Tab.BEFEHLE) {
            cmdScroll = Math.max(0, Math.min(Math.max(0, HubCommands.list.size() - cmdRows()), cmdScroll - (int) Math.signum(sy)));
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override
    public boolean keyPressed(KeyEvent ev) {
        if (tab == Tab.MUSIK && discBox != null && ev.key() == 257 /* Enter */) {
            String v = discBox.getValue().trim();
            if (v.isEmpty()) HubMusic.sources.remove(HubMusic.DISCS[editingDisc]); else HubMusic.sources.put(HubMusic.DISCS[editingDisc], v);
            HubMusic.save();
            editingDisc = -1; rebuildTabWidgets();
            return true;
        }
        if (ev.key() == 257) {
            if (tab == Tab.PROFILE && nameBox != null && nameBox.isFocused()) { saveProfileFromBox(); return true; }
            if (tab == Tab.NOTES && noteBox != null && noteBox.isFocused()) { addNoteFromBox(); return true; }
            if (tab == Tab.BEFEHLE && cmdBox != null && cmdBox.isFocused()) { addCmdFromBox(); return true; }
        }
        return super.keyPressed(ev);
    }

    @Override public void onClose() { minecraft.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }

    // ================================================================== Helfer
    private static boolean in(double mx, double my, int rx, int ry, int rw, int rh) { return mx >= rx && mx < rx + rw && my >= ry && my < ry + rh; }
    private static String trim(String s, int n) { return s.length() <= n ? s : s.substring(0, n - 1) + "…"; }
    private static void border(GuiGraphics g, int x1, int y1, int x2, int y2, int c) {
        g.fill(x1, y1, x2, y1 + 1, c); g.fill(x1, y2 - 1, x2, y2, c);
        g.fill(x1, y1, x1 + 1, y2, c); g.fill(x2 - 1, y1, x2, y2, c);
    }
    private static void hGradient(GuiGraphics g, int x1, int y1, int x2, int y2, int cl, int cr) {
        int wd = x2 - x1;
        for (int px = 0; px < wd; px += 4) {
            float t = (float) px / Math.max(1, wd);
            int a = (int) (((cl >>> 24) & 255) * (1 - t) + ((cr >>> 24) & 255) * t);
            g.fill(x1 + px, y1, Math.min(x2, x1 + px + 4), y2, (a << 24) | HubTheme.lerp(cl & 0xFFFFFF, cr & 0xFFFFFF, t));
        }
    }
}
