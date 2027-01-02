/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/crypto/XxHashBench.vex (1M u64 XXH64).
 */

public class XxHashBench {
    public static long run(long[] words, int n) {
        final long p1 = 0x9E3779B185EBCA87L;
        final long p2 = 0xC2B2AE3D27D4EB4FL;
        final long p3 = 0x165667B19E3779F9L;
        final long p4 = 0x85EBCA77C2B2AE63L;
        final long seed = 0x123456789ABCDEF0L;

        long v1 = seed + p1 + p2;
        long v2 = seed + p2;
        long v3 = seed;
        long v4 = seed - p1;

        for (int i = 0; i + 3 < n; i += 4) {
            v1 = Long.rotateLeft(v1 + words[i] * p2, 31) * p1;
            v2 = Long.rotateLeft(v2 + words[i + 1] * p2, 31) * p1;
            v3 = Long.rotateLeft(v3 + words[i + 2] * p2, 31) * p1;
            v4 = Long.rotateLeft(v4 + words[i + 3] * p2, 31) * p1;
        }

        long h = Long.rotateLeft(v1, 1) + Long.rotateLeft(v2, 7)
                + Long.rotateLeft(v3, 12) + Long.rotateLeft(v4, 18);
        h = (h ^ (Long.rotateLeft(v1 * p2, 31) * p1)) * p1 + p4;
        h = (h ^ (Long.rotateLeft(v2 * p2, 31) * p1)) * p1 + p4;
        h = (h ^ (Long.rotateLeft(v3 * p2, 31) * p1)) * p1 + p4;
        h = (h ^ (Long.rotateLeft(v4 * p2, 31) * p1)) * p1 + p4;
        h += (long) n * 8L;
        h = (h ^ (h >>> 33)) * p2;
        h = (h ^ (h >>> 29)) * p3;
        h ^= h >>> 32;
        return h;
    }

    public static long run() {
        final int n = 1_000_000;
        long[] words = new long[n];
        for (int i = 0; i < n; i++) {
            words[i] = (long) i * 0x9E3779B185EBCA87L + 0xC2B2AE3D27D4EB4FL;
        }
        return run(words, n);
    }

    public static void main(String[] args) {
        final int n = 1_000_000;
        long[] words = new long[n];
        for (int i = 0; i < n; i++) {
            words[i] = (long) i * 0x9E3779B185EBCA87L + 0xC2B2AE3D27D4EB4FL;
        }
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sink ^= run(words, n);
        }
        long t0 = System.nanoTime();
        long check = run(words, n);
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789abcdef0L) {
            System.err.println(sink);
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
