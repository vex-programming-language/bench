/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/parse/CsvParseBench.vex (1M CSV bytes).
 */

public class CsvParseBench {
    private static final int N = 1_000_000;
    private static final byte[] BUF = new byte[N];

    static {
        byte[] row = "12345,6789,42,90123\n".getBytes();
        for (int p = 0; p + 20 <= N; p += 20) {
            System.arraycopy(row, 0, BUF, p, 20);
        }
    }

    public static long run() {
        byte[] buf = BUF;
        long sum = 0L;
        long rows = 0L;
        long field = 0L;
        int col = 0;
        for (int i = 0; i < N; i++) {
            int c = buf[i] & 0xFF;
            if (c >= 48 && c <= 57) {
                field = field * 10L + (long) (c - 48);
            } else if (c == 44) {
                sum += field * (long) (col + 1);
                field = 0L;
                col++;
            } else if (c == 10) {
                sum += field * (long) (col + 1);
                field = 0L;
                col = 0;
                rows++;
            }
        }
        return sum ^ (rows * 17L);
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
