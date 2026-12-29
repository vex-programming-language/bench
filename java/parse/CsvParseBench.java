/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/parse/CsvParseBench.vex (1M CSV bytes).
 */

public class CsvParseBench {
    public static void main(String[] args) {
        final int n = 1_000_000;
        byte[] buf = new byte[n];
        byte[] row = "12345,6789,42,90123\n".getBytes();
        for (int p = 0; p + 20 <= n; p += 20) {
            System.arraycopy(row, 0, buf, p, 20);
        }

        long t0 = System.nanoTime();
        long sum = 0L;
        long rows = 0L;
        long field = 0L;
        int col = 0;
        for (int i = 0; i < n; i++) {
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
        long elapsedNs = System.nanoTime() - t0;

        long check = sum ^ (rows * 17L);
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
