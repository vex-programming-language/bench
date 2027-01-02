/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/sort/SortBench.vex (1,000,000 u32 radix sort).
 */

public class SortBench {
    private static final int N = 1_000_000;
    private static final int[] INIT = new int[N];
    private static final int[] A = new int[N];
    private static final int[] B = new int[N];
    private static final int[] COUNTS = new int[256];

    static {
        int x = (int) 2463534242L;
        for (int i = 0; i < N; i++) {
            x ^= x << 13;
            x ^= x >>> 17;
            x ^= x << 5;
            INIT[i] = x;
        }
    }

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

    private static void sortKernel() {
        radixPass(A, B, COUNTS, N, 0);
        radixPass(B, A, COUNTS, N, 8);
        radixPass(A, B, COUNTS, N, 16);
        radixPass(B, A, COUNTS, N, 24);
    }

    public static long run() {
        System.arraycopy(INIT, 0, A, 0, N);
        sortKernel();
        return Integer.toUnsignedLong(A[0])
             + Integer.toUnsignedLong(A[500_000])
             + Integer.toUnsignedLong(A[999_999]);
    }

    public static void main(String[] args) {
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            System.arraycopy(INIT, 0, A, 0, N);
            sortKernel();
            sink ^= A[500_000];
        }
        System.arraycopy(INIT, 0, A, 0, N);
        long t0 = System.nanoTime();
        sortKernel();
        long elapsedNs = System.nanoTime() - t0;

        boolean sorted = true;
        for (int i = 1; i < N; i++) {
            if (Integer.compareUnsigned(A[i], A[i - 1]) < 0) {
                sorted = false;
                break;
            }
        }
        long check = Integer.toUnsignedLong(A[0])
                   + Integer.toUnsignedLong(A[500_000])
                   + Integer.toUnsignedLong(A[999_999]);
        if (sink == 0x123456789ABCDEFL && check == 0L) {
            System.err.println("unreachable");
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
        if (!sorted) {
            System.exit(1);
        }
    }
}
