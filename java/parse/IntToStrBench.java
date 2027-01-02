/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/parse/IntToStrBench.vex (1M u64 -> ASCII).
 */

public class IntToStrBench {
    public static long run() {
        byte[] tmp = new byte[24];
        long acc = 0L;
        long state = 12345678901L;
        for (int i = 0; i < 1_000_000; i++) {
            state = (state * 1103515245L + 12345L) & 0x7FFFFFFFL;
            long v = state + (long) i * 7L;
            int len = 0;
            if (v == 0L) {
                tmp[0] = 48;
                len = 1;
            } else {
                while (v > 0L && len < 24) {
                    long q = v / 10L;
                    long r = v - q * 10L;
                    tmp[len] = (byte) (48L + r);
                    len++;
                    v = q;
                }
            }
            for (int k = 0; k < len; k++) {
                acc += (tmp[k] & 0xFFL) * (long) (k + 1);
            }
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
