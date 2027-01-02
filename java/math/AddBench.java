/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/math/AddBench.vex (1,000,000 ops).
 */

public class AddBench {
    private static volatile int countVol = 1_000_000;

    private static long runAddBench(int count) {
        long isum = 0L;
        double fsum = 0.0;
        for (int i = 0; i < count; i++) {
            isum += ((i * 3 + 1) & 1023);
            fsum += 0.125;
        }
        return isum + (long) fsum;
    }

    public static long run() {
        return runAddBench(countVol);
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
