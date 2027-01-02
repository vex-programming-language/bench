/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/discrete/DiscreteBlurBench.vex (1M pixels).
 */

public class DiscreteBlurBench {
    static float[] buildSrc(int count) {
        float[] src = new float[count];
        for (int i = 0; i < count; i++) {
            src[i] = (float) ((i * 19 + 3) & 255) * 0.00390625f;
        }
        return src;
    }

    public static void kernel(float[] src, float[] dst, int width) throws InterruptedException {
        final int count = src.length;
        final int workers = 4;
        final int chunk = count / workers;
        Thread[] threads = new Thread[workers];
        for (int w = 0; w < workers; w++) {
            final int start = w * chunk;
            final int end = (w + 1 == workers) ? count : (w + 1) * chunk;
            threads[w] = new Thread(() -> {
                for (int gid = start; gid < end; gid++) {
                    int x = gid % width;
                    int y = gid / width;
                    if (x == 0 || y == 0 || x + 1 >= width || y + 1 >= width) {
                        dst[gid] = src[gid];
                    } else {
                        int up = gid - width;
                        int dn = gid + width;
                        float sum = src[up - 1] + src[up] + src[up + 1]
                                + src[gid - 1] + src[gid] + src[gid + 1]
                                + src[dn - 1] + src[dn] + src[dn + 1];
                        dst[gid] = sum * 0.125f;
                    }
                }
            });
            threads[w].start();
        }
        for (Thread t : threads) {
            t.join();
        }
    }

    static long checksum(float[] dst) {
        long sum = 0L;
        for (float v : dst) {
            sum += (long) (v * 1000.0f);
        }
        return sum;
    }

    public static long run() throws InterruptedException {
        final int width = 1000;
        float[] src = buildSrc(width * width);
        float[] dst = new float[width * width];
        kernel(src, dst, width);
        return checksum(dst);
    }

    public static void main(String[] args) throws InterruptedException {
        final int width = 1000;
        float[] src = buildSrc(width * width);
        float[] dst = new float[width * width];
        for (int w = 0; w < 5; w++) {
            kernel(src, dst, width);
        }
        long t0 = System.nanoTime();
        kernel(src, dst, width);
        long elapsedNs = System.nanoTime() - t0;
        long check = checksum(dst);
        System.out.println(elapsedNs);
        System.out.println(check);
    }
}
