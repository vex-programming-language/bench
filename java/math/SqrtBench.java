/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/math/SqrtBench.vex (1,000,000 sqrt ops).
 */

public class SqrtBench {
    public static void main(String[] args) {
        long t0 = System.nanoTime();
        double acc = 0.0;
        for (int i = 0; i < 1_000_000; i++) {
            double x = 1.0 + (double) ((i * 13 + 7) & 4095) * 0.25;
            acc += Math.sqrt(x);
        }
        long elapsedNs = System.nanoTime() - t0;

        long check = (long) (acc * 100.0);
        System.out.println(elapsedNs);
        System.out.println(check);
    }
}
