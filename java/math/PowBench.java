/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/math/PowBench.vex (1,000,000 pow ops).
 */

public class PowBench {
    public static long run() {
        double acc = 0.0;
        for (int i = 0; i < 1_000_000; i++) {
            double base = 1.01 + (double) (i & 255) * 0.01;
            double exp = 0.5 + (double) ((i >>> 8) & 255) * 0.0078125;
            acc += Math.pow(base, exp);
        }
        return (long) (acc * 100.0);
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
