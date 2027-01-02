/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java head-to-head counterpart to bench/vex/concurrent/BarrierSyncBench.vex (25k phases).
 */

import java.util.concurrent.atomic.AtomicLong;

public class BarrierSyncBench {
    private static final AtomicLong ARRIVED = new AtomicLong(0L);
    private static final AtomicLong EPOCH = new AtomicLong(0L);
    private static final AtomicLong PHASE_SUM = new AtomicLong(0L);

    public static long run() {
        ARRIVED.set(0L);
        EPOCH.set(0L);
        PHASE_SUM.set(0L);
        Thread[] threads = new Thread[4];
        for (int t = 0; t < 4; t++) {
            threads[t] = new Thread(() -> {
                long local = 0L;
                for (int step = 0; step < 25000; step++) {
                    long myEpoch = (long) step;
                    for (int k = 0; k < 10; k++) {
                        local += (long) ((step + k) & 7);
                    }
                    long ord = ARRIVED.getAndAdd(1L);
                    if (ord == 3L) {
                        ARRIVED.setPlain(0L);
                        EPOCH.setRelease(myEpoch + 1L);
                    } else {
                        while (EPOCH.getAcquire() <= myEpoch) {
                            Thread.onSpinWait();
                        }
                    }
                }
                PHASE_SUM.getAndAdd(local);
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
        return PHASE_SUM.get();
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
    }
}
