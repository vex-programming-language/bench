/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/crypto/Crc32Bench.vex (1M bytes IEEE CRC-32).
 */

public class Crc32Bench {
    private static final int N = 1_000_000;
    private static final byte[] BUF = new byte[N];
    private static final int[] TABLE = new int[256];

    static {
        for (int i = 0; i < 256; i++) {
            int c = i;
            for (int b = 0; b < 8; b++) {
                c = ((c & 1) != 0) ? ((c >>> 1) ^ 0xEDB88320) : (c >>> 1);
            }
            TABLE[i] = c;
        }
        for (int i = 0; i < N; i++) {
            BUF[i] = (byte) ((i * 73 + 19) & 255);
        }
    }

    public static long run() {
        byte[] buf = BUF;
        int[] table = TABLE;
        int crc = 0xFFFFFFFF;
        for (int i = 0; i < N; i++) {
            crc = table[(crc ^ (buf[i] & 0xFF)) & 255] ^ (crc >>> 8);
        }
        crc ^= 0xFFFFFFFF;
        return Integer.toUnsignedLong(crc);
    }

    public static void main(String[] args) {
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sink ^= run();
        }
        long t0 = System.nanoTime();
        long check = run();
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789ABCDEFL && check == 0L) {
            System.err.println("unreachable");
        }
        System.out.println(elapsedNs);
        System.out.println(check);
    }
}
