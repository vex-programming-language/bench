/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/buffer/RingBufferBench.vex (1,000,000 push+pop).
 */

public class RingBufferBench {
    public static void main(String[] args) {
        final int cap = 4096;
        final int mask = cap - 1;
        long[] ring = new long[cap];

        long t0 = System.nanoTime();
        int head = 0;
        int tail = 0;
        long acc = 0L;
        long seq = 1L;
        for (int burst = 0; burst < 15625; burst++) {
            for (int k = 0; k < 64; k++) {
                ring[head & mask] = seq * 6364136223846793005L + 1L;
                head++;
                seq++;
            }
            for (int k = 0; k < 64; k++) {
                acc += (ring[tail & mask] ^ (long) burst);
                tail++;
            }
        }
        long elapsedNs = System.nanoTime() - t0;

        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(acc));
    }
}
