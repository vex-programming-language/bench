/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/image/BoxBlurBench.vex (1M px 3x3 box blur).
 */

public final class BoxBlurBench {
    private static final int W = 1000;
    private static final int H = 1000;
    private static final int N = W * H;
    private static final byte[] SRC = new byte[N];
    private static final byte[] DST = new byte[N];

    static {
        for (int i = 0; i < N; i++) {
            byte v = (byte) ((i * 73 + 19) & 255);
            SRC[i] = v;
            DST[i] = v;
        }
    }

    private static void blurKernel() {
        byte[] src = SRC;
        byte[] dst = DST;
        for (int y = 1; y < H - 1; y++) {
            int row = y * W;
            int up = row - W;
            int dn = row + W;
            for (int x = 1; x < W - 1; x++) {
                int sum = (src[up + x - 1] & 0xFF) + (src[up + x] & 0xFF) + (src[up + x + 1] & 0xFF)
                    + (src[row + x - 1] & 0xFF) + (src[row + x] & 0xFF) + (src[row + x + 1] & 0xFF)
                    + (src[dn + x - 1] & 0xFF) + (src[dn + x] & 0xFF) + (src[dn + x + 1] & 0xFF);
                dst[row + x] = (byte) (sum / 9);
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
        blurKernel();
        return checksum();
    }

    public static void main(String[] args) {
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            blurKernel();
            sink ^= DST[N / 2];
        }
        long t0 = System.nanoTime();
        blurKernel();
        long elapsedNs = System.nanoTime() - t0;
        long acc = checksum();
        if (sink == 0x123456789ABCDEFL && acc == 0L) {
            System.err.println("unreachable");
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(acc));
    }
}
