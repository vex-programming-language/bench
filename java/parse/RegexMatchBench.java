/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/parse/RegexMatchBench.vex (1M bytes DFA scan).
 */

public class RegexMatchBench {
    public static long run(byte[] buf) {
        final int n = buf.length;
        int state = 0;
        long idents = 0L;
        long nums = 0L;
        long spanSum = 0L;
        long curLen = 0L;
        for (int i = 0; i < n; i++) {
            int c = buf[i] & 0xFF;
            boolean isAlpha = (c >= 65 && c <= 90) || (c >= 97 && c <= 122) || c == 95;
            boolean isDigit = (c >= 48 && c <= 57);
            switch (state) {
                case 0:
                    if (isAlpha) {
                        state = 1;
                        curLen = 1L;
                    } else if (isDigit) {
                        state = 2;
                        curLen = 1L;
                    }
                    break;
                case 1:
                    if (isAlpha || isDigit) {
                        curLen++;
                    } else {
                        idents++;
                        spanSum += curLen;
                        curLen = 0L;
                        state = 0;
                    }
                    break;
                case 2:
                    if (isDigit) {
                        curLen++;
                    } else {
                        nums++;
                        spanSum += curLen;
                        curLen = 0L;
                        if (isAlpha) {
                            state = 1;
                            curLen = 1L;
                        } else {
                            state = 0;
                        }
                    }
                    break;
                default:
                    state = 0;
                    break;
            }
        }
        if (state == 1) {
            idents++;
            spanSum += curLen;
        } else if (state == 2) {
            nums++;
            spanSum += curLen;
        }
        return (idents * 10007L) ^ (nums * 257L) ^ spanSum;
    }

    static byte[] buildBuf() {
        final int n = 1_000_000;
        byte[] buf = new byte[n];
        byte[] tile = "foo_1 = 429 + bar2;\n".getBytes();
        for (int p = 0; p + 20 <= n; p += 20) {
            System.arraycopy(tile, 0, buf, p, 20);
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
