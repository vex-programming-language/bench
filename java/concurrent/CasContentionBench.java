/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java head-to-head counterpart to bench/vex/concurrent/CasContentionBench.vex (1M RMWs).
 */

import java.util.concurrent.atomic.AtomicLong;

public class CasContentionBench {
    private static final AtomicLong SHARED_SUM = new AtomicLong(0L);

    public static long run() {
        SHARED_SUM.set(0L);
        Thread[] threads = new Thread[4];
        for (int t = 0; t < 4; t++) {
            threads[t] = new Thread(() -> {
                for (int i = 0; i < 250000; i++) {
                    SHARED_SUM.getAndAdd((long) ((i & 3) + 1));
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
        return SHARED_SUM.get();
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
        if (total != 2500000L) {
            System.exit(1);
        }
    }
}
