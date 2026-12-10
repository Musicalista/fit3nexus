package org.fit3.nexus;

import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;

/**
 * The watch protocol over the serial channel (RFCOMM 29), the same as fit3-toolkit (src/device/f3_flash.py and f3_link.py):
 *   write: "300" -> "300"; "33bin,<path>,<bytes>" -> "330"; blocks of 39600 + CRC32 -> "310" each; "32" -> "320"; "34" -> "340"
 *   read:  "061<path>\0" -> 0x40 + size (BE); "062" -> 0x40 + n + data + sum (BE); a final "062" ends it
 * Fit3 Music only writes /user/hub/musica.txt and /user/hub/s0.f3s .. s7.f3s (see Library.java): never firmware, never the system NAND.
 */
public final class WatchLink implements Closeable {
    public interface Progress { void at(long done, long total); }
    public static final int BLOCK = 39600;

    private final InputStream in; private final OutputStream out; private final Closeable sock;

    public WatchLink(InputStream in, OutputStream out, Closeable sock) { this.in = in; this.out = out; this.sock = sock; }

    public void close() { try { sock.close(); } catch (IOException ignored) { } }

    private void send(byte[] b) throws IOException { out.write(b); out.flush(); }
    private void send(String s) throws IOException { send(s.getBytes(StandardCharsets.ISO_8859_1)); }

    private byte[] read(int n, long timeoutMs) throws IOException {
        byte[] b = new byte[n]; int got = 0; long end = System.currentTimeMillis() + timeoutMs;
        while (got < n) {
            if (in.available() <= 0) {
                if (System.currentTimeMillis() > end) throw new IOException("the watch did not answer in time");
                try { Thread.sleep(5); } catch (InterruptedException e) { throw new IOException("interrupted"); }
                continue;
            }
            int k = in.read(b, got, n - got);
            if (k < 0) throw new IOException("the watch closed the connection");
            got += k;
        }
        return b;
    }

    private void drain() throws IOException {
        long end = System.currentTimeMillis() + 300;
        while (System.currentTimeMillis() < end) {
            int a = in.available();
            if (a > 0) { in.read(new byte[a]); end = System.currentTimeMillis() + 300; }
            else try { Thread.sleep(20); } catch (InterruptedException e) { return; }
        }
    }

    private void expect(String text) throws IOException {
        byte[] got = read(text.length(), 30000);
        String g = new String(got, StandardCharsets.ISO_8859_1);
        if (!g.equals(text)) throw new IOException("the watch refused: expected " + text + ", got " + g.replaceAll("[^ -~]", "?"));
    }

    /** writes `data` to `path` (the path already checked by the caller) */
    public void writeFile(String path, byte[] data, Progress p) throws IOException {
        drain();
        send("300"); expect("300");
        send("33bin," + path + "," + data.length);
        try { expect("330"); } catch (IOException e) { throw new IOException("the watch did not accept the file (open the Application Hub once so it creates /user/hub): " + e.getMessage()); }
        CRC32 crc = new CRC32();
        for (int off = 0; off < data.length; off += BLOCK) {
            int n = Math.min(BLOCK, data.length - off);
            byte[] blk = new byte[n + 4];
            System.arraycopy(data, off, blk, 0, n);
            crc.reset(); crc.update(data, off, n); long c = crc.getValue();
            blk[n] = (byte) c; blk[n + 1] = (byte) (c >> 8); blk[n + 2] = (byte) (c >> 16); blk[n + 3] = (byte) (c >> 24);
            send(blk); expect("310");
            if (p != null) p.at(off + n, data.length);
        }
        send("32"); expect("320");
        try { Thread.sleep(250); } catch (InterruptedException ignored) { }
        send("34"); expect("340");
    }

    /** reads a whole file; null if it does not exist */
    public byte[] readFile(String path, int limit, Progress p) throws IOException {
        drain();
        send("061" + path + "\0");
        byte[] h = read(5, 15000);
        if ((h[0] & 0xff) != 0x40) { drain(); return null; }
        long total = be(h, 1);
        if (total > limit) { throw new IOException(path + " has " + total + " bytes, more than the limit"); }
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        while (o.size() < total) {
            send("062"); byte[] hh = read(5, 15000); long n = be(hh, 1);
            if ((hh[0] & 0xff) != 0x40 || n == 0 || n > total - o.size()) throw new IOException("invalid block while reading");
            byte[] blk = read((int) n, 60000); long chk = be(read(4, 60000), 0), sum = 0;
            for (byte x : blk) sum += x & 0xff;
            if ((sum & 0xffffffffL) != chk) throw new IOException("checksum error while reading (Bluetooth)");
            o.write(blk);
            if (p != null) p.at(o.size(), total);
        }
        send("062");
        return o.toByteArray();
    }

    /** sends a command of the watch's serial service (e.g. "00AT^WF_ADD=name") and returns what it answers
     *  within waitMs (printable text; empty if nothing). Stops 1.5 s after the last byte. */
    public String command(String cmd, long waitMs) throws IOException {
        drain(); send(cmd);
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        long end = System.currentTimeMillis() + waitMs, quiet = Long.MAX_VALUE;
        while (System.currentTimeMillis() < Math.min(end, quiet)) {
            int a = in.available();
            if (a > 0) { byte[] b = new byte[a]; int k = in.read(b); if (k > 0) o.write(b, 0, k); quiet = System.currentTimeMillis() + 1500; }
            else try { Thread.sleep(20); } catch (InterruptedException e) { break; }
        }
        return new String(o.toByteArray(), StandardCharsets.ISO_8859_1).replaceAll("[^ -~\\r\\n]", "?").trim();
    }

    /** only the size (close the connection right after, as f3_flash.py does) */
    public long size(String path) throws IOException {
        drain(); send("061" + path + "\0");
        byte[] h = read(5, 30000);
        return (h[0] & 0xff) == 0x40 ? be(h, 1) : -1;
    }

    static long be(byte[] b, int o) { return ((b[o] & 0xffL) << 24) | ((b[o + 1] & 0xffL) << 16) | ((b[o + 2] & 0xffL) << 8) | (b[o + 3] & 0xffL); }
}
