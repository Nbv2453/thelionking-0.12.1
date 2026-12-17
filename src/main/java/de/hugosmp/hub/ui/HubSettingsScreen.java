package de.hugosmp.hub.ui;

import com.mojang.blaze3d.platform.InputConstants;
import de.hugosmp.hub.HubTheme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Einheitliche, hübsche Einstellungsseite für alle Mods (gleiches Design wie das Hub-Menü). */
public class HubSettingsScreen extends Screen {
    private static final int CTRL_W = 200, HEADER_H = 48, FOOTER_H = 28;

    private final Screen parent;
    private final String heading;
    private final List<Row> rows = new ArrayList<>();
    private int x, y, w, h, ROW_H = 34;
    private Row dragging;

    public HubSettingsScreen(String heading, Screen parent, Row... rows) {
        super(Component.literal(heading));
        this.heading = heading; this.parent = parent;
        this.rows.addAll(List.of(rows));
    }

    @Override
    protected void init() {
        ROW_H = Math.max(24, Math.min(34, (height - 30 - HEADER_H - FOOTER_H - 8) / Math.max(1, rows.size())));
        w = Math.min(width - 40, 480);
        h = HEADER_H + rows.size() * ROW_H + FOOTER_H + 8;
        x = (width - w) / 2; y = (height - h) / 2;
        for (int i = 0; i < rows.size(); i++) {
            EditBox box = rows.get(i).widget(font);
            if (box != null) {
                box.setPosition(x + w - CTRL_W - 20, y + HEADER_H + i * ROW_H + (ROW_H - 20) / 2);
                box.setWidth(CTRL_W); box.setHeight(20);
                addRenderableWidget(box);
            }
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        HubTheme t = HubTheme.I;
        g.fill(0, 0, width, height, 0x88000000);
        hGradient(g, x, y, x + w, y + h, HubTheme.argb(t.colorLeft, t.panelAlpha), HubTheme.argb(t.colorRight, t.panelAlpha));
        border(g, x, y, x + w, y + h, 0xFF7C8AA5);

        // Kopfzeile: Zurück, Titel, Schließen
        box(g, x + 12, y + 10, 28, 28, in(mx, my, x + 12, y + 10, 28, 28));
        g.drawCenteredString(font, "<", x + 26, y + 20, 0xFFFFFFFF);
        g.drawString(font, heading, x + 52, y + 20, 0xFFFFFFFF, true);
        box(g, x + w - 40, y + 10, 28, 28, in(mx, my, x + w - 40, y + 10, 28, 28));
        g.drawCenteredString(font, "x", x + w - 26, y + 20, 0xFFFFFFFF);
        g.fill(x + 1, y + HEADER_H - 1, x + w - 1, y + HEADER_H, 0x55FFFFFF);

        for (int i = 0; i < rows.size(); i++) {
            int ry = y + HEADER_H + i * ROW_H;
            g.drawString(font, rows.get(i).label, x + 20, ry + ROW_H / 2 - 4, 0xFFFFFFFF, false);
            rows.get(i).render(g, font, x + w - CTRL_W - 20, ry + (ROW_H - 20) / 2, CTRL_W, 20, mx, my);
        }
        g.fill(x + 1, y + h - FOOTER_H, x + w - 1, y + h - FOOTER_H + 1, 0x55FFFFFF);
        g.drawString(font, "Änderungen werden direkt übernommen", x + 20, y + h - 18, 0xFF9AA4B8, false);
        super.render(g, mx, my, dt);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        double mx = e.x(), my = e.y();
        if (in(mx, my, x + 12, y + 10, 28, 28)) { onClose(); return true; }
        if (in(mx, my, x + w - 40, y + 10, 28, 28)) { minecraft.setScreen(null); return true; }
        for (int i = 0; i < rows.size(); i++) {
            int cx = x + w - CTRL_W - 20, cy = y + HEADER_H + i * ROW_H + (ROW_H - 20) / 2;
            if (in(mx, my, cx, cy, CTRL_W, 20) && rows.get(i).click(mx, my, e.button(), cx, CTRL_W)) {
                if (rows.get(i) instanceof SliderRow) dragging = rows.get(i);
                return true;
            }
        }
        return super.mouseClicked(e, dbl);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (dragging != null) { dragging.drag(e.x(), x + w - CTRL_W - 20, CTRL_W); return true; }
        return super.mouseDragged(e, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) { dragging = null; return super.mouseReleased(e); }

    @Override
    public boolean keyPressed(KeyEvent ev) {
        for (Row r : rows) if (r.listening() && r.key(ev.key())) return true;
        return super.keyPressed(ev);
    }

    @Override public void onClose() { minecraft.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }

    // ------------------------------------------------------------------ Zeilentypen
    public abstract static class Row {
        final String label;
        Row(String label) { this.label = label; }
        EditBox widget(Font f) { return null; }
        abstract void render(GuiGraphics g, Font f, int cx, int cy, int cw, int ch, int mx, int my);
        boolean click(double mx, double my, int btn, int cx, int cw) { return false; }
        void drag(double mx, int cx, int cw) {}
        boolean listening() { return false; }
        boolean key(int code) { return false; }
    }

    public static class ToggleRow extends Row {
        private final Supplier<Boolean> get; private final Consumer<Boolean> set;
        public ToggleRow(String l, Supplier<Boolean> get, Consumer<Boolean> set) { super(l); this.get = get; this.set = set; }
        void render(GuiGraphics g, Font f, int cx, int cy, int cw, int ch, int mx, int my) {
            boolean on = get.get();
            int tx = cx + cw - 50;
            g.drawString(f, on ? "AN" : "AUS", tx - 28, cy + 6, on ? 0xFF6BE675 : 0xFFFF6B7A, false);
            g.fill(tx, cy + 1, tx + 50, cy + 19, on ? 0xFF2E9E4F : 0xFFD9505F);
            int kx = on ? tx + 32 : tx + 2;
            g.fill(kx, cy + 3, kx + 16, cy + 17, 0xFFFFFFFF);
        }
        boolean click(double mx, double my, int btn, int cx, int cw) { set.accept(!get.get()); return true; }
    }

    public static class TextRow extends Row {
        private final Supplier<String> get; private final Consumer<String> set; private final int max;
        private EditBox box;
        public TextRow(String l, Supplier<String> get, Consumer<String> set, int max) { super(l); this.get = get; this.set = set; this.max = max; }
        EditBox widget(Font f) {
            box = new EditBox(f, 0, 0, CTRL_W, 20, Component.literal(label));
            box.setMaxLength(max); box.setValue(get.get()); box.setResponder(set);
            return box;
        }
        void render(GuiGraphics g, Font f, int cx, int cy, int cw, int ch, int mx, int my) { /* EditBox zeichnet sich selbst */ }
    }

    public static class SliderRow extends Row {
        private final double min, max, step; private final boolean decimal;
        private final Supplier<? extends Number> get; private final Consumer<Double> set;
        public SliderRow(String l, double min, double max, double step, Supplier<? extends Number> get, Consumer<Double> set, boolean decimal) {
            super(l); this.min = min; this.max = max; this.step = step; this.get = get; this.set = set; this.decimal = decimal;
        }
        void render(GuiGraphics g, Font f, int cx, int cy, int cw, int ch, int mx, int my) {
            double v = Math.max(min, Math.min(max, get.get().doubleValue()));
            float t = (float) ((v - min) / (max - min));
            g.fill(cx, cy, cx + cw, cy + ch, 0x66000000);
            g.fill(cx, cy, cx + (int) (cw * t), cy + ch, HubTheme.argb(HubTheme.I.accent, 150));
            g.fill(cx + (int) ((cw - 4) * t), cy, cx + (int) ((cw - 4) * t) + 4, cy + ch, 0xFFFFFFFF);
            g.drawCenteredString(f, decimal ? String.format("%.1f", v) : String.valueOf((int) Math.round(v)), cx + cw / 2, cy + 6, 0xFFFFFFFF);
        }
        boolean click(double mx, double my, int btn, int cx, int cw) { drag(mx, cx, cw); return true; }
        void drag(double mx, int cx, int cw) {
            double t = Math.max(0, Math.min(1, (mx - cx) / cw));
            double v = min + t * (max - min);
            v = Math.round(v / step) * step;
            v = Math.max(min, Math.min(max, decimal ? Math.round(v * 10) / 10.0 : Math.rint(v)));
            set.accept(v);
        }
    }

    public static class CycleRow extends Row {
        private final Supplier<Object> get; private final Consumer<Object> set; private final Object[] options;
        public CycleRow(String l, Supplier<Object> get, Consumer<Object> set, Object[] options) { super(l); this.get = get; this.set = set; this.options = options; }
        void render(GuiGraphics g, Font f, int cx, int cy, int cw, int ch, int mx, int my) {
            g.fill(cx, cy, cx + cw, cy + ch, in(mx, my, cx, cy, cw, ch) ? 0x66FFFFFF : 0x66000000);
            border(g, cx, cy, cx + cw, cy + ch, 0xFF55607A);
            Object v = get.get();
            g.drawCenteredString(f, v == null ? "?" : v.toString(), cx + cw / 2, cy + 6, 0xFFFFFFFF);
        }
        boolean click(double mx, double my, int btn, int cx, int cw) {
            if (options.length == 0) return true;
            int idx = 0; Object cur = get.get();
            for (int i = 0; i < options.length; i++) if (options[i].equals(cur)) idx = i;
            idx = (idx + (btn == 1 ? options.length - 1 : 1)) % options.length;
            set.accept(options[idx]); return true;
        }
    }

    public static class KeyRow extends Row {
        private final Supplier<Integer> get; private final Consumer<Integer> set; private boolean listening;
        public KeyRow(String l, Supplier<Integer> get, Consumer<Integer> set) { super(l); this.get = get; this.set = set; }
        void render(GuiGraphics g, Font f, int cx, int cy, int cw, int ch, int mx, int my) {
            g.fill(cx, cy, cx + cw, cy + ch, listening ? HubTheme.argb(HubTheme.I.accent, 120) : (in(mx, my, cx, cy, cw, ch) ? 0x66FFFFFF : 0x66000000));
            border(g, cx, cy, cx + cw, cy + ch, listening ? HubTheme.argb(HubTheme.I.accent, 255) : 0xFF55607A);
            String name;
            try { name = InputConstants.Type.KEYSYM.getOrCreate(get.get()).getDisplayName().getString(); } catch (Throwable t) { name = "Taste " + get.get(); }
            g.drawCenteredString(f, listening ? "> Taste drücken <" : name, cx + cw / 2, cy + 6, 0xFFFFFFFF);
        }
        boolean click(double mx, double my, int btn, int cx, int cw) { listening = true; return true; }
        boolean listening() { return listening; }
        boolean key(int code) { if (code != 256 /* ESC */) set.accept(code); listening = false; return true; }
    }

    public static class ButtonRow extends Row {
        private final String text; private final Runnable action;
        public ButtonRow(String l, String text, Runnable action) { super(l); this.text = text; this.action = action; }
        void render(GuiGraphics g, Font f, int cx, int cy, int cw, int ch, int mx, int my) {
            g.fill(cx, cy, cx + cw, cy + ch, in(mx, my, cx, cy, cw, ch) ? 0x66FFFFFF : 0x66000000);
            border(g, cx, cy, cx + cw, cy + ch, 0xFF55607A);
            g.drawCenteredString(f, text, cx + cw / 2, cy + 6, 0xFFFFFFFF);
        }
        boolean click(double mx, double my, int btn, int cx, int cw) { action.run(); return true; }
    }

    // ------------------------------------------------------------------ Zeichen-Helfer
    static boolean in(double mx, double my, int rx, int ry, int rw, int rh) {
        return mx >= rx && mx < rx + rw && my >= ry && my < ry + rh;
    }
    static void border(GuiGraphics g, int x1, int y1, int x2, int y2, int c) {
        g.fill(x1, y1, x2, y1 + 1, c); g.fill(x1, y2 - 1, x2, y2, c);
        g.fill(x1, y1, x1 + 1, y2, c); g.fill(x2 - 1, y1, x2, y2, c);
    }
    private static void box(GuiGraphics g, int x1, int y1, int w, int h, boolean hov) {
        g.fill(x1, y1, x1 + w, y1 + h, hov ? 0x66FFFFFF : 0x55000000);
        border(g, x1, y1, x1 + w, y1 + h, 0xFF7C8AA5);
    }
    static void hGradient(GuiGraphics g, int x1, int y1, int x2, int y2, int cl, int cr) {
        int wd = x2 - x1;
        for (int px = 0; px < wd; px += 4) {
            float t = (float) px / Math.max(1, wd);
            int a = (int) (((cl >>> 24) & 255) * (1 - t) + ((cr >>> 24) & 255) * t);
            g.fill(x1 + px, y1, Math.min(x2, x1 + px + 4), y2, (a << 24) | HubTheme.lerp(cl & 0xFFFFFF, cr & 0xFFFFFF, t));
        }
    }
}
