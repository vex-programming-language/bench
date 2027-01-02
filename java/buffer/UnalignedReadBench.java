/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/buffer/UnalignedReadBench.vex (1M unaligned u64 loads).
 */

public class UnalignedReadBench {
    public static long run(byte[] buf, int n) {
        long acc = 0L;
        for (int i = 0; i < n; i++) {
            long w = (buf[i] & 0xFFL)
                    | ((buf[i + 1] & 0xFFL) << 8)
                    | ((buf[i + 2] & 0xFFL) << 16)
                    | ((buf[i + 3] & 0xFFL) << 24)
                    | ((buf[i + 4] & 0xFFL) << 32)
                    | ((buf[i + 5] & 0xFFL) << 40)
                    | ((buf[i + 6] & 0xFFL) << 48)
                    | ((buf[i + 7] & 0xFFL) << 56);
            acc ^= (w + (long) i);
        }
        return acc;
    }

    public static long run() {
        final int n = 1_000_000;
        byte[] buf = new byte[n + 8];
        for (int i = 0; i < n + 8; i++) {
            buf[i] = (byte) ((i * 37 + 13) & 255);
        }
        return run(buf, n);
    }

    public static void main(String[] args) {
        final int n = 1_000_000;
        byte[] buf = new byte[n + 8];
        for (int i = 0; i < n + 8; i++) {
            buf[i] = (byte) ((i * 37 + 13) & 255);
        }
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sink ^= run(buf, n);
        }
        long t0 = System.nanoTime();
        long check = run(buf, n);
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789abcdef0L) {
            System.err.println(sink);
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
