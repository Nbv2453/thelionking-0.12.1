package de.hugosmp.hub.feature;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import de.hugosmp.hub.ui.HubSettingsScreen;
import de.hugosmp.hub.ui.HubSettingsScreen.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Sell-Makro: Ist das Inventar voll, wird /sell gesendet und die eingestellten Items werden
 * per Shift-Klick (oder als ganzer Stack) in das geöffnete Verkaufs-Menü geschoben.
 */
public class SellMacro {
    public static class Cfg {
        public boolean enabled = false;
        public String items = "minecraft:cobblestone";   // Komma-getrennt
        public String command = "sell";                   // ohne /
        public int speedTicks = 2;                        // Ticks zwischen zwei Klicks
        public int mode = 0;                              // 0 = Shift-Klick, 1 = ganzer Stack (Aufnehmen + Ablegen)
        public boolean onlyWhenFull = true;
        public boolean closeAfter = true;
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("thelionking-sell.json");
    public static Cfg C = new Cfg();

    public static void load() {
        try { if (Files.exists(FILE)) C = GSON.fromJson(Files.readString(FILE), Cfg.class); } catch (Exception e) { System.err.println("[TheLionKing] Sell: " + e); }
        if (C == null) C = new Cfg();
    }
    public static void save() { try { Files.writeString(FILE, GSON.toJson(C)); } catch (Exception e) { System.err.println("[TheLionKing] Sell: " + e); } }

    // ------------------------------------------------------------------ Ablauf
    private static int phase = 0, timer = 0, cooldown = 0, stuck = 0, lastSlot = -1, lastCount = -1;

    public static void tick(Minecraft mc) {
        if (!C.enabled || mc.player == null || mc.gameMode == null) { phase = 0; return; }
        if (cooldown > 0) { cooldown--; return; }
        Player p = mc.player;
        switch (phase) {
            case 0 -> {
                if (mc.screen == null && (!C.onlyWhenFull || isFull(p)) && hasSellableInInventory(p)) {
                    mc.player.connection.sendCommand(C.command.replace("/", "").trim());
                    phase = 1; timer = 0; stuck = 0; lastSlot = -1;
                }
            }
            case 1 -> {
                timer++;
                if (mc.screen instanceof AbstractContainerScreen<?> s && !(s instanceof InventoryScreen)) { phase = 2; timer = 0; }
                else if (timer > 40) { phase = 0; cooldown = 100; } // Menü hat sich nicht geöffnet
            }
            case 2 -> {
                if (!(mc.screen instanceof AbstractContainerScreen<?> s) || s instanceof InventoryScreen) { phase = 0; cooldown = 20; return; }
                if (++timer % Math.max(1, C.speedTicks) != 0) return;
                AbstractContainerMenu menu = s.getMenu();
                int idx = findSellable(menu);
                if (idx < 0) { finish(mc, 60); return; }
                Slot slot = menu.slots.get(idx);
                int count = slot.getItem().getCount();
                stuck = (idx == lastSlot && count == lastCount) ? stuck + 1 : 0;
                lastSlot = idx; lastCount = count;
                if (stuck > 3) { finish(mc, 200); return; } // Server nimmt das Item nicht -> aufgeben
                click(mc, menu, idx);
            }
        }
    }

    private static void finish(Minecraft mc, int cd) {
        if (C.closeAfter && mc.player != null) mc.player.closeContainer();
        phase = 0; cooldown = cd;
    }

    private static void click(Minecraft mc, AbstractContainerMenu menu, int idx) {
        if (C.mode == 0) {
            mc.gameMode.handleInventoryMouseClick(menu.containerId, idx, 0, ClickType.QUICK_MOVE, mc.player);
        } else {
            mc.gameMode.handleInventoryMouseClick(menu.containerId, idx, 0, ClickType.PICKUP, mc.player);
            int target = -1;
            for (Slot s : menu.slots) if (s.container != mc.player.getInventory() && !s.hasItem()) { target = s.index; break; }
            // kein freier Slot im Verkaufs-Menü -> Stack zurücklegen
            mc.gameMode.handleInventoryMouseClick(menu.containerId, target >= 0 ? target : idx, 0, ClickType.PICKUP, mc.player);
        }
    }

    private static boolean isFull(Player p) {
        for (int i = 0; i < 36; i++) if (p.getInventory().getItem(i).isEmpty()) return false;
        return true;
    }

    private static boolean hasSellableInInventory(Player p) {
        for (int i = 0; i < 36; i++) if (matches(p.getInventory().getItem(i))) return true;
        return false;
    }

    /** Index des ersten Inventar-Slots (im offenen Menü) mit einem Verkaufs-Item, sonst -1. */
    private static int findSellable(AbstractContainerMenu menu) {
        Minecraft mc = Minecraft.getInstance();
        for (Slot s : menu.slots) if (s.container == mc.player.getInventory() && s.hasItem() && matches(s.getItem())) return s.index;
        return -1;
    }

    static boolean matches(ItemStack st) {
        if (st.isEmpty()) return false;
        String id = BuiltInRegistries.ITEM.getKey(st.getItem()).toString();
        for (String e : C.items.split(",")) {
            String t = e.trim();
            if (t.isEmpty()) continue;
            if (!t.contains(":")) t = "minecraft:" + t;
            if (t.equals(id)) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ Einstellungsseite
    public static Screen settings(Screen parent) {
        return new HubSettingsScreen("Sell-Makro", parent,
                new ToggleRow("Aktiv", () -> C.enabled, v -> { C.enabled = v; save(); }),
                new TextRow("Items (Komma-getrennt)", () -> C.items, v -> { C.items = v; save(); }, 400),
                new ButtonRow("Item in der Hand", "Hinzufügen", () -> {
                    var pl = Minecraft.getInstance().player;
                    if (pl == null || pl.getMainHandItem().isEmpty()) return;
                    String id = BuiltInRegistries.ITEM.getKey(pl.getMainHandItem().getItem()).toString();
                    if (!matches(pl.getMainHandItem())) { C.items = C.items.isBlank() ? id : C.items + "," + id; save(); }
                    Minecraft.getInstance().setScreen(settings(parent)); // Textfeld neu laden
                }),
                new TextRow("Befehl", () -> C.command, v -> { C.command = v; save(); }, 40),
                new SliderRow("Geschwindigkeit (Ticks pro Klick)", 1, 20, 1, () -> C.speedTicks, v -> { C.speedTicks = (int) Math.round(v); save(); }, false),
                new CycleRow("Klick-Art", () -> C.mode == 0 ? "Shift-Klick" : "Ganzer Stack",
                        v -> { C.mode = "Shift-Klick".equals(v) ? 0 : 1; save(); }, new Object[]{"Shift-Klick", "Ganzer Stack"}),
                new ToggleRow("Nur bei vollem Inventar", () -> C.onlyWhenFull, v -> { C.onlyWhenFull = v; save(); }),
                new ToggleRow("Menü danach schließen", () -> C.closeAfter, v -> { C.closeAfter = v; save(); }));
    }
}
