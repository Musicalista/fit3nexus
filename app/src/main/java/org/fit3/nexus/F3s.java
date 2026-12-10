package org.fit3.nexus;

import android.content.Context;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.net.Uri;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Any audio file the phone can play -> F3S1, the format the NuttX Music app reads (apps/fit3ui/music.inc):
 *   "F3S1", u32 rate, u8 channels, u8 kind, u16 block frames, u32 total frames, 16 zero bytes,
 *   then blocks: per channel i16 predictor, u8 step index, u8 0; frames*channels IMA ADPCM nibbles, low first.
 * Same encoder as tools/music/mkf3s.py in the NuttX tree.
 */
final class F3s {
    interface Progress { void at(long doneMs, long totalMs); }

    static final int BF = 2048;
    static final int KIND_SONG = 0, KIND_PODCAST = 1;

    /** song: 22050 Hz stereo (~1.3 MB a minute); podcast: 11025 Hz mono (~0.33 MB a minute) */
    static int rateFor(int kind) { return kind == KIND_PODCAST ? 11025 : 22050; }
    static int channelsFor(int kind) { return kind == KIND_PODCAST ? 1 : 2; }
    static long bytesFor(int kind, long ms) {
        int r = rateFor(kind), c = channelsFor(kind);
        long frames = ms * r / 1000, blocks = (frames + BF - 1) / BF;
        return 32 + blocks * (4L * c + BF * c / 2);
    }

    static final int[] STEP = {7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 21, 23, 25, 28, 31, 34, 37, 41, 45, 50, 55, 60, 66, 73, 80, 88, 97, 107, 118,
        130, 143, 157, 173, 190, 209, 230, 253, 279, 307, 337, 371, 408, 449, 494, 544, 598, 658, 724, 796, 876, 963, 1060,
        1166, 1282, 1411, 1552, 1707, 1878, 2066, 2272, 2499, 2749, 3024, 3327, 3660, 4026, 4428, 4871, 5358, 5894, 6484,
        7132, 7845, 8630, 9493, 10442, 11487, 12635, 13899, 15289, 16818, 18500, 20350, 22385, 24623, 27086, 29794, 32767};
    static final int[] IDX = {-1, -1, -1, -1, 2, 4, 6, 8, -1, -1, -1, -1, 2, 4, 6, 8};

    /** ADPCM encoder that takes samples one at a time and writes whole blocks */
    static final class Encoder {
        final int ch, rate, kind; final ByteArrayOutputStream out = new ByteArrayOutputStream();
        final short[] blk; int n; long total; final int[] pred, idx;
        Encoder(int rate, int ch, int kind) {
            this.rate = rate; this.ch = ch; this.kind = kind; blk = new short[BF * ch]; pred = new int[ch]; idx = new int[ch];
            out.write(new byte[32], 0, 32);
        }
        void add(short[] frame) { System.arraycopy(frame, 0, blk, n * ch, ch); n++; total++; if (n == BF) flush(); }
        private int nib(int s, int c) {
            int step = STEP[idx[c]], diff = s - pred[c], nib = 0, vd = step >> 3;
            if (diff < 0) { nib = 8; diff = -diff; }
            if (diff >= step) { nib |= 4; diff -= step; vd += step; }
            step >>= 1;
            if (diff >= step) { nib |= 2; diff -= step; vd += step; }
            step >>= 1;
            if (diff >= step) { nib |= 1; vd += step; }
            int p = (nib & 8) != 0 ? pred[c] - vd : pred[c] + vd;
            pred[c] = Math.max(-32768, Math.min(32767, p));
            idx[c] = Math.max(0, Math.min(88, idx[c] + IDX[nib]));
            return nib;
        }
        private void flush() {
            if (n == 0) return;
            for (int i = n * ch; i < BF * ch; i++) blk[i] = 0;
            for (int c = 0; c < ch; c++) {
                pred[c] = blk[c];
                out.write(pred[c] & 0xff); out.write((pred[c] >> 8) & 0xff); out.write(idx[c]); out.write(0);
            }
            int lo = -1;
            for (int i = 0; i < BF * ch; i++) {
                int v = nib(blk[i], i % ch);
                if (lo < 0) lo = v; else { out.write(lo | (v << 4)); lo = -1; }
            }
            n = 0;
        }
        byte[] finish() {
            flush();
            byte[] b = out.toByteArray();
            ByteBuffer h = ByteBuffer.wrap(b, 0, 32).order(ByteOrder.LITTLE_ENDIAN);
            h.put((byte) 'F').put((byte) '3').put((byte) 'S').put((byte) '1');
            h.putInt(rate); h.put((byte) ch); h.put((byte) kind); h.putShort((short) BF); h.putInt((int) total);
            return b;
        }
    }

    /** decode with the phone's codecs, mix to the target channels, resample (linear), encode */
    static byte[] convert(Context ctx, Uri uri, int kind, Progress p) throws IOException {
        int outRate = rateFor(kind), outCh = channelsFor(kind);
        MediaExtractor ex = new MediaExtractor();
        ex.setDataSource(ctx, uri, null);
        int track = -1; MediaFormat fmt = null;
        for (int i = 0; i < ex.getTrackCount(); i++) {
            MediaFormat f = ex.getTrackFormat(i);
            String m = f.getString(MediaFormat.KEY_MIME);
            if (m != null && m.startsWith("audio/")) { track = i; fmt = f; break; }
        }
        if (track < 0) { ex.release(); throw new IOException("no audio in this file"); }
        ex.selectTrack(track);
        long durUs = fmt.containsKey(MediaFormat.KEY_DURATION) ? fmt.getLong(MediaFormat.KEY_DURATION) : 0;
        MediaCodec dec = MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME));
        dec.configure(fmt, null, null, 0);
        dec.start();
        Encoder enc = new Encoder(outRate, outCh, kind);
        int inRate = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE), inCh = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
        double pos = 0, step = 0;                          /* resampler: position in input frames */
        float[] prev = new float[2], cur = new float[2]; long inFrames = 0;
        boolean haveFrame = false;
        short[] frame = new short[outCh];
        MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
        boolean inEnd = false, outEnd = false;
        try {
            while (!outEnd) {
                if (!inEnd) {
                    int ib = dec.dequeueInputBuffer(10000);
                    if (ib >= 0) {
                        ByteBuffer buf = dec.getInputBuffer(ib);
                        int sz = ex.readSampleData(buf, 0);
                        if (sz < 0) { dec.queueInputBuffer(ib, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); inEnd = true; }
                        else { dec.queueInputBuffer(ib, 0, sz, ex.getSampleTime(), 0); ex.advance(); }
                    }
                }
                int ob = dec.dequeueOutputBuffer(info, 10000);
                if (ob == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    MediaFormat of = dec.getOutputFormat();
                    inRate = of.getInteger(MediaFormat.KEY_SAMPLE_RATE); inCh = of.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
                    continue;
                }
                if (ob < 0) continue;
                if (step == 0) step = (double) inRate / outRate;
                ByteBuffer o = dec.getOutputBuffer(ob);
                o.position(info.offset); o.limit(info.offset + info.size);
                java.nio.ShortBuffer sb = o.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
                int frames = sb.remaining() / inCh;
                for (int f = 0; f < frames; f++) {
                    float l = sb.get(f * inCh), r = inCh > 1 ? sb.get(f * inCh + 1) : l;
                    prev[0] = cur[0]; prev[1] = cur[1];
                    cur[0] = l; cur[1] = r;
                    if (!haveFrame) { prev[0] = l; prev[1] = r; haveFrame = true; }
                    /* output frames that fall between input frame inFrames-1 and inFrames */
                    while (pos <= inFrames) {
                        double t = pos - (inFrames - 1); if (t < 0) t = 0;
                        float a = (float) (prev[0] + (cur[0] - prev[0]) * t), b = (float) (prev[1] + (cur[1] - prev[1]) * t);
                        if (outCh == 1) frame[0] = clip((a + b) / 2);
                        else { frame[0] = clip(a); frame[1] = clip(b); }
                        enc.add(frame);
                        pos += step;
                    }
                    inFrames++;
                }
                dec.releaseOutputBuffer(ob, false);
                if (p != null && durUs > 0) p.at(info.presentationTimeUs / 1000, durUs / 1000);
                if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outEnd = true;
            }
        } finally {
            try { dec.stop(); } catch (Exception ignored) { }
            dec.release(); ex.release();
        }
        return enc.finish();
    }

    static short clip(float v) { return (short) Math.max(-32768, Math.min(32767, Math.round(v))); }
}
