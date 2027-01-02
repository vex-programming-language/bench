/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/audio/BiquadFilterBench.vex (1M samples).
 */

public final class BiquadFilterBench {
    private static final int N = 1000000;
    private static final double[] SAMPLES = new double[N];

    static {
        for (int i = 0; i < N; i++) {
            int v = (i & 31) - 16;
            SAMPLES[i] = (double) v * 0.0625;
        }
    }

    public static long run() {
        double[] samples = SAMPLES;
        final double b0 = 0.0625, b1 = 0.125, b2 = 0.0625, a1 = -0.5, a2 = 0.25;
        double z1 = 0.0, z2 = 0.0, acc = 0.0;
        for (int i = 0; i < N; i++) {
            double x = samples[i];
            double y = b0 * x + z1;
            z1 = b1 * x - a1 * y + z2;
            z2 = b2 * x - a2 * y;
            acc += y * y;
        }
        return (long) (acc * 1024.0);
    }

    public static void main(String[] args) {
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sink ^= run();
        }
        long t0 = System.nanoTime();
        long check = run();
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789ABCDEFL && check == 0L) {
            System.err.println("unreachable");
        }
        System.out.println(elapsedNs);
        System.out.println(check);
    }
}
