/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/alloc/ArenaBumpBench.vex (1,000,000 bump allocs).
 */

public class ArenaBumpBench {
    private static final int SLAB_WORDS = 65536;
    private static final long[] SLAB = new long[SLAB_WORDS];

    public static long run() {
        long[] slab = SLAB;
        long acc = 0L;
        for (int r = 0; r < 100; r++) {
            int cursor = 0;
            for (int i = 0; i < 10000; i++) {
                int words = 2 + (i & 3);
                if (cursor + words > SLAB_WORDS) {
                    cursor = 0;
                }
                long tag = ((long) r * 10000L + (long) i) * 1315423911L;
                slab[cursor] = tag;
                slab[cursor + 1] = tag ^ (long) words;
                cursor += words;
            }
            int limit = cursor < SLAB_WORDS ? cursor : SLAB_WORDS;
            for (int k = 0; k < limit; k += 8) {
                acc += slab[k];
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
