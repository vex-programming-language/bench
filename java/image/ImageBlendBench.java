/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/image/ImageBlendBench.vex (1,000,000 pixels).
 */

public class ImageBlendBench {
    public static long run(int[] fg, int[] bg, int[] out, int n) {
        long lumaSum = 0L;
        for (int i = 0; i < n; i++) {
            int f = fg[i];
            int b = bg[i];
            int a = (f >>> 24) & 255;
            int invA = 255 - a;
            int fr = f & 255;
            int fgC = (f >>> 8) & 255;
            int fb = (f >>> 16) & 255;
            int br = b & 255;
            int bgC = (b >>> 8) & 255;
            int bb = (b >>> 16) & 255;
            int r = (fr * a + br * invA) >>> 8;
            int g = (fgC * a + bgC * invA) >>> 8;
            int bl = (fb * a + bb * invA) >>> 8;
            out[i] = r | (g << 8) | (bl << 16) | (255 << 24);
            lumaSum += (long) ((r * 77 + g * 150 + bl * 29) >>> 8);
        }
        return lumaSum;
    }

    public static long run() {
        final int n = 1_000_000;
        int[] fg = new int[n];
        int[] bg = new int[n];
        int[] out = new int[n];
        for (int i = 0; i < n; i++) {
            int r = (i * 5) & 255;
            int g = (i * 11 + 17) & 255;
            int bl = (i * 19 + 31) & 255;
            int a = (i * 7 + 64) & 255;
            fg[i] = r | (g << 8) | (bl << 16) | (a << 24);
            bg[i] = ((255 - r) & 255) | (((255 - g) & 255) << 8) | (((255 - bl) & 255) << 16) | (255 << 24);
        }
        return run(fg, bg, out, n);
    }

    public static void main(String[] args) {
        final int n = 1_000_000;
        int[] fg = new int[n];
        int[] bg = new int[n];
        int[] out = new int[n];
        for (int i = 0; i < n; i++) {
            int r = (i * 5) & 255;
            int g = (i * 11 + 17) & 255;
            int bl = (i * 19 + 31) & 255;
            int a = (i * 7 + 64) & 255;
            fg[i] = r | (g << 8) | (bl << 16) | (a << 24);
            bg[i] = ((255 - r) & 255) | (((255 - g) & 255) << 8) | (((255 - bl) & 255) << 16) | (255 << 24);
        }
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sink ^= run(fg, bg, out, n);
        }
        long t0 = System.nanoTime();
        long check = run(fg, bg, out, n);
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789abcdef0L) {
            System.err.println(sink);
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
