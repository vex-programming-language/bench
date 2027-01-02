/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/buffer/SoaVsAosBench.vex (1M SoA + AoS records).
 */

public class SoaVsAosBench {
    public static long run(float[] sx, float[] sy, float[] sz, float[] sw, float[] aos, int n) {
        double soaSum = 0.0;
        for (int i = 0; i < n; i++) {
            float d = sx[i] * 0.5f + sy[i] * 0.25f + sz[i] * 0.125f + sw[i] * 0.0625f;
            soaSum += (double) d;
        }
        double aosSum = 0.0;
        for (int i = 0; i < n; i++) {
            int b = i * 4;
            float d = aos[b] * 0.5f + aos[b + 1] * 0.25f + aos[b + 2] * 0.125f + aos[b + 3] * 0.0625f;
            aosSum += (double) d;
        }
        return (long) ((soaSum + aosSum) * 16.0);
    }

    public static long run() {
        final int n = 500_000;
        float[] sx = new float[n];
        float[] sy = new float[n];
        float[] sz = new float[n];
        float[] sw = new float[n];
        float[] aos = new float[n * 4];
        for (int i = 0; i < n; i++) {
            float x = (float) (i & 63) * 0.0625f;
            float y = (float) ((i + 7) & 63) * 0.125f;
            float z = (float) ((i + 19) & 63) * 0.25f;
            float w = (float) ((i + 31) & 63) * 0.5f;
            sx[i] = x;
            sy[i] = y;
            sz[i] = z;
            sw[i] = w;
            int b = i * 4;
            aos[b] = x;
            aos[b + 1] = y;
            aos[b + 2] = z;
            aos[b + 3] = w;
        }
        return run(sx, sy, sz, sw, aos, n);
    }

    public static void main(String[] args) {
        final int n = 500_000;
        float[] sx = new float[n];
        float[] sy = new float[n];
        float[] sz = new float[n];
        float[] sw = new float[n];
        float[] aos = new float[n * 4];
        for (int i = 0; i < n; i++) {
            float x = (float) (i & 63) * 0.0625f;
            float y = (float) ((i + 7) & 63) * 0.125f;
            float z = (float) ((i + 19) & 63) * 0.25f;
            float w = (float) ((i + 31) & 63) * 0.5f;
            sx[i] = x;
            sy[i] = y;
            sz[i] = z;
            sw[i] = w;
            int b = i * 4;
            aos[b] = x;
            aos[b + 1] = y;
            aos[b + 2] = z;
            aos[b + 3] = w;
        }
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sink ^= run(sx, sy, sz, sw, aos, n);
        }
        long t0 = System.nanoTime();
        long check = run(sx, sy, sz, sw, aos, n);
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789abcdef0L) {
            System.err.println(sink);
        }
        System.out.println(elapsedNs);
        System.out.println(check);
    }
}
