/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/string/Utf8DecodeBench.vex (1M UTF-8 bytes).
 */

public class Utf8DecodeBench {
    public static long run(byte[] buf) {
        final int n = buf.length;
        long cpSum = 0L;
        long count = 0L;
        int i = 0;
        while (i < n) {
            long b0 = buf[i] & 0xFFL;
            if (b0 < 0x80L) {
                cpSum += b0;
                i += 1;
            } else if ((b0 & 0xE0L) == 0xC0L && i + 1 < n) {
                long cp = ((b0 & 0x1FL) << 6) | (buf[i + 1] & 0x3FL);
                cpSum += cp;
                i += 2;
            } else if ((b0 & 0xF0L) == 0xE0L && i + 2 < n) {
                long cp = ((b0 & 0x0FL) << 12)
                        | ((buf[i + 1] & 0x3FL) << 6)
                        | (buf[i + 2] & 0x3FL);
                cpSum += cp;
                i += 3;
            } else if ((b0 & 0xF8L) == 0xF0L && i + 3 < n) {
                long cp = ((b0 & 0x07L) << 18)
                        | ((buf[i + 1] & 0x3FL) << 12)
                        | ((buf[i + 2] & 0x3FL) << 6)
                        | (buf[i + 3] & 0x3FL);
                cpSum += cp;
                i += 4;
            } else {
                i += 1;
            }
            count++;
        }
        return cpSum ^ (count * 131L);
    }

    static byte[] buildBuf() {
        final int n = 1_000_000;
        byte[] buf = new byte[n];
        for (int p = 0; p + 10 <= n; p += 10) {
            buf[p] = 65;
            buf[p + 1] = (byte) 0xC3;
            buf[p + 2] = (byte) 0xA9;
            buf[p + 3] = (byte) 0xE2;
            buf[p + 4] = (byte) 0x82;
            buf[p + 5] = (byte) 0xAC;
            buf[p + 6] = (byte) 0xF0;
            buf[p + 7] = (byte) 0x9F;
            buf[p + 8] = (byte) 0x98;
            buf[p + 9] = (byte) 0x80;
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
