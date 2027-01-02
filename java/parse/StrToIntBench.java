/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/parse/StrToIntBench.vex (1M ASCII -> u64).
 */

public class StrToIntBench {
    public static long run(byte[] buf) {
        final int entries = 1000;
        final int stride = 10;
        long acc = 0L;
        for (int pass = 0; pass < 1000; pass++) {
            for (int e = 0; e < entries; e++) {
                int base = e * stride;
                long val = 0L;
                for (int d = 0; d < stride; d++) {
                    val = val * 10L + (long) ((buf[base + d] & 0xFF) - 48);
                }
                acc += (val ^ (long) pass);
            }
        }
        return acc;
    }

    static byte[] buildBuf() {
        final int entries = 1000;
        final int stride = 10;
        byte[] buf = new byte[entries * stride];
        for (int e = 0; e < entries; e++) {
            int base = e * stride;
            for (int d = 0; d < stride; d++) {
                buf[base + d] = (byte) (48 + ((e * 7 + d * 3 + 1) % 10));
            }
        }
        return buf;
    }

    public static long run() {
        return run(buildBuf());
    }

    public static void main(String[] args) {
        byte[] buf = buildBuf();
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sink ^= run(buf);
        }
        long t0 = System.nanoTime();
        long check = run(buf);
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789abcdef0L) {
            System.err.println(sink);
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
