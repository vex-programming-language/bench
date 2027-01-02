/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/math/ComplexFftBench.vex (1,024,000 butterflies).
 */

public class ComplexFftBench {
    public static long run(double[] re, double[] im, double[] twRe, double[] twIm) {
        final int n = 1024;
        double acc = 0.0;
        for (int round = 0; round < 200; round++) {
            double phase = (double) (round & 15) * 0.05;
            for (int i = 0; i < n; i++) {
                re[i] = (double) ((i * 7 + round) & 63) * 0.03125 - 1.0 + phase;
                im[i] = 0.0;
            }

            int j = 0;
            for (int i = 1; i < n; i++) {
                int bit = n >>> 1;
                while ((j & bit) != 0) {
                    j ^= bit;
                    bit >>>= 1;
                }
                j ^= bit;
                if (i < j) {
                    double tr = re[i];
                    re[i] = re[j];
                    re[j] = tr;
                    double ti = im[i];
                    im[i] = im[j];
                    im[j] = ti;
                }
            }

            int len = 2;
            while (len <= n) {
                int half = len >>> 1;
                int step = n / len;
                for (int base = 0; base < n; base += len) {
                    int twIdx = 0;
                    for (int k = 0; k < half; k++) {
                        int uIdx = base + k;
                        int vIdx = uIdx + half;
                        double wr = twRe[twIdx];
                        double wi = twIm[twIdx];
                        double vr = re[vIdx] * wr - im[vIdx] * wi;
                        double vi = re[vIdx] * wi + im[vIdx] * wr;
                        double ur = re[uIdx];
                        double ui = im[uIdx];
                        re[uIdx] = ur + vr;
                        im[uIdx] = ui + vi;
                        re[vIdx] = ur - vr;
                        im[vIdx] = ui - vi;
                        twIdx += step;
                    }
                }
                len <<= 1;
            }
            acc += re[0] + re[17] + im[33] + re[511];
        }
        return (long) (acc * 100.0);
    }

    public static long run() {
        final int n = 1024;
        double[] re = new double[n];
        double[] im = new double[n];
        double[] twRe = new double[n];
        double[] twIm = new double[n];
        for (int i = 0; i < n; i++) {
            double ang = -6.28318530717958647692 * (double) i / (double) n;
            twRe[i] = Math.cos(ang);
            twIm[i] = Math.sin(ang);
        }
        return run(re, im, twRe, twIm);
    }

    public static void main(String[] args) {
        final int n = 1024;
        double[] re = new double[n];
        double[] im = new double[n];
        double[] twRe = new double[n];
        double[] twIm = new double[n];
        for (int i = 0; i < n; i++) {
            double ang = -6.28318530717958647692 * (double) i / (double) n;
            twRe[i] = Math.cos(ang);
            twIm[i] = Math.sin(ang);
        }
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sink ^= run(re, im, twRe, twIm);
        }
        long t0 = System.nanoTime();
        long check = run(re, im, twRe, twIm);
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789abcdef0L) {
            System.err.println(sink);
        }
        System.out.println(elapsedNs);
        System.out.println(check);
    }
}
