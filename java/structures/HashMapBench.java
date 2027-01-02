/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/structures/HashMapBench.vex (1,000,000 ops).
 */

import java.util.Arrays;

public class HashMapBench {
    private static final int CAP = 1_048_576;
    private static final int MASK = CAP - 1;
    private static final long[] KEYS = new long[CAP];
    private static final long[] VALS = new long[CAP];

    private static long runTable(long[] keys, long[] vals, int mask) {
        for (int i = 0; i < 500_000; i++) {
            long k = (long) i * 2654435761L + 1L;
            long v = (long) i * 17L + 3L;
            int idx = (int) ((k ^ (k >>> 16)) & (long) mask);
            while (keys[idx] != 0L && keys[idx] != k) {
                idx = (idx + 1) & mask;
            }
            keys[idx] = k;
            vals[idx] = v;
        }
        long foundSum = 0L;
        for (int i = 0; i < 500_000; i++) {
            long k = (long) i * 2654435761L + 1L;
            int idx = (int) ((k ^ (k >>> 16)) & (long) mask);
            while (keys[idx] != 0L) {
                if (keys[idx] == k) {
                    foundSum += vals[idx];
                    break;
                }
                idx = (idx + 1) & mask;
            }
        }
        return foundSum;
    }

    public static long run() {
        Arrays.fill(KEYS, 0L);
        return runTable(KEYS, VALS, MASK);
    }

    public static void main(String[] args) {
        long sink = 0L;
        for (int w = 0; w < 3; w++) {
            Arrays.fill(KEYS, 0L);
            sink ^= runTable(KEYS, VALS, MASK);
        }
        Arrays.fill(KEYS, 0L);
        long t0 = System.nanoTime();
        long check = runTable(KEYS, VALS, MASK);
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789ABCDEFL && check == 0L) {
            System.err.println("unreachable");
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
