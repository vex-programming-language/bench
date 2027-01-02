/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/parse/Lz77Bench.vex (1M bytes LZ77 match finder).
 */

import java.util.Arrays;

public class Lz77Bench {
    public static long run(byte[] buf, int[] head) {
        final int n = buf.length;
        Arrays.fill(head, 0);
        long matches = 0L;
        long matchedBytes = 0L;
        long literals = 0L;
        int i = 0;
        while (i + 3 < n) {
            long h = ((((buf[i] & 0xFFL) << 8) ^ ((buf[i + 1] & 0xFFL) << 4) ^ (buf[i + 2] & 0xFFL))
                    * 2654435761L) >>> 20;
            int slot = (int) (h & 4095L);
            int prev = head[slot];
            head[slot] = i;
            if (prev > 0 && i > prev && (i - prev) <= 4095) {
                int m = 0;
                while (m < 18 && i + m < n && buf[prev + m] == buf[i + m]) {
                    m++;
                }
                if (m >= 3) {
                    matches++;
                    matchedBytes += m;
                    i += m;
                } else {
                    literals++;
                    i++;
                }
            } else {
                literals++;
                i++;
            }
        }
        return (matches * 1000003L) ^ (matchedBytes * 131L) ^ literals;
    }

    static byte[] buildBuf(int n) {
        byte[] buf = new byte[n];
        for (int i = 0; i < n; i++) {
            int block = i >>> 6;
            int off = i & 63;
            buf[i] = (byte) (65 + ((off * 3 + (block & 7)) & 31));
        }
        return buf;
    }

    public static long run() {
        return run(buildBuf(1_000_000), new int[4096]);
    }

    public static void main(String[] args) {
        byte[] buf = buildBuf(1_000_000);
        int[] head = new int[4096];
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sink ^= run(buf, head);
        }
        long t0 = System.nanoTime();
        long check = run(buf, head);
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789abcdef0L) {
            System.err.println(sink);
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
