/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/lang/BoundsCheckBench.vex (1M loads).
 */

public final class BoundsCheckBench {
    private static long sumBounded(long[] arr, int n) {
        long acc = 0L;
        for (int i = 0; i < n; i++) {
            acc += arr[i];
        }
        return acc;
    }

    public static void main(String[] args) {
        final int n = 500000;
        long[] buf = new long[n];
        for (int i = 0; i < n; i++) {
            buf[i] = (long) i * 13L + 7L;
        }

        long t0 = System.nanoTime();
        long checkedSum = sumBounded(buf, n);
        long boundedSum = sumBounded(buf, n);
        long elapsedNs = System.nanoTime() - t0;

        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(checkedSum + boundedSum));
    }
}
