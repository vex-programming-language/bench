/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/image/BilinearScaleBench.vex (1M px scale).
 */

public class BilinearScaleBench {
    public static void scale(byte[] src, byte[] dst) {
        final int sw = 512, sh = 512;
        final int dw = 1000, dh = 1000;
        int stepX = ((sw - 1) << 8) / dw;
        int stepY = ((sh - 1) << 8) / dh;
        for (int dy = 0; dy < dh; dy++) {
            int syFixed = dy * stepY;
            int sy = syFixed >>> 8;
            int fy = syFixed & 255;
            int iy = 256 - fy;
            int r0 = sy * sw;
            int r1 = (sy + 1) * sw;
            int outRow = dy * dw;
            for (int dx = 0; dx < dw; dx++) {
                int sxFixed = dx * stepX;
                int sx = sxFixed >>> 8;
                int fx = sxFixed & 255;
                int ix = 256 - fx;
                int p00 = src[r0 + sx] & 0xFF;
                int p10 = src[r0 + sx + 1] & 0xFF;
                int p01 = src[r1 + sx] & 0xFF;
                int p11 = src[r1 + sx + 1] & 0xFF;
                int top = p00 * ix + p10 * fx;
                int bot = p01 * ix + p11 * fx;
                dst[outRow + dx] = (byte) ((top * iy + bot * fy) >>> 16);
            }
        }
    }

    static byte[] buildSrc() {
        final int sw = 512, sh = 512;
        byte[] src = new byte[sw * sh];
        for (int y = 0; y < sh; y++) {
            int row = y * sw;
            for (int x = 0; x < sw; x++) {
                src[row + x] = (byte) ((x * 3 + y * 7) & 255);
            }
        }
        return src;
    }

    static long checksum(byte[] dst) {
        long acc = 0L;
        for (int i = 0; i < dst.length; i++) {
            acc += (dst[i] & 0xFFL) * (long) ((i & 255) + 1);
        }
        return acc;
    }

    public static long run() {
        byte[] src = buildSrc();
        byte[] dst = new byte[1_000_000];
        scale(src, dst);
        return checksum(dst);
    }

    public static void main(String[] args) {
        byte[] src = buildSrc();
        byte[] dst = new byte[1_000_000];
        for (int w = 0; w < 5; w++) {
            scale(src, dst);
        }
        long t0 = System.nanoTime();
        scale(src, dst);
        long elapsedNs = System.nanoTime() - t0;
        long acc = checksum(dst);
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(acc));
    }
}
