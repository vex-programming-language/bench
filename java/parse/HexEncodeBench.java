/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/parse/HexEncodeBench.vex (1M bytes hex encode+decode).
 */

public class HexEncodeBench {
    public static void kernel(byte[] raw, byte[] hex, byte[] dec, byte[] lut, byte[] rev) {
        final int n = raw.length;
        for (int i = 0; i < n; i++) {
            int b = raw[i] & 0xFF;
            int o = i * 2;
            hex[o] = lut[(b >>> 4) & 15];
            hex[o + 1] = lut[b & 15];
        }
        for (int i = 0; i < n; i++) {
            int o = i * 2;
            int hi = rev[hex[o] & 0xFF] & 0xFF;
            int lo = rev[hex[o + 1] & 0xFF] & 0xFF;
            dec[i] = (byte) ((hi << 4) | lo);
        }
    }

    static long checksum(byte[] dec, byte[] hex) {
        long acc = 0L;
        for (int i = 0; i < dec.length; i++) {
            acc += (dec[i] & 0xFFL);
        }
        for (int i = 0; i < hex.length; i++) {
            acc ^= ((hex[i] & 0xFFL) << (i & 31));
        }
        return acc;
    }

    public static long run() {
        final int n = 1_000_000;
        byte[] raw = new byte[n];
        byte[] hex = new byte[n * 2];
        byte[] dec = new byte[n];
        byte[] lut = new byte[16];
        byte[] rev = new byte[256];
        for (int i = 0; i < 10; i++) {
            lut[i] = (byte) (48 + i);
        }
        for (int i = 0; i < 6; i++) {
            lut[10 + i] = (byte) (97 + i);
        }
        for (int i = 0; i < 16; i++) {
            rev[lut[i] & 0xFF] = (byte) i;
        }
        for (int i = 0; i < n; i++) {
            raw[i] = (byte) ((i * 73 + 29) & 255);
        }
        kernel(raw, hex, dec, lut, rev);
        return checksum(dec, hex);
    }

    public static void main(String[] args) {
        final int n = 1_000_000;
        byte[] raw = new byte[n];
        byte[] hex = new byte[n * 2];
        byte[] dec = new byte[n];
        byte[] lut = new byte[16];
        byte[] rev = new byte[256];
        for (int i = 0; i < 10; i++) {
            lut[i] = (byte) (48 + i);
        }
        for (int i = 0; i < 6; i++) {
            lut[10 + i] = (byte) (97 + i);
        }
        for (int i = 0; i < 16; i++) {
            rev[lut[i] & 0xFF] = (byte) i;
        }
        for (int i = 0; i < n; i++) {
            raw[i] = (byte) ((i * 73 + 29) & 255);
        }
        for (int w = 0; w < 5; w++) {
            kernel(raw, hex, dec, lut, rev);
        }
        long t0 = System.nanoTime();
        kernel(raw, hex, dec, lut, rev);
        long elapsedNs = System.nanoTime() - t0;
        long acc = checksum(dec, hex);
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(acc));
    }
}
