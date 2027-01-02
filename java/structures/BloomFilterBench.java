/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/structures/BloomFilterBench.vex (1M ops).
 */

import java.util.Arrays;

public class BloomFilterBench {
    public static long run(long[] bits) {
        final int inserts = 250_000;
        final int queries = 750_000;
        Arrays.fill(bits, 0L);

        for (int i = 0; i < inserts; i++) {
            long k = (long) i * 2654435761L + 17L;
            long h1 = (k ^ (k >>> 30)) * 0xBF58476D1CE4E5B9L;
            long h2 = (h1 ^ (h1 >>> 27)) * 0x94D049BB133111EBL;
            long h3 = h2 ^ (h2 >>> 31);
            bits[(int) ((h1 >>> 6) & 16383L)] |= 1L << (h1 & 63L);
            bits[(int) ((h2 >>> 6) & 16383L)] |= 1L << (h2 & 63L);
            bits[(int) ((h3 >>> 6) & 16383L)] |= 1L << (h3 & 63L);
        }

        long positives = 0L;
        for (int i = 0; i < queries; i++) {
            long k = (long) (i & 524287) * 2654435761L + 17L;
            long h1 = (k ^ (k >>> 30)) * 0xBF58476D1CE4E5B9L;
            long h2 = (h1 ^ (h1 >>> 27)) * 0x94D049BB133111EBL;
            long h3 = h2 ^ (h2 >>> 31);
            long m1 = (bits[(int) ((h1 >>> 6) & 16383L)] >>> (h1 & 63L)) & 1L;
            long m2 = (bits[(int) ((h2 >>> 6) & 16383L)] >>> (h2 & 63L)) & 1L;
            long m3 = (bits[(int) ((h3 >>> 6) & 16383L)] >>> (h3 & 63L)) & 1L;
            if ((m1 & m2 & m3) == 1L) {
                positives++;
            }
        }

        long wordXor = 0L;
        for (long w : bits) {
            wordXor ^= w;
        }
        return wordXor ^ (positives * 1000003L);
    }

    public static long run() {
        return run(new long[16384]);
    }

    public static void main(String[] args) {
        long[] bits = new long[16384];
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sink ^= run(bits);
        }
        long t0 = System.nanoTime();
        long check = run(bits);
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789abcdef0L) {
            System.err.println(sink);
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
