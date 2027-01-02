/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/string/GrepScanBench.vex (8 MiB line-oriented grep).
 */

public class GrepScanBench {
    static long grepPass(byte[] buf, int n, byte[] needle, int m) {
        if (m == 0 || n < m) {
            return 0L;
        }
        byte first = needle[0];
        byte last = needle[m - 1];
        long lineNum = 1L;
        int lineStart = 0;
        long acc = 0L;
        int i = 0;
        while (i < n) {
            int end = i;
            while (end < n && buf[end] != 10) {
                end++;
            }
            if (end >= lineStart + m) {
                int lim = end - m + 1;
                int p = lineStart;
                while (p < lim) {
                    if (buf[p] == first && buf[p + m - 1] == last) {
                        boolean eq = true;
                        for (int k = 1; k < m - 1; k++) {
                            if (buf[p + k] != needle[k]) {
                                eq = false;
                                break;
                            }
                        }
                        if (eq) {
                            int col = p - lineStart;
                            long code = 0L;
                            if (p + m + 3 < end) {
                                code = ((buf[p + m] & 0xFFL) << 24)
                                        | ((buf[p + m + 1] & 0xFFL) << 16)
                                        | ((buf[p + m + 2] & 0xFFL) << 8)
                                        | (buf[p + m + 3] & 0xFFL);
                            }
                            acc += lineNum * 31L + (long) col + code;
                            break;
                        }
                    }
                    p++;
                }
            }
            lineNum++;
            i = end + 1;
            lineStart = i;
        }
        return acc;
    }

    static byte[] buildBuf(byte[] needle) {
        final int lines = 32768;
        final int lineLen = 64;
        final int total = lines * lineLen;
        byte[] buf = new byte[total];
        for (int ln = 0; ln < lines; ln++) {
            int base = ln * lineLen;
            for (int c = 0; c < lineLen - 1; c++) {
                buf[base + c] = (byte) (97 + ((ln + c * 7) % 26));
            }
            buf[base + lineLen - 1] = 10;
            int pos = base + 12 + (ln & 15);
            if (ln % 17 == 0) {
                System.arraycopy(needle, 0, buf, pos, 11);
                buf[pos + 11] = (byte) (48 + ((ln / 17) % 10));
                buf[pos + 12] = (byte) (48 + ((ln / 170) % 10));
                buf[pos + 13] = (byte) (48 + ((ln / 1700) % 10));
                buf[pos + 14] = (byte) (48 + (ln & 7));
            } else if (ln % 17 == 5) {
                System.arraycopy(needle, 0, buf, pos, 11);
                buf[pos + 9] = 88;
            }
        }
        return buf;
    }

    public static long run(byte[] buf, byte[] needle) {
        long acc = 0L;
        for (int pass = 0; pass < 4; pass++) {
            acc ^= (grepPass(buf, buf.length, needle, 11) + (long) pass * 17L);
        }
        return acc;
    }

    public static long run() {
        byte[] needle = {69, 82, 82, 79, 82, 95, 67, 79, 68, 69, 58};
        return run(buildBuf(needle), needle);
    }

    public static void main(String[] args) {
        byte[] needle = {69, 82, 82, 79, 82, 95, 67, 79, 68, 69, 58};
        byte[] buf = buildBuf(needle);
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sink ^= run(buf, needle);
        }
        long t0 = System.nanoTime();
        long check = run(buf, needle);
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789abcdef0L) {
            System.err.println(sink);
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
