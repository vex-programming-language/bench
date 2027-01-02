/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/math/StatsBench.vex (1,000,000 samples).
 */

public class StatsBench {
    public static long run(int count) {
        double mean = 0.0;
        double m2 = 0.0;
        double minVal = 1000000.0;
        double maxVal = -1000000.0;
        for (int i = 0; i < count; i++) {
            double x = (double) ((i * 17 + 5) & 1023) * 0.25;
            if (x < minVal) {
                minVal = x;
            }
            if (x > maxVal) {
                maxVal = x;
            }
            double delta = x - mean;
            mean = mean + delta / (double) (i + 1);
            double delta2 = x - mean;
            m2 = m2 + delta * delta2;
        }
        return (long) (mean * 100.0) + (long) (m2 / 10000.0)
                + (long) (minVal * 100.0) + (long) (maxVal * 100.0);
    }

    public static long run() {
        return run(1_000_000);
    }

    public static void main(String[] args) {
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sink ^= run(1_000_000);
        }
        long t0 = System.nanoTime();
        long check = run(1_000_000);
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789abcdef0L) {
            System.err.println(sink);
        }
        System.out.println(elapsedNs);
        System.out.println(check);
    }
}
