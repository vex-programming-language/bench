/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/buffer/BufferBench.vex (1,000,000 bytes).
 */

public class BufferBench {
    public static long run(byte[] src, byte[] dst, int n) {
        for (int i = 0; i < n; i++) {
            dst[i] = (byte) (((src[i] & 0xFF) ^ (i & 255)) + 1);
        }
        long acc = 0L;
        for (int i = 0; i < n; i++) {
            acc = acc * 31L + (dst[i] & 0xFFL);
        }
        return acc;
    }

    public static long run() {
        final int n = 1_000_000;
        byte[] src = new byte[n];
        byte[] dst = new byte[n];
        for (int i = 0; i < n; i++) {
            src[i] = (byte) ((i * 13 + 7) & 255);
        }
        return run(src, dst, n);
    }

    public static void main(String[] args) {
        final int n = 1_000_000;
        byte[] src = new byte[n];
        byte[] dst = new byte[n];
        for (int i = 0; i < n; i++) {
            src[i] = (byte) ((i * 13 + 7) & 255);
        }
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sink ^= run(src, dst, n);
        }
        long t0 = System.nanoTime();
        long check = run(src, dst, n);
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789abcdef0L) {
            System.err.println(sink);
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
