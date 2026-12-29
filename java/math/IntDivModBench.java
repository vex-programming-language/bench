/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/math/IntDivModBench.vex (1,000,000 u64 div+mod).
 */

public class IntDivModBench {
    public static void main(String[] args) {
        long t0 = System.nanoTime();
        long state = 88172645463325252L;
        long acc = 0L;
        for (int i = 0; i < 1_000_000; i++) {
            state = state * 6364136223846793005L + 1442695040888963407L;
            long divisor = ((state >>> 32) & 65535L) + 3L;
            long q = Long.divideUnsigned(state, divisor);
            long r = Long.remainderUnsigned(state, divisor);
            acc += (q ^ (r * 31L));
        }
        long elapsedNs = System.nanoTime() - t0;

        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(acc));
    }
}
