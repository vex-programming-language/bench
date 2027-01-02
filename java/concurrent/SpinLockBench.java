/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java head-to-head counterpart to bench/vex/concurrent/SpinLockBench.vex (200k locks).
 */

import java.util.concurrent.atomic.AtomicLong;

public class SpinLockBench {
    private static final AtomicLong NEXT_TICKET = new AtomicLong(0L);
    private static final AtomicLong SERVING = new AtomicLong(0L);
    private static long protectedCount = 0L;

    public static long run() {
        NEXT_TICKET.set(0L);
        SERVING.set(0L);
        protectedCount = 0L;
        Thread[] threads = new Thread[4];
        for (int t = 0; t < 4; t++) {
            threads[t] = new Thread(() -> {
                for (int i = 0; i < 50000; i++) {
                    long ticket = NEXT_TICKET.getAndAdd(1L);
                    while (SERVING.getAcquire() != ticket) {
                        Thread.onSpinWait();
                    }
                    protectedCount++;
                    SERVING.getAndAdd(1L);
                }
            });
            threads[t].start();
        }
        for (int t = 0; t < 4; t++) {
            try {
                threads[t].join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException(e);
            }
        }
        return protectedCount;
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
        if (total != 200000L) {
            System.exit(1);
        }
    }
}
