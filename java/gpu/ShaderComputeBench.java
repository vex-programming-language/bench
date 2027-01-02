/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/gpu/ShaderComputeBench.vex (16 x 262k lanes).
 */

public class ShaderComputeBench {
    public static void kernel(float[] a, float[] b, float[] out) throws InterruptedException {
        final int count = a.length;
        final int workers = 4;
        final int chunk = count / workers;
        final float gain = 1.5f;
        Thread[] threads = new Thread[workers];
        for (int frame = 0; frame < 16; frame++) {
            for (int w = 0; w < workers; w++) {
                final int start = w * chunk;
                final int end = (w + 1 == workers) ? count : (w + 1) * chunk;
                threads[w] = new Thread(() -> {
                    for (int i = start; i < end; i++) {
                        float v = a[i] * gain + b[i];
                        out[i] = v * 0.5f + 1.0f;
                    }
                });
                threads[w].start();
            }
            for (Thread t : threads) {
                t.join();
            }
        }
    }

    static long checksum(float[] out) {
        long sum = 0L;
        for (float v : out) {
            sum += (long) (v * 64.0f);
        }
        return sum;
    }

    public static long run() throws InterruptedException {
        final int count = 262_144;
        float[] a = new float[count];
        float[] b = new float[count];
        float[] out = new float[count];
        for (int i = 0; i < count; i++) {
            a[i] = (float) (i & 255) * 0.0625f;
            b[i] = (float) ((i + 17) & 255) * 0.125f;
        }
        kernel(a, b, out);
        return checksum(out);
    }

    public static void main(String[] args) throws InterruptedException {
        final int count = 262_144;
        float[] a = new float[count];
        float[] b = new float[count];
        float[] out = new float[count];
        for (int i = 0; i < count; i++) {
            a[i] = (float) (i & 255) * 0.0625f;
            b[i] = (float) ((i + 17) & 255) * 0.125f;
        }
        for (int w = 0; w < 5; w++) {
            kernel(a, b, out);
        }
        long t0 = System.nanoTime();
        kernel(a, b, out);
        long elapsedNs = System.nanoTime() - t0;
        long check = checksum(out);
        System.out.println(elapsedNs);
        System.out.println(check);
    }
}
