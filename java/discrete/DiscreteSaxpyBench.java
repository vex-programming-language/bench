/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/discrete/DiscreteSaxpyBench.vex (1M SAXPY).
 */

public class DiscreteSaxpyBench {
    static void initArrays(float[] x, float[] y) {
        for (int i = 0; i < x.length; i++) {
            x[i] = (float) (i & 255) * 0.0625f;
            y[i] = (float) ((i * 3 + 5) & 255) * 0.125f;
        }
    }

    public static void kernel(float[] x, float[] y) throws InterruptedException {
        final int n = x.length;
        final int workers = 4;
        final int chunk = n / workers;
        final float alpha = 2.5f;
        Thread[] threads = new Thread[workers];
        for (int w = 0; w < workers; w++) {
            final int start = w * chunk;
            final int end = (w + 1 == workers) ? n : (w + 1) * chunk;
            threads[w] = new Thread(() -> {
                for (int i = start; i < end; i++) {
                    y[i] = alpha * x[i] + y[i];
                }
            });
            threads[w].start();
        }
        for (Thread t : threads) {
            t.join();
        }
    }

    static long checksum(float[] y) {
        long sum = 0L;
        for (float v : y) {
            sum += (long) (v * 32.0f);
        }
        return sum;
    }

    public static long run() throws InterruptedException {
        final int n = 1_000_000;
        float[] x = new float[n];
        float[] y = new float[n];
        initArrays(x, y);
        kernel(x, y);
        return checksum(y);
    }

    public static void main(String[] args) throws InterruptedException {
        final int n = 1_000_000;
        float[] x = new float[n];
        float[] y = new float[n];
        for (int w = 0; w < 5; w++) {
            initArrays(x, y);
            kernel(x, y);
        }
        initArrays(x, y);
        long t0 = System.nanoTime();
        kernel(x, y);
        long elapsedNs = System.nanoTime() - t0;
        long check = checksum(y);
        System.out.println(elapsedNs);
        System.out.println(check);
    }
}
