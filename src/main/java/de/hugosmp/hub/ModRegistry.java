package de.hugosmp.hub;

import de.hugosmp.hub.ui.HubSettingsScreen;
import de.hugosmp.hub.ui.HubSettingsScreen.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Liste der Mods im Menü. NEUE MOD HINZUFÜGEN = eine MODS.add(...)-Zeile in init().
 * Die vier Mods bleiben unverändert; ihre Werte werden per Reflection gelesen/geschrieben.
 */
public class ModRegistry {
    public static final List<Entry> MODS = new ArrayList<>();

    public static void init() {
        MODS.clear();
        initAh();
        initStunSlam();
        initVault();
        initTotem();
        java.util.Map<String, net.minecraft.world.item.Item> icons = java.util.Map.of(
                "hugoahsell", net.minecraft.world.item.Items.GOLD_INGOT,
                "stunslam", net.minecraft.world.item.Items.MACE,
                "hugosmpvault", net.minecraft.world.item.Items.TRIAL_KEY,
                "totemguard", net.minecraft.world.item.Items.TOTEM_OF_UNDYING);
        java.util.Map<String, String> cats = java.util.Map.of(
                "hugoahsell", "Automation", "stunslam", "PvP", "hugosmpvault", "Automation", "totemguard", "PvP");
        for (Entry e : MODS) {
            e.icon = icons.getOrDefault(e.modId, net.minecraft.world.item.Items.PAPER);
            e.category = cats.getOrDefault(e.modId, "Utility");
        }
        initBuiltins();
    }

    /** Mods, die direkt im Hub stecken (keine eigene Jar nötig). */
    private static void initBuiltins() {
        Entry sell = new Entry("thelionking", "Sell-Makro", "/sell bei vollem Inventar",
                () -> de.hugosmp.hub.feature.SellMacro.C.enabled,
                v -> { de.hugosmp.hub.feature.SellMacro.C.enabled = v; de.hugosmp.hub.feature.SellMacro.save(); },
                de.hugosmp.hub.feature.SellMacro::settings);
        sell.icon = net.minecraft.world.item.Items.EMERALD; sell.category = "Automation";

        Entry cross = new Entry("thelionking", "Crosshair", "Eigenes Fadenkreuz",
                () -> de.hugosmp.hub.feature.CrosshairMod.C.enabled,
                v -> { de.hugosmp.hub.feature.CrosshairMod.C.enabled = v; de.hugosmp.hub.feature.CrosshairMod.save(); },
                de.hugosmp.hub.feature.CrosshairMod::settings);
        cross.icon = net.minecraft.world.item.Items.SPYGLASS; cross.category = "Visuell";

        Entry games = new Entry("thelionking", "Minispiele", "Schere Stein Papier, Tetris, Snake",
                () -> false, v -> { }, de.hugosmp.hub.feature.Minigames::picker);
        games.icon = net.minecraft.world.item.Items.JUKEBOX; games.category = "Spiele"; games.actionOnly = true;

        Entry hud = new Entry("thelionking", "HUD-Anzeigen", "FPS, Koordinaten, Ping, Totems",
                () -> de.hugosmp.hub.feature.HudMod.C.enabled,
                v -> { de.hugosmp.hub.feature.HudMod.C.enabled = v; de.hugosmp.hub.feature.HudMod.save(); },
                de.hugosmp.hub.feature.HudMod::settings);
        hud.icon = net.minecraft.world.item.Items.CLOCK; hud.category = "Visuell";

        Entry sounds = new Entry("thelionking", "Custom Sounds", "Eigene Sounds für Totem-Pop, Tod ...",
                () -> de.hugosmp.hub.feature.SoundMod.C.enabled,
                v -> { de.hugosmp.hub.feature.SoundMod.C.enabled = v; de.hugosmp.hub.feature.SoundMod.save(); },
                de.hugosmp.hub.feature.SoundMod::settings);
        sounds.icon = net.minecraft.world.item.Items.NOTE_BLOCK; sounds.category = "Utility";

        MODS.add(sell); MODS.add(cross); MODS.add(hud); MODS.add(sounds); MODS.add(games);
    }

    // ------------------------------------------------------------------ Reflection-Helfer
    public static class Cfg {
        final String cls; final Callable<Object> obj; final Runnable saver;
        Cfg(String cls, Callable<Object> obj, Runnable saver) { this.cls = cls; this.obj = obj; this.saver = saver; }

        private Field f(String n) throws Exception {
            Field f = Class.forName(cls).getDeclaredField(n); f.setAccessible(true); return f;
        }
        public Object get(String n) { try { return f(n).get(obj.call()); } catch (Throwable t) { log(n, t); return null; } }
        public void set(String n, Object v) {
            try {
                Field f = f(n); Object o = obj.call(); Class<?> ty = f.getType();
                if (ty == int.class) f.setInt(o, ((Number) v).intValue());
                else if (ty == float.class) f.setFloat(o, ((Number) v).floatValue());
                else if (ty == boolean.class) f.setBoolean(o, (Boolean) v);
                else f.set(o, v);
            } catch (Throwable t) { log(n, t); }
        }
        public boolean b(String n) { Object o = get(n); return o instanceof Boolean x && x; }
        public int i(String n) { Object o = get(n); return o instanceof Number x ? x.intValue() : 0; }
        public float fl(String n) { Object o = get(n); return o instanceof Number x ? x.floatValue() : 0f; }
        public String s(String n) { Object o = get(n); return o == null ? "" : o.toString(); }
        public void save() { try { saver.run(); } catch (Throwable t) { log("save", t); } }
        private void log(String n, Throwable t) { System.err.println("[TheLionKing] " + cls + "." + n + ": " + t); }
    }

    private static Object staticInvoke(String cls, String method, Class<?>[] types, Object... args) throws Exception {
        Method m = Class.forName(cls).getDeclaredMethod(method, types); m.setAccessible(true); return m.invoke(null, args);
    }
    private static Screen newScreen(String cls, Screen parent) throws Exception {
        Class<?> c = Class.forName(cls);
        for (var k : c.getDeclaredConstructors()) {
            Class<?>[] p = k.getParameterTypes(); k.setAccessible(true);
            if (p.length == 1 && Screen.class.isAssignableFrom(p[0])) return (Screen) k.newInstance(parent);
            if (p.length == 0) return (Screen) k.newInstance();
        }
        throw new IllegalStateException("kein passender Konstruktor: " + cls);
    }

    // ------------------------------------------------------------------ 1) HugoAH Sell
    private static void initAh() {
        final String C = "de.hugoah.AhConfig";
        Cfg c = new Cfg(C, () -> Class.forName(C).getField("INSTANCE").get(null), () -> {
            try {
                Object inst = Class.forName(C).getField("INSTANCE").get(null);
                Method cl = Class.forName(C).getDeclaredMethod("clamp"); cl.setAccessible(true); cl.invoke(inst);
                staticInvoke(C, "save", new Class<?>[0]);
            } catch (Exception e) { System.err.println("[TheLionKing] AH save: " + e); }
        });
        MODS.add(new Entry("hugoahsell", "Auto-Sell", "Stellt Items automatisch ein",
                () -> c.b("enabled"), v -> { c.set("enabled", v); c.save(); },
                parent -> new HubSettingsScreen("Auto-Sell", parent,
                        new ToggleRow("Aktiv", () -> c.b("enabled"), v -> { c.set("enabled", v); c.save(); }),
                        new TextRow("Item-ID", () -> c.s("itemId"), v -> { c.set("itemId", v); c.save(); }, 60),
                        new TextRow("Preis", () -> c.s("price"), v -> { c.set("price", v); c.save(); }, 30),
                        new TextRow("Befehl", () -> c.s("command"), v -> { c.set("command", v); c.save(); }, 80),
                        new SliderRow("Intervall (Ticks)", 1, 200, 1, () -> c.i("tickInterval"),
                                v -> { c.set("tickInterval", (int) Math.round(v)); c.save(); }, false))));
    }

    // ------------------------------------------------------------------ 2) StunSlam (YACL-Handler)
    private static void initStunSlam() {
        final String C = "com.hugosmp.stunslam.StunSlamConfig";
        final String H = "dev.isxander.yacl3.config.v2.api.ConfigClassHandler";
        Cfg c = new Cfg(C, () -> {
            Object handler = Class.forName(C).getField("HANDLER").get(null);
            return Class.forName(H).getMethod("instance").invoke(handler);
        }, () -> {
            try {
                Object handler = Class.forName(C).getField("HANDLER").get(null);
                Class.forName(H).getMethod("save").invoke(handler);
            } catch (Exception e) { System.err.println("[TheLionKing] StunSlam save: " + e); }
        });
        // Wertebereiche sind geschätzt (im Original nicht ausgelesen) -> bei Bedarf hier anpassen.
        MODS.add(new Entry("stunslam", "StunSlam", "Axt-Stun + Streitkolben-Slam",
                () -> c.b("enabled"), v -> { c.set("enabled", v); c.save(); },
                parent -> new HubSettingsScreen("StunSlam", parent,
                        new ToggleRow("Aktiv", () -> c.b("enabled"), v -> { c.set("enabled", v); c.save(); }),
                        new SliderRow("Verzögerung (Ticks)", 0, 40, 1, () -> c.i("delayTicks"),
                                v -> { c.set("delayTicks", (int) Math.round(v)); c.save(); }, false),
                        new SliderRow("Wiederholung (Ticks)", 1, 40, 1, () -> c.i("repeatTicks"),
                                v -> { c.set("repeatTicks", (int) Math.round(v)); c.save(); }, false),
                        new SliderRow("Reichweite (Blöcke)", 1, 8, 0.1, () -> c.fl("range"),
                                v -> { c.set("range", v.floatValue()); c.save(); }, true))));
    }

    // ------------------------------------------------------------------ 3) Vault Loot Selector
    private static void initVault() {
        final String C = "com.hugosmp.vaultloot.VaultSettings";
        Cfg c = new Cfg(C, () -> null, () -> {
            try { staticInvoke(C, "save", new Class<?>[0]); } catch (Exception e) { System.err.println("[TheLionKing] Vault save: " + e); }
        });
        Consumer<Boolean> setOn = v -> {
            try { staticInvoke(C, "setEnabled", new Class<?>[]{boolean.class}, v); }
            catch (Exception e) { c.set("enabled", v); c.save(); }
        };
        int min = 1, max = 20;
        try { min = c.i("MIN_CLICK_DELAY_TICKS"); max = c.i("MAX_CLICK_DELAY_TICKS"); if (max <= min) { min = 1; max = 20; } } catch (Throwable ignored) {}
        final int lo = min, hi = max;
        MODS.add(new Entry("hugosmpvault", "Vault Loot", "Öffnet Vaults mit deinem Wunsch-Item",
                () -> c.b("enabled"), setOn,
                parent -> new HubSettingsScreen("Vault Loot", parent,
                        new ToggleRow("Aktiv", () -> c.b("enabled"), setOn),
                        new SliderRow("Klick-Verzögerung (Ticks)", lo, hi, 1, () -> c.i("clickDelayTicks"),
                                v -> { try { staticInvoke(C, "setClickDelayTicks", new Class<?>[]{int.class}, (int) Math.round(v)); }
                                       catch (Exception e) { c.set("clickDelayTicks", (int) Math.round(v)); c.save(); } }, false),
                        // Die Item-Auswahl bleibt der Original-Screen (owo-lib), damit die Funktion identisch bleibt.
                        new ButtonRow("Ziel-Items", "Auswählen …", () -> {
                            try { Minecraft.getInstance().setScreen(newScreen("com.hugosmp.vaultloot.VaultSelectorScreen", Minecraft.getInstance().screen)); }
                            catch (Exception e) { System.err.println("[TheLionKing] Selector: " + e); }
                        }))));
    }

    // ------------------------------------------------------------------ 4) TotemGuard (statische Felder, Modus statt enabled)
    private static void initTotem() {
        final String C = "dev.kodari.totemguard.TotemConfig";
        final String M = "dev.kodari.totemguard.TotemConfig$Mode";
        Cfg c = new Cfg(C, () -> null, () -> {
            try { staticInvoke(C, "save", new Class<?>[0]); } catch (Exception e) { System.err.println("[TheLionKing] Totem save: " + e); }
        });
        final Object[] last = {null}; // zuletzt aktiver Modus für "wieder einschalten"
        Supplier<Boolean> on = () -> { Object m = c.get("mode"); return m != null && !m.toString().isEmpty() && !"OFF".equals(((Enum<?>) m).name()); };
        Consumer<Boolean> setOn = v -> {
            try {
                Class<?> mc = Class.forName(M);
                Object cur = c.get("mode");
                if (v) c.set("mode", last[0] != null ? last[0] : enumVal(mc, "AUTO_TOTEM"));
                else { if (cur != null && !"OFF".equals(((Enum<?>) cur).name())) last[0] = cur; c.set("mode", enumVal(mc, "OFF")); }
                c.save();
            } catch (Exception e) { System.err.println("[TheLionKing] Totem toggle: " + e); }
        };
        Object[] modes; try { modes = Class.forName(M).getEnumConstants(); } catch (Exception e) { modes = new Object[0]; }
        final Object[] modeOptions = modes;
        MODS.add(new Entry("totemguard", "TotemGuard", "Totem-Nachschub automatisch",
                on, setOn,
                parent -> new HubSettingsScreen("TotemGuard", parent,
                        new CycleRow("Modus", () -> c.get("mode"), v -> { c.set("mode", v); c.save(); }, modeOptions),
                        new SliderRow("Verzögerung (ms)", 0, 500, 5, () -> c.i("delayMs"),
                                v -> { c.set("delayMs", (int) Math.round(v)); c.save(); }, false),
                        new SliderRow("Double-Hand Verzögerung (ms)", 0, 500, 5, () -> c.i("doubleHandDelayMs"),
                                v -> { c.set("doubleHandDelayMs", (int) Math.round(v)); c.save(); }, false),
                        new SliderRow("Double-Hand ab (Halbherzen)", 1, 20, 1, () -> c.i("doubleHandTriggerHalfHearts"),
                                v -> { c.set("doubleHandTriggerHalfHearts", (int) Math.round(v)); c.save(); }, false),
                        new KeyRow("Double-Hand Taste", () -> c.i("doubleHandKeyCode"),
                                v -> { c.set("doubleHandKeyCode", v); c.save(); }))));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object enumVal(Class<?> c, String n) { return Enum.valueOf((Class) c, n); }

    // ------------------------------------------------------------------ Eintrag
    public static class Entry {
        public final String modId, title, desc;
        public String category = "Utility";
        public boolean actionOnly = false; // Linksklick öffnet das Menü statt ein/aus
        public net.minecraft.world.item.Item icon = net.minecraft.world.item.Items.PAPER;
        private final Supplier<Boolean> on; private final Consumer<Boolean> setOn;
        private final Function<Screen, Screen> settings;

        Entry(String modId, String title, String desc, Supplier<Boolean> on, Consumer<Boolean> setOn, Function<Screen, Screen> settings) {
            this.modId = modId; this.title = title; this.desc = desc; this.on = on; this.setOn = setOn; this.settings = settings;
        }
        public boolean installed() { return FabricLoader.getInstance().isModLoaded(modId); }
        public boolean isEnabled() { try { return on.get(); } catch (Throwable t) { return false; } }
        public void setEnabled(boolean v) { try { setOn.accept(v); } catch (Throwable t) { System.err.println("[TheLionKing] " + modId + ": " + t); } }
        public void openSettings(Screen parent) {
            try { Minecraft.getInstance().setScreen(settings.apply(parent)); }
            catch (Throwable t) { System.err.println("[TheLionKing] Settings " + modId + ": " + t); }
        }
    }
}
