/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/image/BoxBlurBench.vex (1M px 3x3 box blur).
 */

public final class BoxBlurBench {
    public static void main(String[] args) {
        final int w = 1000;
        final int h = 1000;
        final int n = w * h;
        byte[] src = new byte[n];
        byte[] dst = new byte[n];
        for (int i = 0; i < n; i++) {
            byte v = (byte) ((i * 73 + 19) & 255);
            src[i] = v;
            dst[i] = v;
        }

        long t0 = System.nanoTime();
        for (int y = 1; y < h - 1; y++) {
            int row = y * w;
            int up = row - w;
            int dn = row + w;
            for (int x = 1; x < w - 1; x++) {
                int sum = (src[up + x - 1] & 0xFF) + (src[up + x] & 0xFF) + (src[up + x + 1] & 0xFF)
                    + (src[row + x - 1] & 0xFF) + (src[row + x] & 0xFF) + (src[row + x + 1] & 0xFF)
                    + (src[dn + x - 1] & 0xFF) + (src[dn + x] & 0xFF) + (src[dn + x + 1] & 0xFF);
                dst[row + x] = (byte) (sum / 9);
            }
        }
        long elapsedNs = System.nanoTime() - t0;

        long acc = 0L;
        for (int i = 0; i < n; i++) {
            acc += (long) (dst[i] & 0xFF) * (long) ((i & 255) + 1);
        }

        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(acc));
    }
}
