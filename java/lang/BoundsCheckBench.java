/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/lang/BoundsCheckBench.vex (1M loads).
 */

public final class BoundsCheckBench {
    private static final int N = 500000;
    private static final long[] BUF = new long[N];

    static {
        for (int i = 0; i < N; i++) {
            BUF[i] = (long) i * 13L + 7L;
        }
    }

    private static long sumBounded(long[] arr, int n) {
        long acc = 0L;
        for (int i = 0; i < n; i++) {
            acc += arr[i];
        }
        return acc;
    }

    public static long run() {
        long checkedSum = sumBounded(BUF, N);
        long boundedSum = sumBounded(BUF, N);
        return checkedSum + boundedSum;
    }

    public static void main(String[] args) {
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sink ^= run();
        }
        long t0 = System.nanoTime();
        long check = run();
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789ABCDEFL && check == 0L) {
            System.err.println("unreachable");
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
