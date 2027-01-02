/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/math/Atan2Bench.vex (1,000,000 atan2 ops).
 */

public class Atan2Bench {
    public static long run() {
        double acc = 0.0;
        for (int i = 0; i < 1_000_000; i++) {
            double y = (double) (i & 511) - 255.5;
            double x = (double) ((i >>> 9) & 511) - 255.5;
            acc += Math.atan2(y, x);
        }
        return (long) (acc * 1000.0);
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
        System.out.println(check);
    }
}
