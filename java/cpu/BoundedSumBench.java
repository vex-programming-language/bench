/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/cpu/BoundedSumBench.vex.
 */

public final class BoundedSumBench {
    private static final int N = 65536;
    private static final int[] BUF = new int[N];

    static {
        for (int i = 0; i < N; i++) {
            BUF[i] = (i * 7 + 3) & 1023;
        }
    }

    private static long sumBounded(int[] arr, int n) {
        long total = 0L;
        for (int i = 0; i < n; i++) {
            total += arr[i];
        }
        return total;
    }

    public static long run() {
        int[] buf = BUF;
        long acc = 0L;
        for (int rep = 0; rep < 256; rep++) {
            acc += sumBounded(buf, N);
        }

        float v0 = 0.0f, v1 = 0.0f, v2 = 0.0f, v3 = 0.0f;
        for (int j = 0; j < 2000000; j++) {
            v0 += 0.25f;
            v1 += 0.5f;
            v2 += 0.75f;
            v3 += 1.0f;
        }
        long vecSum = (long) v0 + (long) v1 + (long) v2 + (long) v3;
        return acc + vecSum;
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
        System.out.println(check);
    }
}
