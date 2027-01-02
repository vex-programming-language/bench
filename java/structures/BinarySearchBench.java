/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/structures/BinarySearchBench.vex (1M lookups).
 */

public class BinarySearchBench {
    public static long run(long[] arr) {
        final int m = arr.length;
        final int queries = 1_000_000;
        final long mod = (long) m * 3L;
        long hits = 0L;
        long idxSum = 0L;
        long state = 0x123456789ABCDEF1L;
        for (int q = 0; q < queries; q++) {
            state = state * 6364136223846793005L + 1442695040888963407L;
            long target = (state >>> 16) % mod;
            int lo = 0;
            int hi = m;
            while (lo < hi) {
                int mid = lo + ((hi - lo) >>> 1);
                if (arr[mid] < target) {
                    lo = mid + 1;
                } else {
                    hi = mid;
                }
            }
            if (lo < m && arr[lo] == target) {
                hits++;
                idxSum += lo;
            }
        }
        return idxSum ^ (hits * 1000003L);
    }

    static long[] buildArr() {
        final int m = 262_144;
        long[] arr = new long[m];
        for (int i = 0; i < m; i++) {
            arr[i] = (long) i * 3L + (long) (i & 1);
        }
        return arr;
    }

    public static long run() {
        return run(buildArr());
    }

    public static void main(String[] args) {
        long[] arr = buildArr();
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sink ^= run(arr);
        }
        long t0 = System.nanoTime();
        long check = run(arr);
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789abcdef0L) {
            System.err.println(sink);
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
