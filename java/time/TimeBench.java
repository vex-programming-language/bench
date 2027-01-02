/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/time/TimeBench.vex (1M monotonic clock samples).
 */

public class TimeBench {
    public static long run() {
        long prev = System.nanoTime();
        long monotonicCount = 0L;
        for (int i = 0; i < 1_000_000; i++) {
            long cur = System.nanoTime();
            if (cur >= prev) {
                monotonicCount += 1L;
            }
            prev = cur;
        }
        return monotonicCount;
    }

    public static void main(String[] args) {
        long sink = 0L;
        for (int w = 0; w < 2; w++) {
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
