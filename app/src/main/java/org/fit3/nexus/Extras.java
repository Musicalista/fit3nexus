package org.fit3.nexus;

import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.content.ClipData;
import android.content.Intent;
import android.media.MediaMetadataRetriever;
import android.net.Uri;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * What came from the other Fit3 projects into Nexus:
 *   - songs and podcasts on the watch (Fit3 Music): convert on the phone, send to /user/hub/s0..s7.f3s + musica.txt,
 *     played by the Music app of the NuttX interface in Bluetooth headphones;
 *   - the NuttX interface (step 5 of Fit3 Flash): sent to /user/nx/step5.nxf3 and run from RAM by the NuttX app
 *     on the watch (nothing is flashed);
 *   - the included watch apps (Active, NuttX loader) copied into the local library, installed with the usual flow.
 * Files are written over the Samsung software's file transfer (RFCOMM channel 29), only at those paths.
 */
final class Extras {
    static final int PICK_AUDIO = 41;
    static final String STEP5 = "/user/nx/step5.nxf3";

    final MainActivity a;
    final ExecutorService worker = Executors.newSingleThreadExecutor();
    final List<Uri> pending = new ArrayList<>();
    volatile boolean busy;

    Extras(MainActivity a) { this.a = a; }

    /* ---------- watch link ---------- */

    WatchLink open(String addr) throws IOException {
        BluetoothAdapter ad = BluetoothAdapter.getDefaultAdapter();
        if (ad == null || !ad.isEnabled()) throw new IOException("Bluetooth is off");
        try { ad.cancelDiscovery(); } catch (SecurityException ignored) { }
        BluetoothDevice d = ad.getRemoteDevice(addr);
        IOException last = null;
        for (String m : new String[]{"createInsecureRfcommSocket", "createRfcommSocket"}) {
            BluetoothSocket s = null;
            try {
                Method mm = d.getClass().getMethod(m, int.class);
                s = (BluetoothSocket) mm.invoke(d, 29);
                s.connect();
                return new WatchLink(s.getInputStream(), s.getOutputStream(), s);
            } catch (IOException ex) { last = ex; if (s != null) try { s.close(); } catch (IOException ignored) { } }
            catch (Exception ex) { last = new IOException(ex.toString()); }
        }
        try {                                                   /* the same serial service by its SDP record */
            BluetoothSocket s = d.createRfcommSocketToServiceRecord(Fit3Protocol.SERVICE);
            s.connect();
            return new WatchLink(s.getInputStream(), s.getOutputStream(), s);
        } catch (Exception ex) { if (last == null) last = new IOException(ex.toString()); }
        throw last;
    }

    interface WithWatch { void run(String addr); }

    void chooseWatch(WithWatch then) {
        BluetoothAdapter ad = BluetoothAdapter.getDefaultAdapter();
        if (ad == null) { a.status("This phone has no Bluetooth."); return; }
        List<String> names = new ArrayList<>(), addrs = new ArrayList<>();
        try { for (BluetoothDevice d : ad.getBondedDevices()) { names.add((d.getName() == null ? "?" : d.getName()) + "\n" + d.getAddress()); addrs.add(d.getAddress()); } }
        catch (SecurityException ex) { a.bluetoothPermission(); return; }
        if (addrs.isEmpty()) { a.status("Pair the watch with the phone first."); return; }
        new AlertDialog.Builder(a).setTitle("Which watch?").setItems(names.toArray(new String[0]), (dlg, i) -> then.run(addrs.get(i))).show();
    }

    void work(Runnable r) {
        if (busy) { a.status("Still working on the last request"); return; }
        busy = true;
        a.stopService(new Intent(a, MusicService.class));            /* one Bluetooth session at a time */
        worker.submit(() -> { try { r.run(); } finally { busy = false; } });
    }

    /* ---------- songs and podcasts ---------- */

    void pickAudio() {
        Intent it = new Intent(Intent.ACTION_OPEN_DOCUMENT); it.addCategory(Intent.CATEGORY_OPENABLE); it.setType("audio/*");
        it.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        a.startActivityForResult(it, PICK_AUDIO);
    }

    void onPicked(int res, Intent data) {
        if (res != MainActivity.RESULT_OK || data == null) return;
        pending.clear();
        if (data.getClipData() != null) { ClipData cd = data.getClipData(); for (int i = 0; i < cd.getItemCount(); i++) pending.add(cd.getItemAt(i).getUri()); }
        else if (data.getData() != null) pending.add(data.getData());
        if (pending.isEmpty()) return;
        String[] kinds = {"Songs (22 kHz stereo, about 1.3 MB a minute)", "Podcasts (11 kHz mono, about 0.33 MB a minute)", "Choose by length (over 15 minutes = podcast)"};
        new AlertDialog.Builder(a).setTitle(pending.size() + (pending.size() == 1 ? " file" : " files") + ": send as")
            .setItems(kinds, (d, which) -> chooseWatch(addr -> sendTracks(addr, new ArrayList<>(pending), which))).show();
    }

    static String mb(long b) { return String.format(Locale.ROOT, "%.1f MB", b / 1048576.0); }

    void sendTracks(String addr, List<Uri> uris, int mode) {
        work(() -> {
            Library lib = new Library(() -> open(addr));
            int done = 0;
            for (Uri u : uris) {
                String title = null, artist = null; long ms = 0;
                MediaMetadataRetriever r = new MediaMetadataRetriever();
                try { r.setDataSource(a, u); title = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE);
                      artist = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST);
                      String d = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION); ms = d == null ? 0 : Long.parseLong(d); }
                catch (Exception ignored) { } finally { try { r.release(); } catch (Exception ignored) { } }
                if (title == null || title.trim().isEmpty()) {
                    String s = u.getLastPathSegment(); if (s == null) s = "Track"; s = s.substring(s.lastIndexOf('/') + 1);
                    int dot = s.lastIndexOf('.'); title = dot > 0 ? s.substring(0, dot) : s;
                }
                int kind = mode == 0 ? F3s.KIND_SONG : mode == 1 ? F3s.KIND_PODCAST : (ms > 15 * 60 * 1000 ? F3s.KIND_PODCAST : F3s.KIND_SONG);
                String n = (done + 1) + "/" + uris.size() + " " + title;
                try {
                    a.status("Converting " + n + "…");
                    byte[] snd = F3s.convert(a, u, kind, null);
                    a.status("Sending " + n + " (" + mb(snd.length) + ")…");
                    final String fn = n;
                    lib.install(title, artist == null ? "" : artist, kind, (int) (ms / 1000), snd,
                        (d, t) -> a.status("Sending " + fn + ": " + mb(d) + " of " + mb(t)));
                    done++;
                } catch (IOException | RuntimeException ex) { a.status("Not sent: " + title + ": " + ex.getMessage()); return; }
            }
            a.status(done + (done == 1 ? " track is" : " tracks are") + " on the watch. On the watch: open Player (or Music in the NuttX interface).");
        });
    }

    /* ---------- headphones for the watch Player ---------- */

    void pickHeadset() {
        android.bluetooth.BluetoothAdapter ad = android.bluetooth.BluetoothAdapter.getDefaultAdapter();
        if (ad == null) { a.status("This phone has no Bluetooth."); return; }
        List<String> names = new ArrayList<>(), addrs = new ArrayList<>();
        try {
            for (android.bluetooth.BluetoothDevice d : ad.getBondedDevices()) {
                android.bluetooth.BluetoothClass k = d.getBluetoothClass();
                if (k != null && k.getMajorDeviceClass() != android.bluetooth.BluetoothClass.Device.Major.AUDIO_VIDEO) continue;
                names.add((d.getName() == null ? "?" : d.getName()) + "\n" + d.getAddress()); addrs.add(d.getAddress());
            }
        } catch (SecurityException ex) { a.status("Allow Bluetooth in Settings first."); return; }
        names.add("Look for headphones in pairing mode"); addrs.add("");
        new AlertDialog.Builder(a).setTitle("Which headphones?").setItems(names.toArray(new String[0]), (dlg, i) -> {
            if (addrs.get(i).isEmpty()) scanHeadset(ad);
            else { String n = names.get(i); saveHeadset(addrs.get(i), n.substring(0, n.indexOf('\n'))); }
        }).show();
    }

    void scanHeadset(android.bluetooth.BluetoothAdapter ad) {
        List<String> found = new ArrayList<>(), addrs = new ArrayList<>();
        android.widget.ArrayAdapter<String> aa = new android.widget.ArrayAdapter<>(a, android.R.layout.simple_list_item_1, found);
        AlertDialog dlg = new AlertDialog.Builder(a).setTitle("Searching… put the headphones in pairing mode")
            .setAdapter(aa, (d, i) -> { String n = found.get(i); saveHeadset(addrs.get(i), n.substring(0, n.indexOf('\n'))); })
            .setNegativeButton("Close", null).create();
        android.content.BroadcastReceiver rc = new Found(found, addrs, aa);
        a.registerReceiver(rc, new android.content.IntentFilter(android.bluetooth.BluetoothDevice.ACTION_FOUND));
        dlg.setOnDismissListener(d -> { try { ad.cancelDiscovery(); } catch (SecurityException ignored) { } try { a.unregisterReceiver(rc); } catch (Exception ignored) { } });
        try { ad.startDiscovery(); } catch (SecurityException ex) { a.status("Allow Bluetooth in Settings first."); }
        dlg.show();
    }

    /* static class: d8 rejects the constructor javac emits for inner classes */
    static final class Found extends android.content.BroadcastReceiver {
        final List<String> found, addrs; final android.widget.ArrayAdapter<String> aa;
        Found(List<String> f, List<String> ad, android.widget.ArrayAdapter<String> x) { found = f; addrs = ad; aa = x; }
        @Override public void onReceive(android.content.Context c, android.content.Intent it) {
            android.bluetooth.BluetoothDevice d = it.getParcelableExtra(android.bluetooth.BluetoothDevice.EXTRA_DEVICE);
            if (d == null || addrs.contains(d.getAddress())) return;
            android.bluetooth.BluetoothClass k = d.getBluetoothClass();
            if (k != null && k.getMajorDeviceClass() != android.bluetooth.BluetoothClass.Device.Major.AUDIO_VIDEO) return;
            String n; try { n = d.getName(); } catch (SecurityException ex) { n = null; }
            addrs.add(d.getAddress()); found.add((n == null ? "(no name)" : n) + "\n" + d.getAddress()); aa.notifyDataSetChanged();
        }
    }

    void saveHeadset(String hs, String name) {
        chooseWatch(addr -> work(() -> {
            try {
                a.status("Telling the watch about " + name + "…");
                new Library(() -> open(addr)).setHeadset(hs.toUpperCase(Locale.ROOT), name);
                a.status("Headphones saved: " + name + ". On the watch, open Player (put the headphones in pairing mode the first time).");
            } catch (IOException ex) { a.status("Not saved: " + ex.getMessage()); }
        }));
    }

    void listTracks() {
        chooseWatch(addr -> work(() -> {
            try {
                Library lib = new Library(() -> open(addr));
                a.status("Reading the list from the watch…");
                List<Library.Track> l = lib.list();
                if (l.isEmpty()) { a.status("No songs or podcasts on the watch yet."); return; }
                String[] items = new String[l.size()];
                long total = 0;
                for (int i = 0; i < l.size(); i++) {
                    Library.Track t = l.get(i); total += t.bytes;
                    items[i] = t.title + "\n" + (t.kind == 1 ? "Podcast" : "Song") + " · " + t.secs / 60 + ":" + String.format(Locale.ROOT, "%02d", t.secs % 60) + " · " + mb(t.bytes);
                }
                a.status(l.size() + " of " + Library.SLOTS + " slots used, " + mb(total) + ". Tap a track to delete it.");
                a.runOnUiThread(() -> new AlertDialog.Builder(a).setTitle("On the watch").setItems(items, (d, i) -> {
                    Library.Track t = l.get(i);
                    new AlertDialog.Builder(a).setMessage("Delete " + t.title + " from the watch?").setPositiveButton("Delete", (x, y) -> work(() -> {
                        try { lib.remove(t.slot); a.status("Deleted: " + t.title); } catch (IOException ex) { a.status("Not deleted: " + ex.getMessage()); }
                    })).setNegativeButton("Keep", null).show();
                }).setPositiveButton("Close", null).show());
            } catch (IOException ex) { a.status("Could not read the list: " + ex.getMessage()); }
        }));
    }

    /* ---------- NuttX interface ---------- */

    static byte[] asset(MainActivity a, String path) throws IOException {
        try (InputStream in = a.getAssets().open(path)) {
            ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[65536]; int n;
            while ((n = in.read(b)) > 0) o.write(b, 0, n);
            return o.toByteArray();
        }
    }

    void sendNuttx() {
        chooseWatch(addr -> work(() -> {
            try {
                byte[] img = asset(a, "nuttx/step5.nxf3");
                if (img.length < 16 || img[0] != 'N' || img[1] != 'X') throw new IOException("the NuttX image in this APK is not valid");
                a.status("Sending the NuttX interface (" + mb(img.length) + ")…");
                WatchLink l = open(addr);
                try { Library.pause(500); l.writeFile(STEP5, img, (d, t) -> a.status("Sending the NuttX interface: " + d / 1024 + " of " + t / 1024 + " KB")); }
                finally { l.close(); }
                Library.pause(2200);
                WatchLink l2 = open(addr); long got;
                try { Library.pause(500); got = l2.size(STEP5); } finally { l2.close(); }
                if (got != img.length) throw new IOException("the watch has " + got + " bytes, expected " + img.length);
                a.status("NuttX interface sent and checked. On the watch: open the NuttX app (install it from Apps > Add included apps), go to step 5, tap Start. It runs from RAM only; restart returns to the Samsung software.");
            } catch (IOException ex) { a.status("Not sent: " + ex.getMessage()); }
        }));
    }

    /* ---------- watch faces ---------- */
    /* The watch's own installer for faces: the face file (the OPPO v4 package Galaxy Wearable sends) goes to
     * /user/wf/<name> (= /nand/user/wf on the watch), then the command AT^WF_ADD=<name> makes the firmware check it,
     * unpack it into its face folder, add it to its list of faces and delete the file. Nothing else is written. */
    static final String FACE_NAME = "f3nexus.bin", FACE_PATH = "/user/wf/" + FACE_NAME;

    void installFace(java.io.File f) {
        if (f == null) { a.status("Choose a face first (My faces)"); return; }
        final byte[] b;
        try (InputStream in = new java.io.FileInputStream(f)) {
            b = FaceLibrary.read(in);
            if (!f.getName().equals(FaceLibrary.hash(b) + ".bin")) throw new IOException("the file changed");
            FaceFormat.inspect(b);                                    /* OPPO v4 with valid checksums, or an exception */
            if (b.length > 4_000_000) throw new IOException("larger than the watch accepts (4 MB)");
        } catch (Exception e) { a.status("Face refused: " + e.getMessage()); return; }
        chooseWatch(addr -> work(() -> {
            try {
                a.status("Sending the face (" + mb(b.length) + ")…");
                WatchLink l = open(addr);
                try { Library.pause(500); l.writeFile(FACE_PATH, b, (d, t) -> a.status("Sending the face: " + d / 1024 + " of " + t / 1024 + " KB")); }
                catch (IOException e) { throw new IOException(e.getMessage() + " (the folder /user/wf is made when the first face is installed with Galaxy Wearable)"); }
                finally { l.close(); }
                Library.pause(2200);
                WatchLink l2 = open(addr); long got;
                try { Library.pause(500); got = l2.size(FACE_PATH); } finally { l2.close(); }
                if (got != b.length) throw new IOException("the watch has " + got + " bytes, expected " + b.length);
                a.status("Installing the face on the watch…");
                Library.pause(2200);
                WatchLink l3 = open(addr); String ans;
                try { Library.pause(500); ans = l3.command("00AT^WF_ADD=" + FACE_NAME, 20000); } finally { l3.close(); }
                if (ans.contains("WF ADD SUCCESS")) {
                    /* make it the face in use: AT^WF_SET=<id>,<style>=1 (handler 0x2c101944: id from the package, style 0..9) */
                    int uid = FaceFormat.uniqueId(b);
                    a.status("Face installed (id " + uid + "). Putting it on…");
                    Library.pause(2200);
                    WatchLink l4 = open(addr); String set;
                    try { Library.pause(500); set = l4.command("00AT^WF_SET=" + uid + ",0=1", 10000); } finally { l4.close(); }
                    if (set.contains("SET WF OK")) a.status("Face installed and in use.");
                    else a.status("Face installed (id " + uid + "), but the watch did not switch to it (" + (set.isEmpty() ? "no answer" : set) + "). Touch and hold the face on the watch and pick it.");
                }
                else if (ans.contains("fail") || ans.contains("ERROR")) a.status("The watch refused the face: " + ans);
                else a.status("Face sent; the watch did not confirm (" + (ans.isEmpty() ? "no answer" : ans) + "). Touch and hold the face on the watch to see if it is in the list.");
            } catch (IOException ex) { a.status("Face not installed: " + ex.getMessage()); }
        }));
    }

    /* ---------- included watch apps ---------- */

    /** picks an included app (apps/<file> in the APK) and opens the usual install flow for it */
    void installIncluded(String file) {
        try (InputStream in = a.getAssets().open("apps/" + file)) {
            F3x app = F3x.read(in); a.saveLocal(app); a.selected = app;
            a.status(app.description());
            a.chooseInstall();
        } catch (Exception e) { a.status("Could not open the included app: " + e.getMessage()); }
    }

    void addIncludedApps() {
        try {
            String[] files = a.getAssets().list("apps");
            int count = 0; StringBuilder names = new StringBuilder();
            if (files != null) for (String name : files) {
                if (!name.matches("[a-z0-9]+\\.f3x")) continue;
                try (InputStream in = a.getAssets().open("apps/" + name)) { F3x app = F3x.read(in); a.saveLocal(app); count++; names.append(names.length() > 0 ? ", " : "").append(app.name); }
            }
            a.status(count == 0 ? "No apps in this APK." : "Added to the library: " + names + ". Install them with \"Install chosen app\".");
        } catch (Exception e) { a.status("Could not add the included apps: " + e.getMessage()); }
    }
}
