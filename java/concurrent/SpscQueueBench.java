/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java head-to-head counterpart to bench/vex/concurrent/SpscQueueBench.vex (1M SPSC msgs).
 */

import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicLongArray;

public class SpscQueueBench {
    private static final AtomicLong HEAD = new AtomicLong(0L);
    private static final AtomicLong TAIL = new AtomicLong(0L);
    private static final AtomicLongArray SLOTS = new AtomicLongArray(8);
    private static final AtomicLong OUT_SUM = new AtomicLong(0L);

    public static long run() {
        HEAD.set(0L);
        TAIL.set(0L);
        OUT_SUM.set(0L);
        Thread producer = new Thread(() -> {
            for (int i = 0; i < 1000000; i++) {
                long t = TAIL.getPlain();
                while (t - HEAD.getAcquire() >= 8L) {
                    Thread.onSpinWait();
                }
                SLOTS.setPlain((int) (t & 7L), (long) i + 1L);
                TAIL.setRelease(t + 1L);
            }
        });
        Thread consumer = new Thread(() -> {
            long acc = 0L;
            for (int i = 0; i < 1000000; i++) {
                long h = HEAD.getPlain();
                while (TAIL.getAcquire() == h) {
                    Thread.onSpinWait();
                }
                acc += SLOTS.getPlain((int) (h & 7L));
                HEAD.setRelease(h + 1L);
            }
            OUT_SUM.setRelease(acc);
        });
        producer.start();
        consumer.start();
        try {
            producer.join();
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
        if (total != 500000500000L) {
            System.exit(1);
        }
    }
}
