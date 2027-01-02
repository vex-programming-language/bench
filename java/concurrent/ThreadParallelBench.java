/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java head-to-head counterpart to bench/vex/concurrent/ThreadParallelBench.vex.
 */

import java.util.concurrent.atomic.AtomicLongArray;

public class ThreadParallelBench {
    private static final AtomicLongArray SHARDS = new AtomicLongArray(4);

    private static long runWork(long seed) {
        long x = seed;
        for (int i = 0; i < 2000000; i++) {
            x = (x * 6364136223846793005L + 1442695040888963407L) ^ (long) i;
        }
        return x;
    }

    public static long run() {
        for (int i = 0; i < 4; i++) {
            SHARDS.setPlain(i, 0L);
        }
        Thread[] threads = new Thread[4];
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            threads[i] = new Thread(() -> {
                long seed = (long) (idx + 1) * 101L;
                SHARDS.setRelease(idx, runWork(seed));
            });
            threads[i].start();
        }
        for (int i = 0; i < 4; i++) {
            try {
                threads[i].join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException(e);
            }
        }
        long s0 = SHARDS.getAcquire(0);
        long s1 = SHARDS.getAcquire(1);
        long s2 = SHARDS.getAcquire(2);
        long s3 = SHARDS.getAcquire(3);
        return s0 ^ s1 ^ s2 ^ s3;
    }

    public static void main(String[] args) {
        long sink = 0L;
        for (int w = 0; w < 2; w++) {
            sink ^= run();
        }
        long t0 = System.nanoTime();
        long check = run();
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789ABCDEFL && check == 0L) {
            System.err.println("unreachable");
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(check));
    }
}
