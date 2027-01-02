/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/geo/BvhIntersectBench.vex (1M rays BVH).
 */

public class BvhIntersectBench {
    public static long run(
            double[] minX, double[] maxX, double[] minY, double[] maxY,
            double[] minZ, double[] maxZ, int[] stack) {
        final int rays = 1_000_000;
        long hits = 0L;
        long leafSum = 0L;
        for (int r = 0; r < rays; r++) {
            double ox = (double) ((r & 63) - 32) * 0.25;
            double oy = (double) (((r >>> 6) & 31) - 16) * 0.25;
            double invDx = ((r & 1) == 0) ? 4.0 : -4.0;
            double invDy = ((r & 2) == 0) ? 4.0 : -4.0;

            int sp = 1;
            stack[0] = 0;
            while (sp > 0) {
                int idx = stack[--sp];
                double tx1 = (minX[idx] - ox) * invDx;
                double tx2 = (maxX[idx] - ox) * invDx;
                double tmin = tx1 < tx2 ? tx1 : tx2;
                double tmax = tx1 > tx2 ? tx1 : tx2;

                double ty1 = (minY[idx] - oy) * invDy;
                double ty2 = (maxY[idx] - oy) * invDy;
                double tymin = ty1 < ty2 ? ty1 : ty2;
                double tymax = ty1 > ty2 ? ty1 : ty2;
                if (tymin > tmin) {
                    tmin = tymin;
                }
                if (tymax < tmax) {
                    tmax = tymax;
                }

                double tz1 = minZ[idx];
                double tz2 = maxZ[idx];
                if (tz1 > tmin) {
                    tmin = tz1;
                }
                if (tz2 < tmax) {
                    tmax = tz2;
                }

                if (tmax >= tmin && tmax >= 0.0) {
                    if (idx >= 31) {
                        hits++;
                        leafSum += (long) (idx - 31);
                    } else {
                        stack[sp++] = idx * 2 + 1;
                        stack[sp++] = idx * 2 + 2;
                    }
                }
            }
        }
        return leafSum ^ (hits * 1000003L);
    }

    public static long run() {
        double[] minX = new double[63];
        double[] maxX = new double[63];
        double[] minY = new double[63];
        double[] maxY = new double[63];
        double[] minZ = new double[63];
        double[] maxZ = new double[63];
        int[] stack = new int[32];
        for (int leaf = 0; leaf < 32; leaf++) {
            int idx = 31 + leaf;
            double lx = (double) (leaf & 7) * 2.0 - 8.0;
            double ly = (double) (leaf >>> 3) * 2.0 - 4.0;
            minX[idx] = lx; maxX[idx] = lx + 1.5;
            minY[idx] = ly; maxY[idx] = ly + 1.5;
            minZ[idx] = 2.0; maxZ[idx] = 4.0;
        }
        for (int p = 30; p >= 0; p--) {
            int l = p * 2 + 1, r = l + 1;
            minX[p] = Math.min(minX[l], minX[r]);
            maxX[p] = Math.max(maxX[l], maxX[r]);
            minY[p] = Math.min(minY[l], minY[r]);
            maxY[p] = Math.max(maxY[l], maxY[r]);
            minZ[p] = Math.min(minZ[l], minZ[r]);
            maxZ[p] = Math.max(maxZ[l], maxZ[r]);
        }
        return run(minX, maxX, minY, maxY, minZ, maxZ, stack);
    }

    public static void main(String[] args) {
        double[] minX = new double[63];
        double[] maxX = new double[63];
        double[] minY = new double[63];
        double[] maxY = new double[63];
        double[] minZ = new double[63];
        double[] maxZ = new double[63];
        int[] stack = new int[32];
        for (int leaf = 0; leaf < 32; leaf++) {
            int idx = 31 + leaf;
            double lx = (double) (leaf & 7) * 2.0 - 8.0;
            double ly = (double) (leaf >>> 3) * 2.0 - 4.0;
            minX[idx] = lx; maxX[idx] = lx + 1.5;
            minY[idx] = ly; maxY[idx] = ly + 1.5;
            minZ[idx] = 2.0; maxZ[idx] = 4.0;
        }
        for (int p = 30; p >= 0; p--) {
            int l = p * 2 + 1, r = l + 1;
            minX[p] = Math.min(minX[l], minX[r]);
            maxX[p] = Math.max(maxX[l], maxX[r]);
            minY[p] = Math.min(minY[l], minY[r]);
            maxY[p] = Math.max(maxY[l], maxY[r]);
            minZ[p] = Math.min(minZ[l], minZ[r]);
            maxZ[p] = Math.max(maxZ[l], maxZ[r]);
        }
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sink ^= run(minX, maxX, minY, maxY, minZ, maxZ, stack);
        }
        long t0 = System.nanoTime();
        long check = run(minX, maxX, minY, maxY, minZ, maxZ, stack);
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789abcdef0L) {
            System.err.println(sink);
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
