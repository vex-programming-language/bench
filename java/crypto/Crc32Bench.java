/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/crypto/Crc32Bench.vex (1M bytes IEEE CRC-32).
 */

public class Crc32Bench {
    public static void main(String[] args) {
        final int n = 1_000_000;
        byte[] buf = new byte[n];
        int[] table = new int[256];
        for (int i = 0; i < 256; i++) {
            int c = i;
            for (int b = 0; b < 8; b++) {
                c = ((c & 1) != 0) ? ((c >>> 1) ^ 0xEDB88320) : (c >>> 1);
            }
            table[i] = c;
        }
        for (int i = 0; i < n; i++) {
            buf[i] = (byte) ((i * 73 + 19) & 255);
        }

        long t0 = System.nanoTime();
        int crc = 0xFFFFFFFF;
        for (int i = 0; i < n; i++) {
            crc = table[(crc ^ (buf[i] & 0xFF)) & 255] ^ (crc >>> 8);
        }
        crc ^= 0xFFFFFFFF;
        long elapsedNs = System.nanoTime() - t0;

        System.out.println(elapsedNs);
        System.out.println(Integer.toUnsignedLong(crc));
    }
}
