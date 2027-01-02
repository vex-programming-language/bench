/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/image/RgbToGrayBench.vex (1M RGB24 -> gray).
 */

public class RgbToGrayBench {
    private static final int N = 1_000_000;
    private static final byte[] RGB = new byte[N * 3];
    private static final byte[] GRAY = new byte[N];

    static {
        for (int i = 0; i < N; i++) {
            int p = i * 3;
            RGB[p] = (byte) ((i * 13 + 7) & 255);
            RGB[p + 1] = (byte) ((i * 29 + 41) & 255);
            RGB[p + 2] = (byte) ((i * 53 + 97) & 255);
        }
    }

    private static void convertKernel() {
        byte[] rgb = RGB;
        byte[] gray = GRAY;
        for (int i = 0; i < N; i++) {
            int p = i * 3;
            int r = rgb[p] & 0xFF;
            int g = rgb[p + 1] & 0xFF;
            int b = rgb[p + 2] & 0xFF;
            gray[i] = (byte) ((77 * r + 150 * g + 29 * b) >>> 8);
        }
    }

    private static long checksum() {
        long acc = 0L;
        for (int i = 0; i < N; i++) {
            acc += (long) (GRAY[i] & 0xFF) * (long) ((i & 255) + 1);
        }
        return acc;
    }

    public static long run() {
        convertKernel();
        return checksum();
    }

    public static void main(String[] args) {
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            convertKernel();
            sink ^= GRAY[N / 2];
        }
        long t0 = System.nanoTime();
        convertKernel();
        long elapsedNs = System.nanoTime() - t0;
        long acc = checksum();
        if (sink == 0x123456789ABCDEFL && acc == 0L) {
            System.err.println("unreachable");
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(acc));
    }
}
