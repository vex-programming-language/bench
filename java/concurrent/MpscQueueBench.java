/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java head-to-head counterpart to bench/vex/concurrent/MpscQueueBench.vex (1M MPSC msgs).
 */

import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicLongArray;

public class MpscQueueBench {
    private static final AtomicLongArray FULL = new AtomicLongArray(4);
    private static final AtomicLongArray VAL = new AtomicLongArray(4);
    private static final AtomicLong OUT_SUM = new AtomicLong(0L);

    public static long run() {
        for (int i = 0; i < 4; i++) {
            FULL.set(i, 0L);
        }
        OUT_SUM.set(0L);
        Thread[] producers = new Thread[4];
        for (int i = 0; i < 4; i++) {
            final int lane = i;
            producers[i] = new Thread(() -> {
                for (int k = 0; k < 250000; k++) {
                    while (FULL.getAcquire(lane) != 0L) {
                        Thread.onSpinWait();
                    }
                    VAL.setPlain(lane, (long) k + 1L);
                    FULL.setRelease(lane, 1L);
                }
            });
            producers[i].start();
        }
        Thread consumer = new Thread(() -> {
            long acc = 0L;
            int received = 0;
            while (received < 1000000) {
                for (int lane = 0; lane < 4; lane++) {
                    if (FULL.getAcquire(lane) != 0L) {
                        acc += VAL.getPlain(lane);
                        FULL.setRelease(lane, 0L);
                        received++;
                    }
                }
            }
            OUT_SUM.setRelease(acc);
        });
        consumer.start();
        try {
            for (int i = 0; i < 4; i++) {
                producers[i].join();
            }
            consumer.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }
        return OUT_SUM.get();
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
        if (total != 125000500000L) {
            System.exit(1);
        }
    }
}
