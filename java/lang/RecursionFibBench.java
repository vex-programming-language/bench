/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/lang/RecursionFibBench.vex (fib(28), 1.03M calls).
 */

public final class RecursionFibBench {
    private static volatile int nVol = 28;

    private static long fib(int n) {
        if (n <= 1) {
            return n;
        }
        return fib(n - 1) + fib(n - 2);
    }

    public static void main(String[] args) {
        int n = nVol;
        long t0 = System.nanoTime();
        long ans = fib(n);
        long elapsedNs = System.nanoTime() - t0;

        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(ans));
        if (ans != 317811L) {
            System.exit(1);
        }
    }
}
