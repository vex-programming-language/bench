/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/image/SobelEdgeBench.vex (1M px Sobel).
 */

public final class SobelEdgeBench {
    private static final int W = 1000;
    private static final int H = 1000;
    private static final int N = W * H;
    private static final byte[] SRC = new byte[N];
    private static final byte[] DST = new byte[N];

    static {
        for (int y = 0; y < H; y++) {
            int row = y * W;
            for (int x = 0; x < W; x++) {
                SRC[row + x] = (byte) (((x * 5 + y * 11) ^ (x >>> 2)) & 255);
            }
        }
    }

    private static void sobelKernel() {
        byte[] src = SRC;
        byte[] dst = DST;
        for (int y = 1; y < H - 1; y++) {
            int row = y * W;
            int up = row - W;
            int dn = row + W;
            for (int x = 1; x < W - 1; x++) {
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
    }

    private static long checksum() {
        long acc = 0L;
        for (int i = 0; i < N; i++) {
            acc += (long) (DST[i] & 0xFF) * (long) ((i & 255) + 1);
        }
        return acc;
    }

    public static long run() {
        sobelKernel();
        return checksum();
    }

    public static void main(String[] args) {
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sobelKernel();
            sink ^= DST[N / 2];
        }
        long t0 = System.nanoTime();
        sobelKernel();
        long elapsedNs = System.nanoTime() - t0;
        long acc = checksum();
        if (sink == 0x123456789ABCDEFL && acc == 0L) {
            System.err.println("unreachable");
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(acc));
    }
}
