package de.hugosmp.hub;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.level.block.JukeboxBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Spielt für Discs mit eigener Quelle den eigenen Song statt des Vanilla-Songs (nur lokal auf deinem Client). */
public class HubJukebox {
    private static final Map<BlockPos, HubPlayer.Handle> ACTIVE = new HashMap<>();

    /** Wird von den Mixins aufgerufen. true = Vanilla-Wiedergabe abbrechen. */
    public static boolean handle(Holder<JukeboxSong> song, BlockPos pos) {
        try {
            // Registrierter Name z. B. "minecraft:13" -> Disc-Id "music_disc_13"
            String reg = song.getRegisteredName();
            String key = reg.contains(":") ? reg.substring(reg.indexOf(':') + 1) : reg;
            String src = HubMusic.sourceFor("music_disc_" + key);
            if (src == null || src.isBlank()) return false;

            Minecraft mc = Minecraft.getInstance();
            BlockPos p = pos.immutable();
            stop(p);
            toast(mc, "Lade Song …");
            HubAudio.fetch(src.trim()).whenComplete((path, err) -> mc.execute(() -> {
                if (err != null) {
                    Throwable c = err.getCause() != null ? err.getCause() : err;
                    toast(mc, c.getMessage());
                    return;
                }
                if (mc.level == null || !isPlayingRecord(mc, p)) return; // inzwischen entfernt
                stop(p);
                ACTIVE.put(p, HubPlayer.play(path, volumeFor(mc, p), 0));
                toast(mc, "♪ Eigener Song");
            }));
            return true;
        } catch (Throwable t) {
            System.err.println("[TheLionKing] Jukebox: " + t);
            return false; // im Zweifel Vanilla abspielen lassen
        }
    }

    public static void tick(Minecraft mc) {
        if (ACTIVE.isEmpty()) return;
        Iterator<Map.Entry<BlockPos, HubPlayer.Handle>> it = ACTIVE.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            if (mc.level == null || !isPlayingRecord(mc, e.getKey()) || e.getValue().isDone()) {
                e.getValue().stop();
                it.remove();
            } else {
                e.getValue().setVolume(volumeFor(mc, e.getKey()));
            }
        }
    }

    /** Wie Vanilla: linear leiser bis 64 Blöcke Entfernung. */
    private static float volumeFor(Minecraft mc, BlockPos p) {
        if (mc.player == null) return 0f;
        double dx = mc.player.getX() - (p.getX() + 0.5), dy = mc.player.getY() - (p.getY() + 0.5), dz = mc.player.getZ() - (p.getZ() + 0.5);
        return (float) Math.max(0.0, 1.0 - Math.sqrt(dx * dx + dy * dy + dz * dz) / 64.0);
    }

    private static void stop(BlockPos p) {
        HubPlayer.Handle old = ACTIVE.remove(p);
        if (old != null) old.stop();
    }

    private static boolean isPlayingRecord(Minecraft mc, BlockPos p) {
        BlockState st = mc.level.getBlockState(p);
        return st.getBlock() instanceof JukeboxBlock && st.getValue(JukeboxBlock.HAS_RECORD);
    }

    private static void toast(Minecraft mc, String msg) {
        if (mc.player != null && msg != null) mc.player.displayClientMessage(Component.literal(msg), true);
    }
}
