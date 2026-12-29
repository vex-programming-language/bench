/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/audio/BiquadFilterBench.vex (1M samples).
 */

public final class BiquadFilterBench {
    public static void main(String[] args) {
        final int n = 1000000;
        double[] samples = new double[n];
        for (int i = 0; i < n; i++) {
            int v = (i & 31) - 16;
            samples[i] = (double) v * 0.0625;
        }

        final double b0 = 0.0625, b1 = 0.125, b2 = 0.0625, a1 = -0.5, a2 = 0.25;
        long t0 = System.nanoTime();
        double z1 = 0.0, z2 = 0.0, acc = 0.0;
        for (int i = 0; i < n; i++) {
            double x = samples[i];
            double y = b0 * x + z1;
            z1 = b1 * x - a1 * y + z2;
            z2 = b2 * x - a2 * y;
            acc += y * y;
        }
        long elapsedNs = System.nanoTime() - t0;

        long check = (long) (acc * 1024.0);
        System.out.println(elapsedNs);
        System.out.println(check);
    }
}
