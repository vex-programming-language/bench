/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/discrete/DiscreteMandelbrotBench.vex (1M pixels).
 */

public class DiscreteMandelbrotBench {
    public static void kernel(int[] out, int width) throws InterruptedException {
        final int count = out.length;
        final int workers = 4;
        final int chunk = count / workers;
        Thread[] threads = new Thread[workers];
        for (int w = 0; w < workers; w++) {
            final int start = w * chunk;
            final int end = (w + 1 == workers) ? count : (w + 1) * chunk;
            threads[w] = new Thread(() -> {
                for (int gid = start; gid < end; gid++) {
                    int px = gid % width;
                    int py = gid / width;
                    int cr = -8192 + px * 12;
                    int ci = -6144 + py * 12;
                    int zr = 0;
                    int zi = 0;
                    int iter = 0;
                    while (iter < 64) {
                        int zr2 = (zr * zr) >> 12;
                        int zi2 = (zi * zi) >> 12;
                        if (zr2 + zi2 > 16384) {
                            break;
                        }
                        int nextR = zr2 - zi2 + cr;
                        int nextI = ((zr * zi) >> 11) + ci;
                        zr = nextR;
                        zi = nextI;
                        iter++;
                    }
                    out[gid] = iter;
                }
            });
            threads[w].start();
        }
        for (Thread t : threads) {
            t.join();
        }
    }

    static long checksum(int[] out) {
        long sum = 0L;
        for (int v : out) {
            sum += v;
        }
        return sum;
    }

    public static long run() throws InterruptedException {
        final int width = 1000;
        int[] out = new int[width * width];
        kernel(out, width);
        return checksum(out);
    }

    public static void main(String[] args) throws InterruptedException {
        final int width = 1000;
        int[] out = new int[width * width];
        for (int w = 0; w < 5; w++) {
            kernel(out, width);
        }
        long t0 = System.nanoTime();
        kernel(out, width);
        long elapsedNs = System.nanoTime() - t0;
        long check = checksum(out);
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
