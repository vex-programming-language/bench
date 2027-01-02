/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/discrete/DiscreteNBodyBench.vex (1M pairs).
 */

public class DiscreteNBodyBench {
    public static void kernel(float[] px, float[] py, float[] pz, float[] ax, float[] ay, float[] az)
            throws InterruptedException {
        final int n = px.length;
        final int workers = 4;
        final int chunk = n / workers;
        Thread[] threads = new Thread[workers];
        for (int w = 0; w < workers; w++) {
            final int start = w * chunk;
            final int end = (w + 1 == workers) ? n : (w + 1) * chunk;
            threads[w] = new Thread(() -> {
                for (int gid = start; gid < end; gid++) {
                    float xi = px[gid];
                    float yi = py[gid];
                    float zi = pz[gid];
                    float fx = 0.0f;
                    float fy = 0.0f;
                    float fz = 0.0f;
                    for (int j = 0; j < n; j++) {
                        float dx = px[j] - xi;
                        float dy = py[j] - yi;
                        float dz = pz[j] - zi;
                        float dist2 = dx * dx + dy * dy + dz * dz + 0.01f;
                        float inv = 1.0f / (float) Math.sqrt((double) dist2);
                        float inv3 = inv * inv * inv;
                        fx += dx * inv3;
                        fy += dy * inv3;
                        fz += dz * inv3;
                    }
                    ax[gid] = fx;
                    ay[gid] = fy;
                    az[gid] = fz;
                }
            });
            threads[w].start();
        }
        for (Thread t : threads) {
            t.join();
        }
    }

    static long checksum(float[] ax, float[] ay, float[] az) {
        double sum = 0.0;
        for (int i = 0; i < ax.length; i++) {
            sum += (double) ax[i] + (double) ay[i] + (double) az[i];
        }
        return (long) (sum * 100.0);
    }

    public static long run() throws InterruptedException {
        final int n = 1000;
        float[] px = new float[n];
        float[] py = new float[n];
        float[] pz = new float[n];
        float[] ax = new float[n];
        float[] ay = new float[n];
        float[] az = new float[n];
        for (int i = 0; i < n; i++) {
            px[i] = (float) ((i * 13) & 255) * 0.05f - 6.4f;
            py[i] = (float) ((i * 29 + 7) & 255) * 0.05f - 6.4f;
            pz[i] = (float) ((i * 43 + 11) & 255) * 0.05f - 6.4f;
        }
        kernel(px, py, pz, ax, ay, az);
        return checksum(ax, ay, az);
    }

    public static void main(String[] args) throws InterruptedException {
        final int n = 1000;
        float[] px = new float[n];
        float[] py = new float[n];
        float[] pz = new float[n];
        float[] ax = new float[n];
        float[] ay = new float[n];
        float[] az = new float[n];
        for (int i = 0; i < n; i++) {
            px[i] = (float) ((i * 13) & 255) * 0.05f - 6.4f;
            py[i] = (float) ((i * 29 + 7) & 255) * 0.05f - 6.4f;
            pz[i] = (float) ((i * 43 + 11) & 255) * 0.05f - 6.4f;
        }
        for (int w = 0; w < 5; w++) {
            kernel(px, py, pz, ax, ay, az);
        }
        long t0 = System.nanoTime();
        kernel(px, py, pz, ax, ay, az);
        long elapsedNs = System.nanoTime() - t0;
        long check = checksum(ax, ay, az);
        System.out.println(elapsedNs);
        System.out.println(check);
    }
}
