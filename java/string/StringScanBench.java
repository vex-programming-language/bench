/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/string/StringScanBench.vex (1,000,000 bytes).
 */

public final class StringScanBench {
    private static final int N = 1000000;
    private static final byte[] TEXT = new byte[N];

    static {
        for (int i = 0; i < N; i++) {
            int m = i % 11;
            if (m == 10) {
                TEXT[i] = 32;
            } else if (m == 0) {
                TEXT[i] = (byte) (65 + (i % 26));
            } else {
                TEXT[i] = (byte) (97 + ((i * 7) % 26));
            }
        }
    }

    private static long scanText(byte[] text, int n) {
        long hash = 0xcbf29ce484222325L;
        long words = 0L;
        boolean inWord = false;
        for (int i = 0; i < n; i++) {
            int ch = text[i] & 0xFF;
            if (ch == 32 || ch == 10) {
                inWord = false;
            } else {
                if (!inWord) {
                    words += 1L;
                    inWord = true;
                }
                if (ch >= 65 && ch <= 90) {
                    ch += 32;
                }
                hash = (hash ^ (long) ch) * 1099511628211L;
            }
        }
        return hash ^ words;
    }

    public static long run() {
        return scanText(TEXT, N);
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
        System.out.println(Long.toUnsignedString(check));
    }
}
