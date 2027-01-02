/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/buffer/MemcpyStrideBench.vex (1M strided copies).
 */

public class MemcpyStrideBench {
    public static long run(long[] src, long[] dst, int mask) {
        int idx = 0;
        long acc = 0L;
        for (int i = 0; i < 1_000_000; i++) {
            long v = src[idx];
            dst[idx] = v ^ (long) i;
            acc += dst[idx];
            idx = (idx + 17) & mask;
        }
        return acc;
    }

    public static long run() {
        final int n = 2_097_152;
        long[] src = new long[n];
        long[] dst = new long[n];
        for (int i = 0; i < n; i++) {
            src[i] = (long) i * 2654435761L + 7L;
        }
        return run(src, dst, n - 1);
    }

    public static void main(String[] args) {
        final int n = 2_097_152;
        long[] src = new long[n];
        long[] dst = new long[n];
        for (int i = 0; i < n; i++) {
            src[i] = (long) i * 2654435761L + 7L;
        }
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sink ^= run(src, dst, n - 1);
        }
        long t0 = System.nanoTime();
        long check = run(src, dst, n - 1);
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789abcdef0L) {
            System.err.println(sink);
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
