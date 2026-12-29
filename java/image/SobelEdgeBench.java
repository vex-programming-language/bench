/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/image/SobelEdgeBench.vex (1M px Sobel).
 */

public final class SobelEdgeBench {
    public static void main(String[] args) {
        final int w = 1000;
        final int h = 1000;
        final int n = w * h;
        byte[] src = new byte[n];
        byte[] dst = new byte[n];
        for (int y = 0; y < h; y++) {
            int row = y * w;
            for (int x = 0; x < w; x++) {
                src[row + x] = (byte) (((x * 5 + y * 11) ^ (x >>> 2)) & 255);
            }
        }

        long t0 = System.nanoTime();
        for (int y = 1; y < h - 1; y++) {
            int row = y * w;
            int up = row - w;
            int dn = row + w;
            for (int x = 1; x < w - 1; x++) {
                int tl = src[up + x - 1] & 0xFF;
                int tc = src[up + x] & 0xFF;
                int tr = src[up + x + 1] & 0xFF;
                int ml = src[row + x - 1] & 0xFF;
                int mr = src[row + x + 1] & 0xFF;
                int bl = src[dn + x - 1] & 0xFF;
                int bc = src[dn + x] & 0xFF;
                int br = src[dn + x + 1] & 0xFF;
                int gx = (tr + 2 * mr + br) - (tl + 2 * ml + bl);
                int gy = (bl + 2 * bc + br) - (tl + 2 * tc + tr);
                if (gx < 0) { gx = -gx; }
                if (gy < 0) { gy = -gy; }
                int mag = gx + gy;
                if (mag > 255) { mag = 255; }
                dst[row + x] = (byte) mag;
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
