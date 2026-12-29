/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/structures/HashMapBench.vex (1,000,000 ops).
 */

public class HashMapBench {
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

    public static void main(String[] args) {
        final int cap = 1_048_576;
        final int mask = cap - 1;
        long[] keys = new long[cap];
        long[] vals = new long[cap];

        long t0 = System.nanoTime();
        long check = runTable(keys, vals, mask);
        long elapsedNs = System.nanoTime() - t0;

        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
