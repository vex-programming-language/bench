/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/audio/FftAudioBench.vex (220x512 STFT).
 */

public class FftAudioBench {
    public static long run(
            double[] win, double[] pcm, double[] re, double[] im,
            double[] twCos, double[] twSin, int[] bitrev) {
        final int n = 512;
        final int frames = 220;
        double totalEnergy = 0.0;
        for (int f = 0; f < frames; f++) {
            double gain = 1.0 + (double) (f & 7) * 0.0625;
            for (int i = 0; i < n; i++) {
                int rev = bitrev[i];
                re[rev] = pcm[i] * win[i] * gain;
                im[rev] = 0.0;
            }
            for (int len = 2; len <= n; len <<= 1) {
                int half = len >>> 1;
                int step = n / len;
                for (int base = 0; base < n; base += len) {
                    for (int j = 0; j < half; j++) {
                        int tw = j * step;
                        int i0 = base + j;
                        int i1 = i0 + half;
                        double wr = twCos[tw], wi = twSin[tw];
                        double tr = wr * re[i1] - wi * im[i1];
                        double ti = wr * im[i1] + wi * re[i1];
                        double ur = re[i0], ui = im[i0];
                        re[i0] = ur + tr;
                        im[i0] = ui + ti;
                        re[i1] = ur - tr;
                        im[i1] = ui - ti;
                    }
                }
            }
            for (int k = 0; k < 256; k++) {
                totalEnergy += re[k] * re[k] + im[k] * im[k];
            }
        }
        return (long) (totalEnergy * 0.25);
    }

    public static long run() {
        final int n = 512;
        double[] win = new double[n];
        double[] pcm = new double[n];
        double[] re = new double[n];
        double[] im = new double[n];
        double[] twCos = new double[n];
        double[] twSin = new double[n];
        int[] bitrev = new int[n];
        final double twoPi = 6.283185307179586;
        for (int i = 0; i < n; i++) {
            win[i] = 0.5 - 0.5 * Math.cos(twoPi * (double) i / 512.0);
            pcm[i] = Math.sin(twoPi * 7.0 * (double) i / 512.0)
                    + 0.5 * Math.cos(twoPi * 23.0 * (double) i / 512.0);
            int r = 0, x = i;
            for (int b = 0; b < 9; b++) {
                r = (r << 1) | (x & 1);
                x >>>= 1;
            }
            bitrev[i] = r;
            twCos[i] = Math.cos(-twoPi * (double) i / 512.0);
            twSin[i] = Math.sin(-twoPi * (double) i / 512.0);
        }
        return run(win, pcm, re, im, twCos, twSin, bitrev);
    }

    public static void main(String[] args) {
        final int n = 512;
        double[] win = new double[n];
        double[] pcm = new double[n];
        double[] re = new double[n];
        double[] im = new double[n];
        double[] twCos = new double[n];
        double[] twSin = new double[n];
        int[] bitrev = new int[n];
        final double twoPi = 6.283185307179586;
        for (int i = 0; i < n; i++) {
            win[i] = 0.5 - 0.5 * Math.cos(twoPi * (double) i / 512.0);
            pcm[i] = Math.sin(twoPi * 7.0 * (double) i / 512.0)
                    + 0.5 * Math.cos(twoPi * 23.0 * (double) i / 512.0);
            int r = 0, x = i;
            for (int b = 0; b < 9; b++) {
                r = (r << 1) | (x & 1);
                x >>>= 1;
            }
            bitrev[i] = r;
            twCos[i] = Math.cos(-twoPi * (double) i / 512.0);
            twSin[i] = Math.sin(-twoPi * (double) i / 512.0);
        }
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sink ^= run(win, pcm, re, im, twCos, twSin, bitrev);
        }
        long t0 = System.nanoTime();
        long check = run(win, pcm, re, im, twCos, twSin, bitrev);
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789abcdef0L) {
            System.err.println(sink);
        }
        System.out.println(elapsedNs);
        System.out.println(check);
    }
}
