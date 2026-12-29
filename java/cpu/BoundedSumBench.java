/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/cpu/BoundedSumBench.vex.
 */

public final class BoundedSumBench {
    private static long sumBounded(int[] arr, int n) {
        long total = 0L;
        for (int i = 0; i < n; i++) {
            total += arr[i];
        }
        return total;
    }

    public static void main(String[] args) {
        final int n = 65536;
        int[] buf = new int[n];
        for (int i = 0; i < n; i++) {
            buf[i] = (i * 7 + 3) & 1023;
        }

        long t0 = System.nanoTime();
        long acc = 0L;
        for (int rep = 0; rep < 256; rep++) {
            acc += sumBounded(buf, n);
        }

        float v0 = 0.0f, v1 = 0.0f, v2 = 0.0f, v3 = 0.0f;
        for (int j = 0; j < 2000000; j++) {
            v0 += 0.25f;
            v1 += 0.5f;
            v2 += 0.75f;
            v3 += 1.0f;
        }
        long elapsedNs = System.nanoTime() - t0;

        long vecSum = (long) v0 + (long) v1 + (long) v2 + (long) v3;
        System.out.println(elapsedNs);
        System.out.println(acc + vecSum);
    }
}
