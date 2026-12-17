# TheLionKing (Fabric 1.21.11)

Hub-Menü für HugoAH Sell, StunSlam, Vault Loot Selector und TotemGuard (fest eingebettet) plus eigene Mods:
Sell-Makro, Crosshair, HUD-Anzeigen, Minispiele, Adventskalender, Profile, Notizen, Schnellbefehle, Musik-Discs.

## Bauen (am einfachsten)
1. Auf fabricmc.net/develop ein leeres Mod-Projekt für Minecraft 1.21.11 erzeugen (Mojang-Mappings, Java 21).
   Die dort angezeigten Versionen für Loom, Fabric Loader und Fabric API in `build.gradle`/`gradle.properties` übernehmen
   (meine Versionsnummern sind geschätzt).
2. Aus diesem Projekt `src/` (inkl. `META-INF/jars/` mit den vier Original-Mods) und die Dateien ersetzen/kopieren.
3. `./gradlew build` -> `build/libs/thelionking-<version>.jar`
4. Im Spiel nötig: Fabric API, YACL (StunSlam/TotemGuard), owo-lib (Vault Loot).
5. WICHTIG: die vier alten Einzel-Jars aus dem mods-Ordner löschen, sie stecken jetzt in TheLionKing (sonst Duplikat-Fehler).

## Bedienung
Rechte Shift-Taste öffnet das Menü. Kachel: Linksklick = AN/AUS, Rechtsklick = Einstellungen.
Tastenkürzel für Sell-Makro, Crosshair, HUD: Steuerung -> "TheLionKing".

## GitHub (github.com/Nbv2453/hugosmp-hub, Public)
Dateien im Hauptverzeichnis (Branch main): hub.json (Version, extras), music.json, users.json, advent.json.
Release: Tag v<version>, Jar als **thelionking.jar** (genau dieser Name) anhängen, danach "version" in hub.json erhöhen.

## Hinweise
- Sell-Makro: nur auf Servern nutzen, die Makros erlauben.
- Jukebox-Mixin (`playJukeboxSong`) und mehrere 1.21.11-Methodennamen sind aus dem Gedächtnis geschrieben;
  bei Compilerfehlern die Fehlerliste schicken.
- Adventskalender: Geschenke sind Gutscheine, das Server-Team löst sie ein.

## v0.12.0 – Custom Sounds
Ereignisse: Totem-Pop (du / andere), Tod, Welt betreten. Quelle = Pfad oder Direktlink auf eine .ogg-Datei.
TikTok-/YouTube-/Spotify-Links sind keine Audiodateien und werden nicht unterstützt (Spotify: DRM; Herunterladen von
YouTube/TikTok verstößt gegen deren Regeln). Audio selbst als OGG exportieren (z. B. Audacity), bei GitHub-Release,
Discord-Anhang oder Dropbox (dl=1) hochladen, Direktlink eintragen. Nur Sounds nutzen, an denen du die Rechte hast.

## Jar ohne Installation bauen (GitHub Actions)
Projekt-Inhalt (inkl. Ordner .github) in ein GitHub-Repo hochladen -> Reiter "Actions" -> "Build TheLionKing" läuft automatisch
-> nach dem Durchlauf unten unter "Artifacts" die Datei "thelionking-jar" herunterladen (Zip mit der Jar).
Schlägt der Lauf fehl: Log kopieren und an Claude schicken (meist stimmen dann nur Versionsnummern in gradle.properties nicht).
