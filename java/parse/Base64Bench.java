/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/parse/Base64Bench.vex (999,999B encode+decode).
 */

public class Base64Bench {
    public static long run(byte[] raw, byte[] enc, byte[] dec, byte[] lut, byte[] rev) {
        final int n = raw.length;
        final int encLen = enc.length;
        for (int r = 0, w = 0; r + 2 < n; r += 3, w += 4) {
            int v = ((raw[r] & 0xFF) << 16) | ((raw[r + 1] & 0xFF) << 8) | (raw[r + 2] & 0xFF);
            enc[w] = lut[(v >>> 18) & 63];
            enc[w + 1] = lut[(v >>> 12) & 63];
            enc[w + 2] = lut[(v >>> 6) & 63];
            enc[w + 3] = lut[v & 63];
        }
        for (int r = 0, w = 0; r + 3 < encLen; r += 4, w += 3) {
            int v = ((rev[enc[r] & 0xFF] & 0xFF) << 18)
                    | ((rev[enc[r + 1] & 0xFF] & 0xFF) << 12)
                    | ((rev[enc[r + 2] & 0xFF] & 0xFF) << 6)
                    | (rev[enc[r + 3] & 0xFF] & 0xFF);
            dec[w] = (byte) ((v >>> 16) & 255);
            dec[w + 1] = (byte) ((v >>> 8) & 255);
            dec[w + 2] = (byte) (v & 255);
        }
        long acc = 0L;
        for (int i = 0; i < n; i++) {
            acc += (dec[i] & 0xFFL);
        }
        for (int i = 0; i < encLen; i++) {
            acc ^= ((enc[i] & 0xFFL) << (i & 31));
        }
        return acc;
    }

    public static long run() {
        final int n = 999_999;
        final int encLen = (n / 3) * 4;
        byte[] raw = new byte[n];
        byte[] enc = new byte[encLen];
        byte[] dec = new byte[n];
        byte[] lut = new byte[64];
        byte[] rev = new byte[256];
        for (int i = 0; i < 26; i++) {
            lut[i] = (byte) (65 + i);
            lut[26 + i] = (byte) (97 + i);
        }
        for (int i = 0; i < 10; i++) {
            lut[52 + i] = (byte) (48 + i);
        }
        lut[62] = 43;
        lut[63] = 47;
        for (int i = 0; i < 64; i++) {
            rev[lut[i] & 0xFF] = (byte) i;
        }
        for (int i = 0; i < n; i++) {
            raw[i] = (byte) ((i * 53 + 17) & 255);
        }
        return run(raw, enc, dec, lut, rev);
    }

    public static void main(String[] args) {
        final int n = 999_999;
        final int encLen = (n / 3) * 4;
        byte[] raw = new byte[n];
        byte[] enc = new byte[encLen];
        byte[] dec = new byte[n];
        byte[] lut = new byte[64];
        byte[] rev = new byte[256];
        for (int i = 0; i < 26; i++) {
            lut[i] = (byte) (65 + i);
            lut[26 + i] = (byte) (97 + i);
        }
        for (int i = 0; i < 10; i++) {
            lut[52 + i] = (byte) (48 + i);
        }
        lut[62] = 43;
        lut[63] = 47;
        for (int i = 0; i < 64; i++) {
            rev[lut[i] & 0xFF] = (byte) i;
        }
        for (int i = 0; i < n; i++) {
            raw[i] = (byte) ((i * 53 + 17) & 255);
        }
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sink ^= run(raw, enc, dec, lut, rev);
        }
        long t0 = System.nanoTime();
        for (int r = 0, w = 0; r + 2 < n; r += 3, w += 4) {
            int v = ((raw[r] & 0xFF) << 16) | ((raw[r + 1] & 0xFF) << 8) | (raw[r + 2] & 0xFF);
            enc[w] = lut[(v >>> 18) & 63];
            enc[w + 1] = lut[(v >>> 12) & 63];
            enc[w + 2] = lut[(v >>> 6) & 63];
            enc[w + 3] = lut[v & 63];
        }
        for (int r = 0, w = 0; r + 3 < encLen; r += 4, w += 3) {
            int v = ((rev[enc[r] & 0xFF] & 0xFF) << 18)
                    | ((rev[enc[r + 1] & 0xFF] & 0xFF) << 12)
                    | ((rev[enc[r + 2] & 0xFF] & 0xFF) << 6)
                    | (rev[enc[r + 3] & 0xFF] & 0xFF);
            dec[w] = (byte) ((v >>> 16) & 255);
            dec[w + 1] = (byte) ((v >>> 8) & 255);
            dec[w + 2] = (byte) (v & 255);
        }
        long elapsedNs = System.nanoTime() - t0;
        long acc = 0L;
        for (int i = 0; i < n; i++) {
            acc += (dec[i] & 0xFFL);
        }
        for (int i = 0; i < encLen; i++) {
            acc ^= ((enc[i] & 0xFFL) << (i & 31));
        }
        if (sink == 0x123456789abcdef0L) {
            System.err.println(sink);
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(acc));
    }
}
