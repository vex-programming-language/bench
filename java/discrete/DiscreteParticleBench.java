/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/discrete/DiscreteParticleBench.vex (1M updates).
 */

public class DiscreteParticleBench {
    static void initArrays(float[] px, float[] py, float[] vx, float[] vy) {
        for (int i = 0; i < px.length; i++) {
            px[i] = (float) (i & 255) * 0.1f;
            py[i] = (float) ((i >>> 4) & 255) * 0.05f + 0.1f;
            vx[i] = (float) ((i * 7) & 63) * 0.05f - 1.5f;
            vy[i] = (float) ((i * 11) & 63) * 0.05f - 1.0f;
        }
    }

    public static void kernel(float[] px, float[] py, float[] vx, float[] vy) throws InterruptedException {
        final int n = px.length;
        final int workers = 4;
        final int chunk = n / workers;
        final float dt = 0.016f;
        Thread[] threads = new Thread[workers];
        for (int step = 0; step < 4; step++) {
            for (int w = 0; w < workers; w++) {
                final int start = w * chunk;
                final int end = (w + 1 == workers) ? n : (w + 1) * chunk;
                threads[w] = new Thread(() -> {
                    for (int gid = start; gid < end; gid++) {
                        float nvx = vx[gid] * 0.995f;
                        float nvy = vy[gid] - 9.81f * dt;
                        float npx = px[gid] + nvx * dt;
                        float npy = py[gid] + nvy * dt;
                        if (npy < 0.0f) {
                            npy = 0.0f - npy;
                            nvy = (0.0f - nvy) * 0.8f;
                        }
                        px[gid] = npx;
                        py[gid] = npy;
                        vx[gid] = nvx;
                        vy[gid] = nvy;
                    }
                });
                threads[w].start();
            }
            for (Thread t : threads) {
                t.join();
            }
        }
    }

    static long checksum(float[] px, float[] py) {
        double sum = 0.0;
        for (int i = 0; i < px.length; i++) {
            sum += (double) px[i] + (double) py[i];
        }
        return (long) (sum * 10.0);
    }

    public static long run() throws InterruptedException {
        final int n = 250_000;
        float[] px = new float[n];
        float[] py = new float[n];
        float[] vx = new float[n];
        float[] vy = new float[n];
        initArrays(px, py, vx, vy);
        kernel(px, py, vx, vy);
        return checksum(px, py);
    }

    public static void main(String[] args) throws InterruptedException {
        final int n = 250_000;
        float[] px = new float[n];
        float[] py = new float[n];
        float[] vx = new float[n];
        float[] vy = new float[n];
        for (int w = 0; w < 5; w++) {
            initArrays(px, py, vx, vy);
            kernel(px, py, vx, vy);
        }
        initArrays(px, py, vx, vy);
        long t0 = System.nanoTime();
        kernel(px, py, vx, vy);
        long elapsedNs = System.nanoTime() - t0;
        long check = checksum(px, py);
        System.out.println(elapsedNs);
        System.out.println(check);
    }
}
