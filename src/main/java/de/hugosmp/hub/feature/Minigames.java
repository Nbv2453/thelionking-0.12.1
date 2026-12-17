package de.hugosmp.hub.feature;

import de.hugosmp.hub.HubTheme;
import de.hugosmp.hub.ui.HubSettingsScreen;
import de.hugosmp.hub.ui.HubSettingsScreen.ButtonRow;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.Random;

/** Minispiele: Schere-Stein-Papier, Tetris und Snake. */
public class Minigames {
    static int tetrisBest = 0, snakeBest = 0;

    /** Auswahlmenü (Rechts-/Linksklick auf die Kachel im Hub). */
    public static Screen picker(Screen parent) {
        Screen[] self = {null};
        self[0] = new HubSettingsScreen("Minispiele", parent,
                new ButtonRow("Schere Stein Papier", "Spielen", () -> Minecraft.getInstance().setScreen(new RpsScreen(self[0]))),
                new ButtonRow("Tetris", "Spielen", () -> Minecraft.getInstance().setScreen(new TetrisScreen(self[0]))),
                new ButtonRow("Snake", "Spielen", () -> Minecraft.getInstance().setScreen(new SnakeScreen(self[0]))));
        return self[0];
    }

    private static void border(GuiGraphics g, int x1, int y1, int x2, int y2, int c) {
        g.fill(x1, y1, x2, y1 + 1, c); g.fill(x1, y2 - 1, x2, y2, c);
        g.fill(x1, y1, x1 + 1, y2, c); g.fill(x2 - 1, y1, x2, y2, c);
    }
    private static void panel(GuiGraphics g, int x, int y, int w, int h) {
        HubTheme t = HubTheme.I;
        g.fill(0, 0, g.guiWidth(), g.guiHeight(), 0x88000000);
        for (int px = 0; px < w; px += 4) {
            float f = (float) px / w;
            g.fill(x + px, y, Math.min(x + w, x + px + 4), y + h, (t.panelAlpha << 24) | HubTheme.lerp(t.colorLeft, t.colorRight, f));
        }
        border(g, x, y, x + w, y + h, 0xFF7C8AA5);
    }

    // ================================================================== Schere Stein Papier
    static class RpsScreen extends Screen {
        private static final String[] NAMES = {"Schere", "Stein", "Papier"};
        private final Screen parent; private final Random rnd = new Random();
        private int wins, losses, draws, mine = -1, theirs = -1;
        private int px, py, pw = 300, ph = 190;

        RpsScreen(Screen parent) { super(Component.literal("Schere Stein Papier")); this.parent = parent; }
        @Override protected void init() { px = (width - pw) / 2; py = (height - ph) / 2; }

        @Override public void render(GuiGraphics g, int mx, int my, float dt) {
            panel(g, px, py, pw, ph);
            g.drawCenteredString(font, "Schere Stein Papier", px + pw / 2, py + 12, 0xFFFFFFFF);
            for (int i = 0; i < 3; i++) {
                int bx = px + 20 + i * 90, by = py + 40;
                boolean hov = mx >= bx && mx < bx + 80 && my >= by && my < by + 40;
                g.fill(bx, by, bx + 80, by + 40, hov ? 0x66FFFFFF : 0x55000000);
                border(g, bx, by, bx + 80, by + 40, 0xFF7C8AA5);
                g.drawCenteredString(font, NAMES[i], bx + 40, by + 16, 0xFFFFFFFF);
            }
            if (mine >= 0) {
                g.drawCenteredString(font, "Du: " + NAMES[mine] + "   Gegner: " + NAMES[theirs], px + pw / 2, py + 100, 0xFFFFFFFF);
                int r = (mine - theirs + 3) % 3; // 0 = Unentschieden, 1 = Sieg, 2 = Niederlage
                g.drawCenteredString(font, r == 0 ? "Unentschieden" : r == 1 ? "Gewonnen!" : "Verloren", px + pw / 2, py + 116,
                        r == 0 ? 0xFFFFD27A : r == 1 ? 0xFF6BE675 : 0xFFFF6B7A);
            } else g.drawCenteredString(font, "Wähle deine Hand", px + pw / 2, py + 108, 0xFFB8C0D0);
            g.drawCenteredString(font, "Siege " + wins + "   Niederlagen " + losses + "   Unentschieden " + draws, px + pw / 2, py + 150, 0xFFFFFFFF);
            g.drawCenteredString(font, "Esc = zurück", px + pw / 2, py + 170, 0xFF9AA4B8);
        }

        @Override public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
            for (int i = 0; i < 3; i++) {
                int bx = px + 20 + i * 90, by = py + 40;
                if (e.x() >= bx && e.x() < bx + 80 && e.y() >= by && e.y() < by + 40) {
                    mine = i; theirs = rnd.nextInt(3);
                    int r = (mine - theirs + 3) % 3;
                    if (r == 0) draws++; else if (r == 1) wins++; else losses++;
                    return true;
                }
            }
            return super.mouseClicked(e, dbl);
        }
        @Override public void onClose() { minecraft.setScreen(parent); }
        @Override public boolean isPauseScreen() { return false; }
    }

    // ================================================================== Tetris
    static class TetrisScreen extends Screen {
        private static final int W = 10, H = 20;
        private static final int[][][] SHAPES = {
                {{-1, 0}, {0, 0}, {1, 0}, {2, 0}},   // I
                {{0, 0}, {1, 0}, {0, 1}, {1, 1}},    // O
                {{-1, 0}, {0, 0}, {1, 0}, {0, 1}},   // T
                {{0, 0}, {1, 0}, {-1, 1}, {0, 1}},   // S
                {{-1, 0}, {0, 0}, {0, 1}, {1, 1}},   // Z
                {{-1, 0}, {0, 0}, {1, 0}, {-1, 1}},  // J
                {{-1, 0}, {0, 0}, {1, 0}, {1, 1}}};  // L
        private static final int[] COLORS = {0xFF4DD0E1, 0xFFFFD54F, 0xFFBA68C8, 0xFF81C784, 0xFFE57373, 0xFF64B5F6, 0xFFFFB74D};

        private final Screen parent; private final Random rnd = new Random();
        private final int[][] board = new int[H][W];
        private int[][] cur; private int curType, nextType, px, py, score, lines;
        private boolean over; private long last = System.nanoTime(), acc;

        TetrisScreen(Screen parent) { super(Component.literal("Tetris")); this.parent = parent; reset(); }

        private void reset() {
            for (int[] r : board) java.util.Arrays.fill(r, 0);
            score = 0; lines = 0; over = false; nextType = rnd.nextInt(7); spawn();
        }
        private void spawn() {
            curType = nextType; nextType = rnd.nextInt(7);
            cur = new int[4][]; for (int i = 0; i < 4; i++) cur[i] = SHAPES[curType][i].clone();
            px = 4; py = 0;
            if (!fits(cur, px, py)) { over = true; tetrisBest = Math.max(tetrisBest, score); }
        }
        private boolean fits(int[][] c, int ox, int oy) {
            for (int[] k : c) {
                int x = ox + k[0], y = oy + k[1];
                if (x < 0 || x >= W || y >= H) return false;
                if (y >= 0 && board[y][x] != 0) return false;
            }
            return true;
        }
        private void rotate() {
            if (curType == 1) return;
            int[][] n = new int[4][2];
            for (int i = 0; i < 4; i++) { n[i][0] = -cur[i][1]; n[i][1] = cur[i][0]; }
            for (int kick : new int[]{0, -1, 1, -2, 2}) if (fits(n, px + kick, py)) { cur = n; px += kick; return; }
        }
        private void step() {
            if (fits(cur, px, py + 1)) { py++; return; }
            for (int[] k : cur) { int y = py + k[1]; if (y >= 0) board[y][px + k[0]] = curType + 1; }
            int cleared = 0;
            for (int y = H - 1; y >= 0; y--) {
                boolean full = true; for (int x = 0; x < W; x++) if (board[y][x] == 0) { full = false; break; }
                if (full) { for (int yy = y; yy > 0; yy--) board[yy] = board[yy - 1].clone(); board[0] = new int[W]; cleared++; y++; }
            }
            lines += cleared; score += new int[]{0, 100, 300, 500, 800}[cleared];
            spawn();
        }

        @Override public void render(GuiGraphics g, int mx, int my, float dt) {
            long now = System.nanoTime(); acc += now - last; last = now;
            long interval = Math.max(80, 650 - (lines / 10) * 60) * 1_000_000L;
            while (!over && acc >= interval) { acc -= interval; step(); }

            int cell = Math.max(6, Math.min(14, (height - 70) / H));
            int bw = cell * W, bh = cell * H, pw = bw + 150, ph = bh + 50;
            int x = (width - pw) / 2, y = (height - ph) / 2;
            panel(g, x, y, pw, ph);
            int bx = x + 15, by = y + 25;
            g.fill(bx, by, bx + bw, by + bh, 0xAA000000); border(g, bx - 1, by - 1, bx + bw + 1, by + bh + 1, 0xFF7C8AA5);
            g.drawString(font, "Tetris", x + 15, y + 9, 0xFFFFFFFF, true);
            for (int r = 0; r < H; r++) for (int c = 0; c < W; c++)
                if (board[r][c] != 0) cellAt(g, bx, by, cell, c, r, COLORS[board[r][c] - 1]);
            if (!over) for (int[] k : cur) cellAt(g, bx, by, cell, px + k[0], py + k[1], COLORS[curType]);

            int sx = bx + bw + 20;
            g.drawString(font, "Punkte: " + score, sx, by, 0xFFFFFFFF, false);
            g.drawString(font, "Linien: " + lines, sx, by + 14, 0xFFFFFFFF, false);
            g.drawString(font, "Best: " + tetrisBest, sx, by + 28, 0xFFB8C0D0, false);
            g.drawString(font, "Nächster:", sx, by + 50, 0xFFB8C0D0, false);
            for (int[] k : SHAPES[nextType]) cellAt(g, sx + 20, by + 70, 10, k[0] + 1, k[1], COLORS[nextType]);
            g.drawString(font, "← → bewegen", sx, by + 110, 0xFF9AA4B8, false);
            g.drawString(font, "↑ drehen", sx, by + 122, 0xFF9AA4B8, false);
            g.drawString(font, "↓ schneller", sx, by + 134, 0xFF9AA4B8, false);
            g.drawString(font, "Leertaste = fallen", sx, by + 146, 0xFF9AA4B8, false);
            if (over) {
                g.fill(bx, by + bh / 2 - 20, bx + bw, by + bh / 2 + 20, 0xCC000000);
                g.drawCenteredString(font, "Game Over", bx + bw / 2, by + bh / 2 - 12, 0xFFFF6B7A);
                g.drawCenteredString(font, "R = neu starten", bx + bw / 2, by + bh / 2 + 2, 0xFFFFFFFF);
            }
        }
        private void cellAt(GuiGraphics g, int bx, int by, int cell, int cx, int cy, int col) {
            if (cy < 0) return;
            g.fill(bx + cx * cell, by + cy * cell, bx + (cx + 1) * cell, by + (cy + 1) * cell, 0xFF000000);
            g.fill(bx + cx * cell + 1, by + cy * cell + 1, bx + (cx + 1) * cell - 1, by + (cy + 1) * cell - 1, col);
        }

        @Override public boolean keyPressed(KeyEvent ev) {
            int k = ev.key();
            if (k == 82) { reset(); return true; } // R
            if (over) return super.keyPressed(ev);
            if (k == 263 && fits(cur, px - 1, py)) px--;            // links
            else if (k == 262 && fits(cur, px + 1, py)) px++;       // rechts
            else if (k == 264) { step(); score += 1; }              // runter
            else if (k == 265) rotate();                            // drehen
            else if (k == 32) { while (fits(cur, px, py + 1)) { py++; score += 2; } step(); } // fallen lassen
            else return super.keyPressed(ev);
            return true;
        }
        @Override public void onClose() { minecraft.setScreen(parent); }
        @Override public boolean isPauseScreen() { return false; }
    }

    // ================================================================== Snake
    static class SnakeScreen extends Screen {
        private static final int W = 20, H = 15;
        private final Screen parent; private final Random rnd = new Random();
        private final java.util.ArrayDeque<int[]> body = new java.util.ArrayDeque<>();
        private int dx = 1, dy = 0, nextDx = 1, nextDy = 0, fx, fy, score;
        private boolean over; private long last = System.nanoTime(), acc;

        SnakeScreen(Screen parent) { super(Component.literal("Snake")); this.parent = parent; reset(); }

        private void reset() {
            body.clear(); body.add(new int[]{5, 7}); body.add(new int[]{4, 7}); body.add(new int[]{3, 7});
            dx = nextDx = 1; dy = nextDy = 0; score = 0; over = false; food();
        }
        private void food() {
            do { fx = rnd.nextInt(W); fy = rnd.nextInt(H); } while (onSnake(fx, fy));
        }
        private boolean onSnake(int x, int y) { for (int[] b : body) if (b[0] == x && b[1] == y) return true; return false; }
        private void step() {
            dx = nextDx; dy = nextDy;
            int[] head = body.peekFirst();
            int nx = head[0] + dx, ny = head[1] + dy;
            if (nx < 0 || ny < 0 || nx >= W || ny >= H || onSnake(nx, ny)) { over = true; snakeBest = Math.max(snakeBest, score); return; }
            body.addFirst(new int[]{nx, ny});
            if (nx == fx && ny == fy) { score++; food(); } else body.removeLast();
        }

        @Override public void render(GuiGraphics g, int mx, int my, float dt) {
            long now = System.nanoTime(); acc += now - last; last = now;
            long interval = Math.max(60, 140 - score * 3) * 1_000_000L;
            while (!over && acc >= interval) { acc -= interval; step(); }
            int cell = Math.max(8, Math.min(16, (height - 90) / H)), bw = cell * W, bh = cell * H;
            int pw = bw + 30, ph = bh + 60, x = (width - pw) / 2, y = (height - ph) / 2;
            panel(g, x, y, pw, ph);
            g.drawString(font, "Snake   Punkte: " + score + "   Best: " + snakeBest, x + 15, y + 10, 0xFFFFFFFF, true);
            int bx = x + 15, by = y + 28;
            g.fill(bx, by, bx + bw, by + bh, 0xAA000000); border(g, bx - 1, by - 1, bx + bw + 1, by + bh + 1, 0xFF7C8AA5);
            g.fill(bx + fx * cell + 1, by + fy * cell + 1, bx + (fx + 1) * cell - 1, by + (fy + 1) * cell - 1, 0xFFFF6B7A);
            boolean first = true;
            for (int[] b : body) {
                g.fill(bx + b[0] * cell + 1, by + b[1] * cell + 1, bx + (b[0] + 1) * cell - 1, by + (b[1] + 1) * cell - 1, first ? 0xFF6BE675 : 0xFF3FA65A);
                first = false;
            }
            g.drawString(font, "Pfeile / WASD   R = neu   Esc = zurück", x + 15, y + ph - 18, 0xFF9AA4B8, false);
            if (over) {
                g.fill(bx, by + bh / 2 - 20, bx + bw, by + bh / 2 + 20, 0xCC000000);
                g.drawCenteredString(font, "Game Over", bx + bw / 2, by + bh / 2 - 12, 0xFFFF6B7A);
                g.drawCenteredString(font, "R = neu starten", bx + bw / 2, by + bh / 2 + 2, 0xFFFFFFFF);
            }
        }

        @Override public boolean keyPressed(KeyEvent ev) {
            int k = ev.key();
            if (k == 82) { reset(); return true; }
            if ((k == 263 || k == 65) && dx == 0) { nextDx = -1; nextDy = 0; }
            else if ((k == 262 || k == 68) && dx == 0) { nextDx = 1; nextDy = 0; }
            else if ((k == 265 || k == 87) && dy == 0) { nextDx = 0; nextDy = -1; }
            else if ((k == 264 || k == 83) && dy == 0) { nextDx = 0; nextDy = 1; }
            else return super.keyPressed(ev);
            return true;
        }
        @Override public void onClose() { minecraft.setScreen(parent); }
        @Override public boolean isPauseScreen() { return false; }
    }
}
