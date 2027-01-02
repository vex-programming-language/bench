/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/math/SinCosBench.vex (1,000,000 sin+cos pairs).
 */

public class SinCosBench {
    public static long run() {
        double acc = 0.0;
        for (int i = 0; i < 1_000_000; i++) {
            double x = (double) (i & 4095) * 0.0015339807878856412;
            acc += Math.sin(x) + Math.cos(x);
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
