/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/math/FixedPointBench.vex (1,000,000 Q16.16 ops).
 */

public class FixedPointBench {
    public static long run() {
        long y = 65536L;
        long coeff = 62259L;
        long acc = 0L;
        for (int i = 0; i < 1_000_000; i++) {
            long sample = ((long) ((i * 29 + 11) & 1023) - 512L) * 128L;
            y = ((y * coeff) >> 16) + ((sample * 3277L) >> 16);
            if (y > 1048576L) {
                y = 1048576L;
            }
            if (y < -1048576L) {
                y = -1048576L;
            }
            acc += y;
        }
        return acc;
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
