/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/sort/QuickSortBench.vex (1M u64 quicksort).
 */

public final class QuickSortBench {
    public static void main(String[] args) {
        final int n = 1000000;
        final int stackCap = 256;
        long[] arr = new long[n];
        int[] stLo = new int[stackCap];
        int[] stHi = new int[stackCap];

        long state = 0x9E3779B97F4A7C15L;
        for (int i = 0; i < n; i++) {
            state = state * 6364136223846793005L + 1442695040888963407L;
            arr[i] = state;
        }

        long t0 = System.nanoTime();
        int top = 1;
        stLo[0] = 0;
        stHi[0] = n - 1;

        while (top > 0) {
            top--;
            int lo = stLo[top];
            int hi = stHi[top];
            if (lo >= hi || hi >= n) {
                continue;
            }
            int mid = lo + ((hi - lo) >>> 1);
            long pivot = arr[mid];
            int i = lo;
            int j = hi;
            while (i <= j) {
                while (i < n && Long.compareUnsigned(arr[i], pivot) < 0) {
                    i++;
                }
                while (j < n && Long.compareUnsigned(arr[j], pivot) > 0) {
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
                    if (top < stackCap) { stLo[top] = lo; stHi[top] = j; top++; }
                    if (top < stackCap) { stLo[top] = i; stHi[top] = hi; top++; }
                } else {
                    if (top < stackCap) { stLo[top] = i; stHi[top] = hi; top++; }
                    if (top < stackCap) { stLo[top] = lo; stHi[top] = j; top++; }
                }
            } else if (lo < j) {
                if (top < stackCap) { stLo[top] = lo; stHi[top] = j; top++; }
            } else if (i < hi) {
                if (top < stackCap) { stLo[top] = i; stHi[top] = hi; top++; }
            }
        }
        long elapsedNs = System.nanoTime() - t0;

        long sortedOk = 1L;
        long acc = arr[0];
        for (int i = 1; i < n; i++) {
            if (Long.compareUnsigned(arr[i - 1], arr[i]) > 0) {
                sortedOk = 0L;
            }
            if ((i & 1023) == 0) {
                acc ^= arr[i] + (long) i;
            }
        }
        long check = (acc ^ arr[n - 1]) + sortedOk;

        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
