/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/sort/QuickSortBench.vex (1M u64 quicksort).
 */

public final class QuickSortBench {
    private static final int N = 1000000;
    private static final int STACK_CAP = 256;
    private static final long[] INIT = new long[N];
    private static final long[] ARR = new long[N];
    private static final int[] ST_LO = new int[STACK_CAP];
    private static final int[] ST_HI = new int[STACK_CAP];

    static {
        long state = 0x9E3779B97F4A7C15L;
        for (int i = 0; i < N; i++) {
            state = state * 6364136223846793005L + 1442695040888963407L;
            INIT[i] = state;
        }
    }

    private static void sortKernel() {
        long[] arr = ARR;
        int[] stLo = ST_LO;
        int[] stHi = ST_HI;
        int top = 1;
        stLo[0] = 0;
        stHi[0] = N - 1;

        while (top > 0) {
            top--;
            int lo = stLo[top];
            int hi = stHi[top];
            if (lo >= hi || hi >= N) {
                continue;
            }
            int mid = lo + ((hi - lo) >>> 1);
            long pivot = arr[mid];
            int i = lo;
            int j = hi;
            while (i <= j) {
                while (i < N && Long.compareUnsigned(arr[i], pivot) < 0) {
                    i++;
                }
                while (j < N && Long.compareUnsigned(arr[j], pivot) > 0) {
                    if (j == 0) {
                        break;
                    }
                    j--;
                }
                if (i <= j) {
                    long tmp = arr[i];
                    arr[i] = arr[j];
                    arr[j] = tmp;
                    i++;
                    if (j == 0) {
                        break;
                    }
                    j--;
                }
            }
            if (lo < j && hi > i) {
                int leftLen = j - lo;
                int rightLen = hi - i;
                if (leftLen > rightLen) {
                    if (top < STACK_CAP) { stLo[top] = lo; stHi[top] = j; top++; }
                    if (top < STACK_CAP) { stLo[top] = i; stHi[top] = hi; top++; }
                } else {
                    if (top < STACK_CAP) { stLo[top] = i; stHi[top] = hi; top++; }
                    if (top < STACK_CAP) { stLo[top] = lo; stHi[top] = j; top++; }
                }
            } else if (lo < j) {
                if (top < STACK_CAP) { stLo[top] = lo; stHi[top] = j; top++; }
            } else if (i < hi) {
                if (top < STACK_CAP) { stLo[top] = i; stHi[top] = hi; top++; }
            }
        }
    }

    private static long checksum() {
        long sortedOk = 1L;
        long acc = ARR[0];
        for (int i = 1; i < N; i++) {
            if (Long.compareUnsigned(ARR[i - 1], ARR[i]) > 0) {
                sortedOk = 0L;
            }
            if ((i & 1023) == 0) {
                acc ^= ARR[i] + (long) i;
            }
        }
        return (acc ^ ARR[N - 1]) + sortedOk;
    }

    public static long run() {
        System.arraycopy(INIT, 0, ARR, 0, N);
        sortKernel();
        return checksum();
    }

    public static void main(String[] args) {
        long sink = 0L;
        for (int w = 0; w < 3; w++) {
            System.arraycopy(INIT, 0, ARR, 0, N);
            sortKernel();
            sink ^= ARR[N - 1];
        }
        System.arraycopy(INIT, 0, ARR, 0, N);
        long t0 = System.nanoTime();
        sortKernel();
        long elapsedNs = System.nanoTime() - t0;
        long check = checksum();
        if (sink == 0x123456789ABCDEFL && check == 0L) {
            System.err.println("unreachable");
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
