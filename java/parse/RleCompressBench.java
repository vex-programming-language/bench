/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/parse/RleCompressBench.vex (1M bytes RLE).
 */

public class RleCompressBench {
    public static long run(byte[] src, byte[] comp, byte[] dst) {
        final int n = src.length;
        int i = 0;
        int cLen = 0;
        while (i < n) {
            byte val = src[i];
            int run = 1;
            while (i + run < n && run < 255 && src[i + run] == val) {
                run++;
            }
            comp[cLen] = (byte) run;
            comp[cLen + 1] = val;
            cLen += 2;
            i += run;
        }

        int dPos = 0;
        for (int cPos = 0; cPos + 1 < cLen; cPos += 2) {
            int run = comp[cPos] & 0xFF;
            byte val = comp[cPos + 1];
            for (int k = 0; k < run && dPos < n; k++) {
                dst[dPos++] = val;
            }
        }

        long acc = (long) cLen * 1000003L + (long) dPos;
        for (int k = 0; k < n; k++) {
            acc += (dst[k] & 0xFFL);
        }
        return acc;
    }

    static byte[] buildSrc(int n) {
        byte[] src = new byte[n];
        int pos = 0;
        int seed = 1;
        while (pos < n) {
            int runLen = (seed % 12) + 1;
            byte val = (byte) ((seed * 37) & 255);
            for (int k = 0; k < runLen && pos < n; k++) {
                src[pos++] = val;
            }
            seed++;
        }
        return src;
    }

    public static long run() {
        final int n = 1_000_000;
        return run(buildSrc(n), new byte[n * 2], new byte[n]);
    }

    public static void main(String[] args) {
        final int n = 1_000_000;
        byte[] src = buildSrc(n);
        byte[] comp = new byte[n * 2];
        byte[] dst = new byte[n];
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sink ^= run(src, comp, dst);
        }
        long t0 = System.nanoTime();
        long check = run(src, comp, dst);
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789abcdef0L) {
            System.err.println(sink);
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
