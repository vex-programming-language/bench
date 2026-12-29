/*
 * SPDX-License-Identifier: Apache-2.0 WITH LLVM-exception
 * Java counterpart to bench/vex/alloc/ArenaBumpBench.vex (1,000,000 bump allocs).
 */

public class ArenaBumpBench {
    public static void main(String[] args) {
        final int slabWords = 65536;
        long[] slab = new long[slabWords];

        long t0 = System.nanoTime();
        long acc = 0L;
        for (int r = 0; r < 100; r++) {
            int cursor = 0;
            for (int i = 0; i < 10000; i++) {
                int words = 2 + (i & 3);
                if (cursor + words > slabWords) {
                    cursor = 0;
                }
                long tag = ((long) r * 10000L + (long) i) * 1315423911L;
                slab[cursor] = tag;
                slab[cursor + 1] = tag ^ (long) words;
                cursor += words;
            }
            int limit = cursor < slabWords ? cursor : slabWords;
            for (int k = 0; k < limit; k += 8) {
                acc += slab[k];
            }
        }
        long elapsedNs = System.nanoTime() - t0;

        System.out.println(elapsedNs);
        System.out.println(Long.toUnsignedString(acc));
    }
}
