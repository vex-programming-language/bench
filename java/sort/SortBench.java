/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/sort/SortBench.vex (1,000,000 u32 radix sort).
 */

public class SortBench {
    private static void radixPass(int[] src, int[] dst, int[] counts, int n, int shift) {
        for (int b = 0; b < 256; b++) {
            counts[b] = 0;
        }
        for (int i = 0; i < n; i++) {
            int bucket = (src[i] >>> shift) & 255;
            counts[bucket] += 1;
        }
        int sum = 0;
        for (int b = 0; b < 256; b++) {
            int c = counts[b];
            counts[b] = sum;
            sum += c;
        }
        for (int i = 0; i < n; i++) {
            int v = src[i];
            int bucket = (v >>> shift) & 255;
            int pos = counts[bucket];
            dst[pos] = v;
            counts[bucket] = pos + 1;
        }
    }

    public static void main(String[] args) {
        final int n = 1_000_000;
        int[] a = new int[n];
        int[] b = new int[n];
        int[] counts = new int[256];

        int x = (int) 2463534242L;
        for (int i = 0; i < n; i++) {
            x ^= x << 13;
            x ^= x >>> 17;
            x ^= x << 5;
            a[i] = x;
        }

        long t0 = System.nanoTime();
        radixPass(a, b, counts, n, 0);
        radixPass(b, a, counts, n, 8);
        radixPass(a, b, counts, n, 16);
        radixPass(b, a, counts, n, 24);
        long elapsedNs = System.nanoTime() - t0;

        boolean sorted = true;
        for (int i = 1; i < n; i++) {
            if (Integer.compareUnsigned(a[i], a[i - 1]) < 0) {
                sorted = false;
                break;
            }
        }
        long check = Integer.toUnsignedLong(a[0])
                   + Integer.toUnsignedLong(a[500_000])
                   + Integer.toUnsignedLong(a[999_999]);
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
        if (!sorted) {
            System.exit(1);
        }
    }
}
