/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/buffer/RingBufferBench.vex (1,000,000 push+pop).
 */

public class RingBufferBench {
    private static final int CAP = 4096;
    private static final int MASK = CAP - 1;
    private static final long[] RING = new long[CAP];

    public static long run() {
        long[] ring = RING;
        int head = 0;
        int tail = 0;
        long acc = 0L;
        long seq = 1L;
        for (int burst = 0; burst < 15625; burst++) {
            for (int k = 0; k < 64; k++) {
                ring[head & MASK] = seq * 6364136223846793005L + 1L;
                head++;
                seq++;
            }
            for (int k = 0; k < 64; k++) {
                acc += (ring[tail & MASK] ^ (long) burst);
                tail++;
            }
        }
        return acc;
    }

    public static void main(String[] args) {
        long sink = 0L;
        for (int w = 0; w < 5; w++) {
            sink ^= run();
        }
        long t0 = System.nanoTime();
        long acc = run();
        long elapsedNs = System.nanoTime() - t0;
        if (sink == 0x123456789ABCDEFL && acc == 0L) {
            System.err.println("unreachable");
        }
        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(acc));
    }
}
