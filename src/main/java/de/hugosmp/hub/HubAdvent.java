package de.hugosmp.hub;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Adventskalender: Türchen d lässt sich erst am d. Dezember öffnen (echte Zeit).
 * Die Zeit kommt möglichst vom GitHub-Server (Date-Header), sonst von der Systemuhr.
 * Hinweis: Das Mod kann keine Items/Geld vergeben, ein Geschenk ist ein Gutschein zum Einlösen beim Server-Team.
 */
public class HubAdvent {
    public record Gift(String type, String text) {}

    public static final Gift[] DEFAULT = {
            new Gift("Geld", "50.000 $"), new Gift("Item", "Gilded Blackstone x16"), new Gift("Wunsch", "1 kleiner Wunsch"),
            new Gift("Geld", "100.000 $"), new Gift("Item", "Ancient Debris x2"), new Gift("Wunsch", "Ein Item deiner Wahl (bis 10.000 $ Wert)"),
            new Gift("Geld", "75.000 $"), new Gift("Item", "Diamant x16"), new Gift("Geld", "200.000 $"),
            new Gift("Item", "Ancient Debris x4"), new Gift("Wunsch", "1 Wunsch an das Server-Team"), new Gift("Geld", "120.000 $"),
            new Gift("Item", "Gilded Blackstone x32"), new Gift("Geld", "150.000 $"), new Gift("Item", "Netherite-Barren x1"),
            new Gift("Wunsch", "1 Wunsch (mittel)"), new Gift("Geld", "180.000 $"), new Gift("Item", "Ancient Debris x6"),
            new Gift("Geld", "250.000 $"), new Gift("Item", "Totem x2"), new Gift("Wunsch", "1 großer Wunsch"),
            new Gift("Geld", "300.000 $"), new Gift("Item", "Netherite-Upgrade x2"), new Gift("Geld", "500.000 $ + 1 Wunsch")};

    public static volatile List<Gift> remote = null;       // aus advent.json im GitHub-Repo
    public static volatile long serverOffsetMs = 0;         // Serverzeit - Systemzeit

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("thelionking-advent.json");
    private static Set<String> opened = new HashSet<>();

    public static void load() {
        try { if (Files.exists(FILE)) { List<String> l = GSON.fromJson(Files.readString(FILE), new TypeToken<List<String>>() {}.getType()); if (l != null) opened = new HashSet<>(l); } }
        catch (Exception e) { System.err.println("[TheLionKing] Advent: " + e); }
    }
    private static void save() { try { Files.writeString(FILE, GSON.toJson(new ArrayList<>(opened))); } catch (Exception e) { System.err.println("[TheLionKing] Advent: " + e); } }

    private static ZonedDateTime now() { return Instant.now().plusMillis(serverOffsetMs).atZone(ZoneId.systemDefault()); }
    public static LocalDate today() { return now().toLocalDate(); }
    private static String key(int d) { return today().getYear() + "-" + d; }

    public static boolean canOpen(int d) { LocalDate t = today(); return t.getMonthValue() == 12 && t.getDayOfMonth() >= d; }
    public static boolean isOpen(int d) { return opened.contains(key(d)); }
    public static void open(int d) { if (canOpen(d) && !isOpen(d)) { opened.add(key(d)); save(); } }

    /** Anzahl Türchen, die heute schon offen sein dürfen, aber noch zu sind. */
    public static int availableCount() {
        int n = 0; for (int d = 1; d <= 24; d++) if (canOpen(d) && !isOpen(d)) n++; return n;
    }

    public static Gift gift(int d) {
        List<Gift> r = remote;
        return r != null && r.size() == 24 ? r.get(d - 1) : DEFAULT[d - 1];
    }

    public static String countdown() {
        ZonedDateTime n = now(); LocalDate t = n.toLocalDate();
        if (t.getMonthValue() < 12) return "Der Kalender startet am 1. Dezember.";
        if (t.getMonthValue() > 12 || t.getDayOfMonth() >= 24) return "";
        Duration d = Duration.between(n, t.plusDays(1).atStartOfDay(n.getZone()));
        return "Nächstes Türchen in " + d.toHours() + " Std " + (d.toMinutes() % 60) + " Min";
    }

    public static Item icon(Gift g) {
        String s = g.text();
        if (g.type().equals("Wunsch")) return Items.NETHER_STAR;
        if (s.contains("Ancient Debris")) return Items.ANCIENT_DEBRIS;
        if (s.contains("Gilded")) return Items.GILDED_BLACKSTONE;
        if (s.contains("Diamant")) return Items.DIAMOND;
        if (s.contains("Netherite-Barren")) return Items.NETHERITE_INGOT;
        if (s.contains("Netherite-Upgrade")) return Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE;
        if (s.contains("Totem")) return Items.TOTEM_OF_UNDYING;
        return Items.GOLD_INGOT;
    }
}
