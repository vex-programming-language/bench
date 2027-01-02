/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/sort/MergeSortBench.vex (1M u64 merge sort).
 */

public class MergeSortBench {
    static void fillInput(long[] a) {
        long state = 0x517CC1B727220A95L;
        for (int i = 0; i < a.length; i++) {
            state = state * 6364136223846793005L + 1442695040888963407L;
            a[i] = state;
        }
    }

    public static long[] sort(long[] a, long[] b) {
        final int n = a.length;
        int width = 1;
        int parity = 0;
        while (width < n) {
            long[] src = (parity == 0) ? a : b;
            long[] dst = (parity == 0) ? b : a;
            for (int left = 0; left < n; left += width * 2) {
                int mid = Math.min(left + width, n);
                int right = Math.min(left + width * 2, n);
                int i = left;
                int j = mid;
                int k = left;
                while (i < mid && j < right) {
                    if (Long.compareUnsigned(src[i], src[j]) <= 0) {
                        dst[k++] = src[i++];
                    } else {
                        dst[k++] = src[j++];
                    }
                }
                while (i < mid) {
                    dst[k++] = src[i++];
                }
                while (j < right) {
                    dst[k++] = src[j++];
                }
            }
            parity = 1 - parity;
            width *= 2;
        }
        return (parity == 0) ? a : b;
    }

    static long checksum(long[] out) {
        final int n = out.length;
        long sortedOk = 1L;
        long acc = out[0];
        for (int i = 1; i < n; i++) {
            if (Long.compareUnsigned(out[i - 1], out[i]) > 0) {
                sortedOk = 0L;
            }
            if ((i & 1023) == 0) {
                acc ^= out[i] + (long) i;
            }
        }
        return (acc ^ out[n - 1]) + sortedOk;
    }

    public static long run() {
        final int n = 1_000_000;
        long[] a = new long[n];
        long[] b = new long[n];
        fillInput(a);
        return checksum(sort(a, b));
    }

    public static void main(String[] args) {
        final int n = 1_000_000;
        long[] a = new long[n];
        long[] b = new long[n];
        long sink = 0L;
        for (int w = 0; w < 3; w++) {
            fillInput(a);
            sink ^= checksum(sort(a, b));
        }
        fillInput(a);
        long t0 = System.nanoTime();
        long[] out = sort(a, b);
        long elapsedNs = System.nanoTime() - t0;
        long check = checksum(out);
        if (sink == 0x123456789abcdef0L) {
            System.err.println(sink);
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
