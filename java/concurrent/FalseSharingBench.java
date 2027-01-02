/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java head-to-head counterpart to bench/vex/concurrent/FalseSharingBench.vex (1M ops).
 */

import java.util.concurrent.atomic.AtomicLongArray;

public class FalseSharingBench {
    private static final AtomicLongArray COUNTERS = new AtomicLongArray(4);

    public static long run() {
        for (int i = 0; i < 4; i++) {
            COUNTERS.set(i, 0L);
        }
        Thread[] threads = new Thread[4];
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            threads[i] = new Thread(() -> {
                for (int k = 0; k < 250000; k++) {
                    COUNTERS.getAndAdd(idx, 1L);
                }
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
        return COUNTERS.get(0) + COUNTERS.get(1) + COUNTERS.get(2) + COUNTERS.get(3);
    }

    public static void main(String[] args) {
        long sink = 0L;
        for (int w = 0; w < 2; w++) {
            sink ^= run();
        }
        long t0 = System.nanoTime();
        long total = run();
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789ABCDEFL && total == 0L) {
            System.err.println("unreachable");
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(total));
        if (total != 1000000L) {
            System.exit(1);
        }
    }
}
