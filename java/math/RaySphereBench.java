/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/math/RaySphereBench.vex (1,000,000 ray tests).
 */

public class RaySphereBench {
    public static long run() {
        double cx = 0.0;
        double cy = 0.0;
        double cz = -5.0;
        double r2 = 2.25;
        double distAcc = 0.0;
        long hits = 0L;

        for (int i = 0; i < 1_000_000; i++) {
            double dx = ((double) (i & 1023) - 511.5) * 0.002;
            double dy = ((double) ((i >>> 10) & 1023) - 511.5) * 0.002;
            double dz = -1.0;
            double ox = 0.0 - cx;
            double oy = 0.0 - cy;
            double oz = 0.0 - cz;
            double a = dx * dx + dy * dy + dz * dz;
            double b = ox * dx + oy * dy + oz * dz;
            double c = ox * ox + oy * oy + oz * oz - r2;
            double disc = b * b - a * c;
            if (disc >= 0.0) {
                double t = (-b - Math.sqrt(disc)) / a;
                if (t > 0.0) {
                    distAcc += t;
                    hits += 1L;
                }
            }
        }
        return (long) (distAcc * 100.0) + hits;
    }

    public static void main(String[] args) {
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sink ^= run();
        }
        long t0 = System.nanoTime();
        long check = run();
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789abcdef0L) {
            System.err.println(sink);
        }
        System.out.println(elapsedNs);
        System.out.println(check);
    }
}
