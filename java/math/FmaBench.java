/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/math/FmaBench.vex (1,000,000 FMA steps).
 */

public class FmaBench {
    public static long run() {
        double s0 = 1.0;
        double s1 = 1.25;
        double s2 = 1.5;
        double s3 = 1.75;
        for (int i = 0; i < 250_000; i++) {
            double x = (double) (i & 1023) * 0.0009765625;
            s0 = s0 * 0.999999 + x * 0.5;
            s1 = s1 * 0.999998 + x * 0.75;
            s2 = s2 * 0.999997 + x * 0.25;
            s3 = s3 * 0.999996 + x * 0.125;
        }
        return (long) ((s0 + s1 + s2 + s3) * 100.0);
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
