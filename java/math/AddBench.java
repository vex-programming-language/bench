/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/math/AddBench.vex (1,000,000 ops).
 */

public class AddBench {
    private static long runAddBench(int count) {
        long isum = 0L;
        double fsum = 0.0;
        for (int i = 0; i < count; i++) {
            isum += ((i * 3 + 1) & 1023);
            fsum += 0.125;
        }
        return isum + (long) fsum;
    }

    public static void main(String[] args) {
        int count = 1_000_000;
        long t0 = System.nanoTime();
        long check = runAddBench(count);
        long elapsedNs = System.nanoTime() - t0;

        System.out.println(elapsedNs);
        System.out.println(check);
    }
}
