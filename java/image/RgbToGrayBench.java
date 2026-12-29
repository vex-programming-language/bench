/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/image/RgbToGrayBench.vex (1M RGB24 -> gray).
 */

public class RgbToGrayBench {
    public static void main(String[] args) {
        final int n = 1_000_000;
        byte[] rgb = new byte[n * 3];
        byte[] gray = new byte[n];
        for (int i = 0; i < n; i++) {
            int p = i * 3;
            rgb[p] = (byte) ((i * 13 + 7) & 255);
            rgb[p + 1] = (byte) ((i * 29 + 41) & 255);
            rgb[p + 2] = (byte) ((i * 53 + 97) & 255);
        }

        long t0 = System.nanoTime();
        for (int i = 0; i < n; i++) {
            int p = i * 3;
            int r = rgb[p] & 0xFF;
            int g = rgb[p + 1] & 0xFF;
            int b = rgb[p + 2] & 0xFF;
            gray[i] = (byte) ((77 * r + 150 * g + 29 * b) >>> 8);
        }
        long elapsedNs = System.nanoTime() - t0;

        long acc = 0L;
        for (int i = 0; i < n; i++) {
            acc += (long) (gray[i] & 0xFF) * (long) ((i & 255) + 1);
        }

        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(acc));
    }
}
