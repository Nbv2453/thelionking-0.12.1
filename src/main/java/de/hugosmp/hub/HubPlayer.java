package de.hugosmp.hub;

import net.minecraft.client.sounds.AudioStream;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.nio.ByteBuffer;
import java.nio.file.Path;

/**
 * Spielt eine OGG-Datei unabhängig von der Minecraft-Sound-Engine ab:
 * Minecraft-Decoder -> PCM -> Java Sound. Lautstärke kann live geändert werden (z. B. nach Entfernung zur Jukebox).
 */
public class HubPlayer {
    public static class Handle {
        volatile float volume = 1f;
        volatile boolean stop = false, done = false;
        public void setVolume(float v) { volume = Math.max(0f, v); }
        public void stop() { stop = true; }
        public boolean isDone() { return done; }
    }

    /** maxSeconds = 0: bis zum Ende abspielen. */
    public static Handle play(Path file, float volume, int maxSeconds) {
        Handle h = new Handle();
        h.volume = volume;
        Thread t = new Thread(() -> run(file, h, maxSeconds), "thelionking-audio");
        t.setDaemon(true);
        t.start();
        return h;
    }

    private static void run(Path file, Handle h, int maxSeconds) {
        AudioStream as = null;
        SourceDataLine line = null;
        try {
            as = HubAudio.openOgg(file);
            AudioFormat fmt = as.getFormat();
            long limit = maxSeconds > 0 ? (long) (fmt.getFrameRate() * maxSeconds) * fmt.getFrameSize() : Long.MAX_VALUE;
            line = AudioSystem.getSourceDataLine(fmt);
            line.open(fmt);
            line.start();
            long written = 0;
            while (!h.stop && written < limit) {
                ByteBuffer b = as.read(8192);
                if (b == null || !b.hasRemaining()) break;
                byte[] a = new byte[b.remaining()];
                b.get(a);
                scale(a, fmt, h.volume);
                int off = 0;
                while (off < a.length && !h.stop) off += line.write(a, off, a.length - off);
                written += a.length;
            }
            // Rest im Puffer auslaufen lassen (abbrechbar)
            while (!h.stop && line.isOpen() && line.available() < line.getBufferSize() - 64) Thread.sleep(20);
        } catch (Throwable t) {
            System.err.println("[TheLionKing] Audio: " + t);
        } finally {
            try { if (line != null) { line.stop(); line.flush(); line.close(); } } catch (Throwable ignored) { }
            try { if (as != null) as.close(); } catch (Throwable ignored) { }
            h.done = true;
        }
    }

    private static void scale(byte[] a, AudioFormat fmt, float vol) {
        if (Math.abs(vol - 1f) < 0.01f || fmt.getSampleSizeInBits() != 16 || fmt.isBigEndian()) return;
        for (int i = 0; i + 1 < a.length; i += 2) {
            short s = (short) ((a[i] & 0xFF) | (a[i + 1] << 8));
            int v = Math.max(-32768, Math.min(32767, Math.round(s * vol)));
            a[i] = (byte) v;
            a[i + 1] = (byte) (v >> 8);
        }
    }
}
