/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/concurrent/AtomicBench.vex (4 threads x 250k).
 */

import java.util.concurrent.atomic.AtomicLong;

public class AtomicBench {
    private static final AtomicLong SHARED_COUNTER = new AtomicLong(0L);

    public static void main(String[] args) throws InterruptedException {
        SHARED_COUNTER.set(0L);
        long t0 = System.nanoTime();

        Thread[] threads = new Thread[4];
        for (int t = 0; t < 4; t++) {
            threads[t] = new Thread(() -> {
                for (int i = 0; i < 250_000; i++) {
                    SHARED_COUNTER.getAndAdd(1L);
                }
            });
            threads[t].start();
        }
        for (int t = 0; t < 4; t++) {
            threads[t].join();
        }

        long elapsedNs = System.nanoTime() - t0;
        long total = SHARED_COUNTER.get();

        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(total));
        if (total != 1_000_000L) {
            System.exit(1);
        }
    }
}
