/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/math/BitOpsBench.vex (1,000,000 bit ops).
 */

public class BitOpsBench {
    public static long run() {
        long x = 0x9E3779B97F4A7C15L;
        long acc = 0L;
        for (int i = 0; i < 250_000; i++) {
            x = x * 6364136223846793005L + 1442695040888963407L;
            long nz = x | 1L;
            long p = Long.bitCount(nz);
            long b = Long.reverseBytes(nz);
            long lz = Long.numberOfLeadingZeros(nz);
            long tz = Long.numberOfTrailingZeros(nz);
            acc += (b ^ ((p << 12) + (lz << 6) + tz));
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
        System.out.println(Long.toUnsignedString(check));
    }
}
