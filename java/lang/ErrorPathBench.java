/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/lang/ErrorPathBench.vex (1M checked calls).
 */

public class ErrorPathBench {
    static long checkedDiv(long x, long d) {
        if (d == 0L) {
            return -1L;
        }
        return (x * 7L + 3L) / d;
    }

    public static long run() {
        long okSum = 0L;
        long errCount = 0L;
        for (int i = 0; i < 1_000_000; i++) {
            long d = (i % 10 == 0) ? 0L : (long) ((i & 31) + 1);
            long r = checkedDiv((long) i, d);
            if (r < 0L) {
                errCount++;
            } else {
                okSum += r;
            }
        }
        return okSum ^ (errCount * 1000003L);
    }

    public static void main(String[] args) {
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sink ^= run();
        }
        long t0 = System.nanoTime();
        long check = run();
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789abcdef0L) {
            System.err.println(sink);
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
