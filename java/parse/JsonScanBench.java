/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/parse/JsonScanBench.vex (1M JSON bytes).
 */

public class JsonScanBench {
    public static long run(byte[] buf, int n) {
        long tokens = 0L;
        long strBytes = 0L;
        long numSum = 0L;
        int i = 0;
        while (i < n) {
            int c = buf[i] & 0xFF;
            if (c == 34) {
                tokens++;
                i++;
                while (i < n && (buf[i] & 0xFF) != 34) {
                    strBytes += (buf[i] & 0xFFL);
                    i++;
                }
                if (i < n) {
                    i++;
                }
            } else if (c >= 48 && c <= 57) {
                tokens++;
                long val = 0L;
                while (i < n) {
                    int d = buf[i] & 0xFF;
                    if (d < 48 || d > 57) {
                        break;
                    }
                    val = val * 10L + (long) (d - 48);
                    i++;
                }
                numSum += val;
            } else if (c == 123 || c == 125 || c == 58 || c == 44) {
                tokens++;
                i++;
            } else {
                i++;
            }
        }
        return numSum ^ (tokens * 257L) ^ strBytes;
    }

    static byte[] buildBuf() {
        final int n = 1_000_000;
        byte[] buf = new byte[n];
        byte[] exact = "{\"id\":1234,\"v\":\"abcd\"}, \n".getBytes();
        for (int p = 0; p + 25 <= n; p += 25) {
            System.arraycopy(exact, 0, buf, p, 25);
        }
        return buf;
    }

    public static long run() {
        byte[] buf = buildBuf();
        return run(buf, buf.length);
    }

    public static void main(String[] args) {
        byte[] buf = buildBuf();
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sink ^= run(buf, buf.length);
        }
        long t0 = System.nanoTime();
        long check = run(buf, buf.length);
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789abcdef0L) {
            System.err.println(sink);
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
