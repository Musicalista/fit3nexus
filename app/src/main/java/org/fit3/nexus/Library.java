package org.fit3.nexus;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * The tracks on the watch: /user/hub/s0.f3s .. s7.f3s and the list /user/hub/musica.txt
 * ("slot|title|artist|kind|seconds|bytes" per line), read by the NuttX Music app.
 * Only these paths can be written (the /user/hub folder of the Application Hub).
 */
final class Library {
    interface Connector { WatchLink open() throws IOException; }
    static final int SLOTS = 8;
    static final String LIST = "/user/hub/musica.txt";
    static final String HEADSET = "/user/hub/headset.txt";
    static final Pattern SAFE = Pattern.compile("/user/hub/(s[0-7]\\.f3s|musica\\.txt|headset\\.txt)");
    static final byte[] GONE = "F3S-GONE".getBytes(StandardCharsets.US_ASCII);

    static final class Track { int slot, kind, secs; String title, artist; long bytes; }

    private final Connector con;
    Library(Connector con) { this.con = con; }

    static String slotPath(int s) { return "/user/hub/s" + s + ".f3s"; }

    private static void guard(String path, byte[] data) throws IOException {
        if (!SAFE.matcher(path).matches()) throw new IOException("refused: this app only writes " + LIST + ", " + HEADSET + " and /user/hub/s0..s7.f3s");
        if (path.endsWith(".f3s") && !(startsWith(data, "F3S1") || java.util.Arrays.equals(data, GONE))) throw new IOException("refused: not an F3S1 sound");
    }
    static boolean startsWith(byte[] d, String m) { if (d.length < m.length()) return false; for (int i = 0; i < m.length(); i++) if (d[i] != m.charAt(i)) return false; return true; }

    private interface Job<T> { T run(WatchLink l) throws IOException; }
    private <T> T session(Job<T> j) throws IOException {
        WatchLink l = null; IOException last = null;
        for (int i = 0; i < 4 && l == null; i++) {
            try { l = con.open(); } catch (IOException e) { last = e; pause(3000); }
        }
        if (l == null) throw new IOException("could not connect to the watch: " + (last == null ? "" : last.getMessage())
            + " (close Galaxy Wearable; the watch must run the Samsung software with the Bluetooth patches)");
        try { pause(500); return j.run(l); } finally { l.close(); }
    }
    static void pause(long ms) { try { Thread.sleep(ms); } catch (InterruptedException ignored) { } }

    /** the headphones the watch Player connects to: "AA:BB:CC:DD:EE:FF|name" (ASCII) */
    void setHeadset(String addr, String name) throws IOException {
        if (!addr.matches("([0-9A-F]{2}:){5}[0-9A-F]{2}")) throw new IOException("not a Bluetooth address: " + addr);
        StringBuilder b = new StringBuilder(addr).append('|');
        for (char c : (name == null ? "" : name).toCharArray()) if (c >= 32 && c < 127 && c != '|' && b.length() < 44) b.append(c);
        byte[] d = b.toString().getBytes(StandardCharsets.US_ASCII);
        guard(HEADSET, d);
        session(l -> { l.writeFile(HEADSET, d, null); return null; });
    }

    List<Track> list() throws IOException { return parse(session(l -> l.readFile(LIST, 64 * 1024, null))); }

    static List<Track> parse(byte[] d) {
        List<Track> out = new ArrayList<>();
        if (d == null) return out;
        for (String line : new String(d, StandardCharsets.UTF_8).split("\n")) {
            String[] p = line.trim().split("\\|", -1);
            if (p.length < 6) continue;
            try {
                Track t = new Track(); t.slot = Integer.parseInt(p[0]); t.title = p[1]; t.artist = p[2];
                t.kind = Integer.parseInt(p[3]); t.secs = Integer.parseInt(p[4]); t.bytes = Long.parseLong(p[5]);
                if (t.slot >= 0 && t.slot < SLOTS) out.add(t);
            } catch (NumberFormatException ignored) { }
        }
        return out;
    }

    static String clean(String s, int max) {
        s = s == null ? "" : s.replace('|', '/').replace('\n', ' ').replace('\r', ' ').trim();
        /* the watch font is ASCII: keep letters, turn accents into plain letters */
        s = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "").replaceAll("[^\\x20-\\x7e]", "");
        return s.length() > max ? s.substring(0, max) : s;
    }

    static byte[] format(List<Track> l) {
        StringBuilder b = new StringBuilder();
        for (Track t : l) b.append(t.slot).append('|').append(clean(t.title, 46)).append('|').append(clean(t.artist, 38)).append('|')
            .append(t.kind).append('|').append(t.secs).append('|').append(t.bytes).append('\n');
        return b.toString().getBytes(StandardCharsets.UTF_8);
    }

    /** same title -> same slot; else the first free one. Writes the sound, checks its size, and only then the list. */
    Track install(String title, String artist, int kind, int secs, byte[] sound, WatchLink.Progress p) throws IOException {
        guard(slotPath(0), sound);
        List<Track> cur = list();
        String ct = clean(title, 46);
        int slot = -1;
        for (Track t : cur) if (t.title.equals(ct)) slot = t.slot;
        if (slot < 0) {
            boolean[] used = new boolean[SLOTS]; for (Track t : cur) used[t.slot] = true;
            for (int s = 0; s < SLOTS; s++) if (!used[s]) { slot = s; break; }
        }
        if (slot < 0) throw new IOException("there are already " + SLOTS + " tracks on the watch: delete one first");
        final int sl = slot; final String path = slotPath(sl);
        guard(path, sound);
        pause(1000);
        session(l -> { l.writeFile(path, sound, p); return null; });
        pause(2200);
        long got = session(l -> l.size(path));
        if (got != sound.length) throw new IOException("the file on the watch has " + got + " bytes, the sound " + sound.length + ": the list was not changed (is the watch storage full?)");
        List<Track> nl = new ArrayList<>();
        for (Track t : cur) if (t.slot != sl) nl.add(t);
        Track nt = new Track(); nt.slot = sl; nt.title = ct; nt.artist = clean(artist, 38); nt.kind = kind; nt.secs = secs; nt.bytes = sound.length;
        nl.add(nt);
        nl.sort((a, b) -> Integer.compare(a.slot, b.slot));
        byte[] lst = format(nl); guard(LIST, lst);
        pause(2200);
        session(l -> { l.writeFile(LIST, lst, null); return null; });
        return nt;
    }

    /** off the list, and the file replaced by 8 bytes (frees the space) */
    void remove(int slot) throws IOException {
        List<Track> cur = list(), nl = new ArrayList<>();
        for (Track t : cur) if (t.slot != slot) nl.add(t);
        byte[] lst = format(nl); guard(LIST, lst); guard(slotPath(slot), GONE);
        pause(1000);
        session(l -> { l.writeFile(LIST, lst, null); return null; });
        pause(2200);
        session(l -> { l.writeFile(slotPath(slot), GONE, null); return null; });
    }
}
